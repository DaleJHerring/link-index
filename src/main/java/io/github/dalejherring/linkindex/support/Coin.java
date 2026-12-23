package io.github.dalejherring.linkindex.support;

import io.github.dalejherring.linkindex.settings.SiteSettings;
import io.github.dalejherring.linkindex.web.ApiException;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * The coins the Support page takes, and the check each receiving address must pass before it is saved.
 * <p>
 * All three have a checksum inside the address, so a mistyped or cut-off address is refused here instead
 * of losing someone's tip. That is why coins whose addresses carry none (Solana, for one) aren't on the list.
 * <p>
 * The site only ever needs public addresses. Anything that looks like a private key or recovery phrase is
 * refused, and no message repeats what was typed.
 */
public enum Coin {

    BTC("Bitcoin", "bitcoin:", "Send only bitcoin, on the Bitcoin network.", SiteSettings::getTipBtc) {
        @Override boolean valid(String a) {
            return a.toLowerCase().startsWith("bc1") ? Addresses.segwit(a, "bc") : Addresses.base58Check(a, 0x00, 0x05);
        }
    },
    ETH("Ethereum", "ethereum:", "Send only ether (ETH), on the Ethereum main network.", SiteSettings::getTipEth) {
        @Override boolean valid(String a) {
            return Addresses.ethereum(a);
        }

        @Override String hint(String a) {
            // all one case is a real address with its checksum thrown away: a typo in it can't be caught
            if (a.matches("0x([0-9a-f]{40}|[0-9A-F]{40})")) {
                return "That Ethereum address has no capital and small letters mixed, so a typo in it can't be caught. "
                        + "Copy it from your wallet's Receive screen.";
            }
            return super.hint(a);
        }
    },
    LTC("Litecoin", "litecoin:", "Send only litecoin, on the Litecoin network.", SiteSettings::getTipLtc) {
        @Override boolean valid(String a) {
            return a.toLowerCase().startsWith("ltc1") ? Addresses.segwit(a, "ltc") : Addresses.base58Check(a, 0x30, 0x32);
        }
    };

    static final String SECRET = "That looks like a private key or recovery phrase, so it was not saved. Never paste one "
            + "anywhere: whoever has it can take everything in the wallet. If it's real, move the money to a new wallet. "
            + "This box takes only the public address from your wallet's Receive screen.";

    private static final Pattern WORDS = Pattern.compile("(?U)\\w+(?:\\W+\\w+){4,}");
    private static final Pattern HEX_KEY = Pattern.compile("(?i)(0x)?[0-9a-f]{64}");
    /** Bitcoin and Litecoin private keys in wallet import format. */
    private static final Pattern WIF = Pattern.compile("[5KLT6][1-9A-HJ-NP-Za-km-z]{50,51}");
    /** xprv, yprv, zprv, Ltpv and friends; the public twins (xpub...) reveal every address in the wallet. */
    private static final Pattern EXTENDED = Pattern.compile("(?i)([a-z]prv|ltpv|mtpv|[a-z]pub|ltub|mtub)[0-9a-z]{50,}");

    private final String label;
    private final String scheme;
    private final String warning;
    private final Function<SiteSettings, String> saved;

    Coin(String label, String scheme, String warning, Function<SiteSettings, String> saved) {
        this.label = label;
        this.scheme = scheme;
        this.warning = warning;
        this.saved = saved;
    }

    abstract boolean valid(String address);

    String hint(String address) {
        return "That isn't a complete " + label + " address. Copy it again from your wallet's Receive screen.";
    }

    /** The address, trimmed and safe to publish; "" when left empty. Anything else is a 400 with the reason. */
    public String check(String typed) {
        String a = typed.trim();
        if (a.isEmpty()) return "";
        if (looksSecret(a)) throw ApiException.badRequest(SECRET);
        if (a.length() > 100 || !StandardCharsets.US_ASCII.newEncoder().canEncode(a) || !valid(a)) {
            throw ApiException.badRequest(hint(a));
        }
        return a;
    }

    static boolean looksSecret(String a) {
        return WORDS.matcher(a).find() || HEX_KEY.matcher(a).matches() || WIF.matcher(a).matches()
                || EXTENDED.matcher(a).matches();
    }

    public String label() { return label; }
    public String warning() { return warning; }
    public String addressIn(SiteSettings s) { return saved.apply(s); }

    /** What the QR code holds: naming the coin lets a wallet refuse the wrong one. */
    public String uri(String address) { return scheme + address; }

    public static boolean anySet(SiteSettings s) {
        return Arrays.stream(values()).anyMatch(c -> !c.addressIn(s).isEmpty());
    }
}
