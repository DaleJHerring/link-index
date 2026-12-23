package io.github.dalejherring.linkindex.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Behind Amazon CloudFront every connection comes from one of CloudFront's own addresses over plain HTTP.
 * This puts back what the visitor used: their address (the sign-in limit counts by it) and HTTPS
 * (cookies get Secure, and browsers are told to stay on HTTPS).
 * <p>
 * On only with linkindex.cloudfront=true, and only safe when nothing but CloudFront can reach the app:
 * anyone who could connect directly could write the header themselves. deploy/link-index.yaml's
 * firewall rule lets in CloudFront alone.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@ConditionalOnProperty("linkindex.cloudfront")
public class CloudFrontFilter extends OncePerRequestFilter {

    static final String VIEWER = "CloudFront-Viewer-Address";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String viewer = addressOf(request.getHeader(VIEWER));
        chain.doFilter(viewer == null ? request : new ViewerRequest(request, viewer), response);
    }

    /** The header is "address:port", IPv6 included, so the port is whatever follows the last colon. */
    static String addressOf(String header) {
        int colon = header == null ? -1 : header.lastIndexOf(':');
        return colon < 1 ? null : header.substring(0, colon).trim();
    }

    private static final class ViewerRequest extends HttpServletRequestWrapper {
        private final String address;

        ViewerRequest(HttpServletRequest request, String address) {
            super(request);
            this.address = address;
        }

        @Override public String getRemoteAddr() { return address; }
        @Override public String getRemoteHost() { return address; }
        @Override public boolean isSecure() { return true; }
        @Override public String getScheme() { return "https"; }
        @Override public int getServerPort() { return 443; }
    }
}
