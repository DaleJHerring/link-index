package io.github.dalejherring.linkindex.support;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Locale;

/** Checksum tests for public receiving addresses. */
final class Addresses {

    private static final String BASE58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final String BECH32 = "qpzry9x8gf2tvdw0s3jn54khce6mua7l";

    private Addresses() {
    }

    /** Older addresses: one version byte, 20 bytes of hash, 4 bytes of checksum (double SHA-256). */
    static boolean base58Check(String a, int... versions) {
        BigInteger n = BigInteger.ZERO;
        for (char c : a.toCharArray()) {
            int d = BASE58.indexOf(c);
            if (d < 0) return false;
            n = n.multiply(BigInteger.valueOf(58)).add(BigInteger.valueOf(d));
        }
        byte[] digits = n.toByteArray();
        if (digits.length > 1 && digits[0] == 0) digits = Arrays.copyOfRange(digits, 1, digits.length);
        // each leading 1 stands for a zero byte
        int zeros = 0;
        while (zeros < a.length() && a.charAt(zeros) == '1') zeros++;
        if (n.signum() == 0 || zeros + digits.length != 25) return false;
        byte[] raw = new byte[25];
        System.arraycopy(digits, 0, raw, zeros, digits.length);
        byte[] sum = sha256(sha256(Arrays.copyOf(raw, 21)));
        if (!Arrays.equals(Arrays.copyOf(sum, 4), Arrays.copyOfRange(raw, 21, 25))) return false;
        return Arrays.stream(versions).anyMatch(v -> v == (raw[0] & 0xff));
    }

    /** SegWit and Taproot addresses, bc1... and ltc1... (BIP 173 and BIP 350). */
    static boolean segwit(String a, String prefix) {
        String lower = a.toLowerCase(Locale.ROOT);
        if (!a.equals(lower) && !a.equals(a.toUpperCase(Locale.ROOT))) return false;
        if (!lower.startsWith(prefix + "1") || lower.length() > 90) return false;
        int[] data = lower.substring(prefix.length() + 1).chars().map(BECH32::indexOf).toArray();
        if (data.length < 8 || Arrays.stream(data).anyMatch(d -> d < 0)) return false;

        int chk = 1;
        for (char c : prefix.toCharArray()) chk = polymod(chk, c >> 5);
        chk = polymod(chk, 0);
        for (char c : prefix.toCharArray()) chk = polymod(chk, c & 31);
        for (int d : data) chk = polymod(chk, d);

        int version = data[0];
        int bits = (data.length - 7) * 5;
        int bytes = bits / 8;
        int spare = bits % 8;
        if (spare > 4 || (data[data.length - 7] & ((1 << spare) - 1)) != 0) return false;
        // only the kinds wallets hand out today: version 0 (20 or 32 bytes) and Taproot
        if (version == 0) return chk == 1 && (bytes == 20 || bytes == 32);
        return version == 1 && chk == 0x2bc830a3 && bytes == 32;
    }

    private static int polymod(int chk, int value) {
        int top = chk >>> 25;
        chk = (chk & 0x1ffffff) << 5 ^ value;
        int[] gen = {0x3b6a57b2, 0x26508e6d, 0x1ea119fa, 0x3d4233dd, 0x2a1462b3};
        for (int i = 0; i < 5; i++) if ((top >> i & 1) == 1) chk ^= gen[i];
        return chk;
    }

    /** 0x and 40 hex digits whose capitals match the hash of the address (EIP-55). */
    static boolean ethereum(String a) {
        if (!a.matches("0x[0-9a-fA-F]{40}")) return false;
        String hex = a.substring(2);
        String lower = hex.toLowerCase(Locale.ROOT);
        byte[] hash = Keccak.hash256(lower.getBytes(StandardCharsets.US_ASCII));
        for (int i = 0; i < 40; i++) {
            char c = lower.charAt(i);
            int nibble = hash[i / 2] >> (i % 2 == 0 ? 4 : 0) & 0xf;
            if (hex.charAt(i) != (nibble >= 8 ? Character.toUpperCase(c) : c)) return false;
        }
        return true;
    }

    private static byte[] sha256(byte[] in) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(in);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
