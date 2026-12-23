package io.github.dalejherring.linkindex.support;

/**
 * Keccak-256, the hash Ethereum uses. Java's own SHA3-256 is the later standard, which pads differently
 * and gives other answers. Here only for address checksums, on inputs under 136 bytes.
 */
final class Keccak {

    private static final int RATE = 136;

    private Keccak() {
    }

    static byte[] hash256(byte[] in) {
        if (in.length >= RATE) throw new IllegalArgumentException("one block only");
        byte[] block = new byte[RATE];
        System.arraycopy(in, 0, block, 0, in.length);
        block[in.length] = 0x01;
        block[RATE - 1] |= (byte) 0x80;

        long[] a = new long[25];
        for (int i = 0; i < RATE; i++) a[i / 8] |= (block[i] & 0xffL) << (8 * (i % 8));
        permute(a);
        byte[] out = new byte[32];
        for (int i = 0; i < 32; i++) out[i] = (byte) (a[i / 8] >>> (8 * (i % 8)));
        return out;
    }

    private static void permute(long[] a) {
        int lfsr = 1;
        for (int round = 0; round < 24; round++) {
            // theta
            long[] c = new long[5];
            for (int x = 0; x < 5; x++) c[x] = a[x] ^ a[x + 5] ^ a[x + 10] ^ a[x + 15] ^ a[x + 20];
            for (int x = 0; x < 5; x++) {
                long d = c[(x + 4) % 5] ^ Long.rotateLeft(c[(x + 1) % 5], 1);
                for (int y = 0; y < 25; y += 5) a[x + y] ^= d;
            }
            // rho and pi
            int x = 1, y = 0;
            long cur = a[1];
            for (int t = 0; t < 24; t++) {
                int ny = (2 * x + 3 * y) % 5;
                x = y;
                y = ny;
                long next = a[x + 5 * y];
                a[x + 5 * y] = Long.rotateLeft(cur, (t + 1) * (t + 2) / 2 % 64);
                cur = next;
            }
            // chi
            for (int row = 0; row < 25; row += 5) {
                long[] r = {a[row], a[row + 1], a[row + 2], a[row + 3], a[row + 4]};
                for (int i = 0; i < 5; i++) a[row + i] = r[i] ^ (~r[(i + 1) % 5] & r[(i + 2) % 5]);
            }
            // iota: the round constant comes from a small shift register
            for (int j = 0; j < 7; j++) {
                if ((lfsr & 1) == 1) a[0] ^= 1L << ((1 << j) - 1);
                lfsr = lfsr << 1 ^ (lfsr >> 7) * 0x171;
            }
        }
    }
}
