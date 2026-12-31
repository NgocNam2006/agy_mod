package com.agy.ui;

import android.graphics.Bitmap;
import android.graphics.Color;

/**
 * Compact, zero-dependency ISO/IEC 18004 QR Code encoder (Version 3-L, 29x29 modules).
 * Encodes UTF-8 payloads up to 53 bytes (ideal for Wi-Fi LAN URLs like http://192.168.1.50:5173).
 */
public final class MiniQrEncoder {

    private static final int SIZE = 29;
    private static final int DATA_CODEWORDS = 55;
    private static final int EC_CODEWORDS = 15;
    // Format info for ECC-L (01) + Mask 0 (000): 111011111000100 = 0x77C4
    private static final int FORMAT_BITS_L_MASK0 = 0x77C4;

    private MiniQrEncoder() {
    }

    public static Bitmap encodeToBitmap(String text, int pixelSize) {
        try {
            byte[] payload = text.getBytes("UTF-8");
            if (payload.length > 53) {
                byte[] cut = new byte[53];
                System.arraycopy(payload, 0, cut, 0, 53);
                payload = cut;
            }
            boolean[][] m = buildMatrix(payload);
            int quiet = 4;
            int totalModules = SIZE + quiet * 2;
            int scale = Math.max(4, pixelSize / totalModules);
            int dim = totalModules * scale;
            int[] pixels = new int[dim * dim];
            for (int i = 0; i < pixels.length; i++) pixels[i] = Color.WHITE;

            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    if (m[r][c]) {
                        int y0 = (r + quiet) * scale;
                        int x0 = (c + quiet) * scale;
                        for (int dy = 0; dy < scale; dy++) {
                            int rowOff = (y0 + dy) * dim + x0;
                            for (int dx = 0; dx < scale; dx++) {
                                pixels[rowOff + dx] = Color.BLACK;
                            }
                        }
                    }
                }
            }
            Bitmap bmp = Bitmap.createBitmap(dim, dim, Bitmap.Config.ARGB_8888);
            bmp.setPixels(pixels, 0, dim, 0, 0, dim, dim);
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean[][] buildMatrix(byte[] payload) {
        byte[] data = encodeDataCodewords(payload);
        byte[] ec = computeReedSolomon(data, EC_CODEWORDS);
        byte[] all = new byte[DATA_CODEWORDS + EC_CODEWORDS];
        System.arraycopy(data, 0, all, 0, DATA_CODEWORDS);
        System.arraycopy(ec, 0, all, DATA_CODEWORDS, EC_CODEWORDS);

        boolean[][] modules = new boolean[SIZE][SIZE];
        boolean[][] isFunction = new boolean[SIZE][SIZE];

        drawFinder(modules, isFunction, 0, 0);
        drawFinder(modules, isFunction, 0, SIZE - 7);
        drawFinder(modules, isFunction, SIZE - 7, 0);
        drawAlignment(modules, isFunction, 22, 22);

        // Timing patterns
        for (int i = 8; i < SIZE - 8; i++) {
            boolean dark = (i % 2 == 0);
            modules[6][i] = dark;
            isFunction[6][i] = true;
            modules[i][6] = dark;
            isFunction[i][6] = true;
        }

        // Reserve format info + dark module
        for (int i = 0; i < 9; i++) {
            isFunction[8][i] = true;
            isFunction[i][8] = true;
        }
        for (int i = SIZE - 8; i < SIZE; i++) {
            isFunction[8][i] = true;
            isFunction[i][8] = true;
        }
        modules[21][8] = true;
        isFunction[21][8] = true;

        // Place data + EC bits in standard zigzag order
        int bitIdx = 0;
        int totalBits = all.length * 8;
        boolean upward = true;
        for (int right = SIZE - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5;
            for (int step = 0; step < SIZE; step++) {
                int r = upward ? (SIZE - 1 - step) : step;
                for (int dx = 0; dx < 2; dx++) {
                    int c = right - dx;
                    if (!isFunction[r][c]) {
                        boolean bit = false;
                        if (bitIdx < totalBits) {
                            bit = ((all[bitIdx >>> 3] >>> (7 - (bitIdx & 7))) & 1) != 0;
                        }
                        // Mask 0: (r + c) % 2 == 0
                        if (((r + c) & 1) == 0) bit = !bit;
                        modules[r][c] = bit;
                        bitIdx++;
                    }
                }
            }
            upward = !upward;
        }

        // Write 15-bit format info (MSB = bit 14 down to LSB = bit 0)
        int fmt = FORMAT_BITS_L_MASK0;
        for (int i = 0; i <= 5; i++) modules[8][i] = ((fmt >>> (14 - i)) & 1) != 0;
        modules[8][7] = ((fmt >>> 8) & 1) != 0;
        modules[8][8] = ((fmt >>> 7) & 1) != 0;
        modules[7][8] = ((fmt >>> 6) & 1) != 0;
        for (int i = 9; i < 15; i++) modules[14 - i][8] = ((fmt >>> (14 - i)) & 1) != 0;

        for (int i = 0; i < 8; i++) modules[8][SIZE - 1 - i] = ((fmt >>> i) & 1) != 0;
        for (int i = 8; i < 15; i++) modules[SIZE - 15 + i][8] = ((fmt >>> i) & 1) != 0;

        return modules;
    }

    private static void drawFinder(boolean[][] m, boolean[][] fn, int top, int left) {
        for (int dy = -1; dy <= 7; dy++) {
            for (int dx = -1; dx <= 7; dx++) {
                int r = top + dy, c = left + dx;
                if (r < 0 || r >= SIZE || c < 0 || c >= SIZE) continue;
                int dist = Math.max(Math.abs(dy - 3), Math.abs(dx - 3));
                m[r][c] = (dist != 2 && dist != 4);
                fn[r][c] = true;
            }
        }
    }

    private static void drawAlignment(boolean[][] m, boolean[][] fn, int cr, int cc) {
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                int dist = Math.max(Math.abs(dy), Math.abs(dx));
                m[cr + dy][cc + dx] = (dist != 1);
                fn[cr + dy][cc + dx] = true;
            }
        }
    }

    private static byte[] encodeDataCodewords(byte[] payload) {
        int[] bits = new int[DATA_CODEWORDS * 8];
        int pos = 0;
        // Mode: 0100 (Byte)
        pos = putBits(bits, pos, 0x4, 4);
        // Length: 8 bits
        pos = putBits(bits, pos, payload.length, 8);
        for (byte b : payload) {
            pos = putBits(bits, pos, b & 0xFF, 8);
        }
        // Terminator up to 4 zero bits
        int term = Math.min(4, bits.length - pos);
        pos += term;
        // Pad to byte boundary
        while ((pos & 7) != 0) pos++;

        byte[] out = new byte[DATA_CODEWORDS];
        int byteIdx = 0;
        for (int i = 0; i < pos; i += 8) {
            int v = 0;
            for (int b = 0; b < 8; b++) v = (v << 1) | bits[i + b];
            out[byteIdx++] = (byte) v;
        }
        int padIdx = 0;
        while (byteIdx < DATA_CODEWORDS) {
            out[byteIdx++] = (byte) ((padIdx++ & 1) == 0 ? 0xEC : 0x11);
        }
        return out;
    }

    private static int putBits(int[] bits, int pos, int val, int count) {
        for (int i = count - 1; i >= 0; i--) {
            bits[pos++] = (val >>> i) & 1;
        }
        return pos;
    }

    private static byte[] computeReedSolomon(byte[] data, int degree) {
        int[] gen = new int[degree];
        gen[degree - 1] = 1;
        int root = 1;
        for (int i = 0; i < degree; i++) {
            for (int j = 0; j < degree; j++) {
                gen[j] = gfMul(gen[j], root);
                if (j + 1 < degree) gen[j] ^= gen[j + 1];
            }
            root = gfMul(root, 2);
        }
        int[] rem = new int[degree];
        for (byte b : data) {
            int factor = (b & 0xFF) ^ rem[0];
            System.arraycopy(rem, 1, rem, 0, degree - 1);
            rem[degree - 1] = 0;
            for (int j = 0; j < degree; j++) {
                rem[j] ^= gfMul(gen[j], factor);
            }
        }
        byte[] ec = new byte[degree];
        for (int i = 0; i < degree; i++) ec[i] = (byte) rem[i];
        return ec;
    }

    private static int gfMul(int a, int b) {
        int res = 0;
        for (int i = 0; i < 8; i++) {
            if ((b & 1) != 0) res ^= a;
            boolean hi = (a & 0x80) != 0;
            a = (a << 1) & 0xFF;
            if (hi) a ^= 0x1D;
            b >>>= 1;
        }
        return res;
    }
}
