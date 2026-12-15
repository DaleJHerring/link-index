package io.github.dalejherring.linkindex.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.dalejherring.linkindex.web.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Who may do what.
 * <ul>
 *   <li>Anyone: read approved links, collections, tags and settings; suggest a link (it arrives as
 *       pending); count a click; load the front-end.</li>
 *   <li>Owner only: see pending and rejected links; add live links; edit, approve, reject and delete
 *       links; manage collections; change settings.</li>
 * </ul>
 * The owner signs in with a session cookie. Every write needs the CSRF header (see SpaCsrfTokenRequestHandler).
 */
@Configuration
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectMapper json, LoginThrottle throttle)
            throws Exception {
        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler()))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(SecurityConfig::listsUnapprovedLinks).hasRole(Owner.ROLE)
                .requestMatchers(HttpMethod.POST, "/api/links", "/api/links/*/click").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/**").permitAll()
                .requestMatchers("/api/**").hasRole(Owner.ROLE)
                .anyRequest().permitAll())
            .formLogin(form -> form
                .loginPage("/")
                .loginProcessingUrl("/api/auth/login")
                .successHandler((req, res, auth) -> {
                    throttle.succeeded(req.getRemoteAddr());
                    write(json, res, 200, AuthController.Me.of(auth));
                })
                .failureHandler((req, res, e) -> {
                    throttle.failed(req.getRemoteAddr());
                    write(json, res, 401, new ApiError("unauthorized", "Wrong username or password."));
                })
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .logoutSuccessHandler((req, res, auth) -> res.setStatus(HttpServletResponse.SC_NO_CONTENT)))
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) ->
                    write(json, res, 401, new ApiError("unauthorized", "Sign in as the owner to do that.")))
                .accessDeniedHandler((req, res, ex) ->
                    write(json, res, 403, new ApiError("forbidden",
                        "The request was refused. Reload the page and try again."))))
            // 5 wrong passwords from one address in 15 minutes pauses that address (LoginThrottle).
            .addFilterBefore(new LoginThrottleFilter(throttle, json), UsernamePasswordAuthenticationFilter.class)
            // Don't start a session just because a visitor hit an owner-only URL.
            .requestCache(cache -> cache.requestCache(new NullRequestCache()))
            .httpBasic(AbstractHttpConfigurer::disable);
        return http.build();
    }

    /** GET /api/links?status=pending (or rejected) is the owner's review queue. */
    static boolean listsUnapprovedLinks(HttpServletRequest req) {
        if (!HttpMethod.GET.matches(req.getMethod())) return false;
        String path = req.getRequestURI().substring(req.getContextPath().length());
        String status = req.getParameter("status");
        return "/api/links".equals(path) && StringUtils.hasText(status) && !"approved".equalsIgnoreCase(status.trim());
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService ownerAccount(OwnerProperties props, PasswordEncoder encoder) {
        String stored;
        if (StringUtils.hasText(props.passwordHash())) {
            String hash = props.passwordHash().trim();
            stored = hash.startsWith("{") ? hash : "{bcrypt}" + hash;
        } else if (StringUtils.hasText(props.password())) {
            stored = encoder.encode(props.password());
        } else if (props.requirePassword()) {
            throw new IllegalStateException("No owner password is set. Set LINKINDEX_OWNER_PASSWORD_HASH "
                    + "(make one with: java -jar link-index.jar " + PasswordHashTool.FLAG + ").");
        } else {
            String generated = randomPassword();
            log.warn("No owner password is set, so this run uses a generated one: {}  "
                    + "Set LINKINDEX_OWNER_PASSWORD (or LINKINDEX_OWNER_PASSWORD_HASH) to choose your own.", generated);
            stored = encoder.encode(generated);
        }
        return new InMemoryUserDetailsManager(
                User.withUsername(props.username()).password(stored).roles(Owner.ROLE).build());
    }

    private static String randomPassword() {
        byte[] bytes = new byte[18];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static void write(ObjectMapper json, HttpServletResponse res, int status, Object body) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        json.writeValue(res.getOutputStream(), body);
    }
}
