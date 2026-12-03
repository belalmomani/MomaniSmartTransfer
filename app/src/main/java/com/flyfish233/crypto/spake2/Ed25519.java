package com.flyfish233.crypto.spake2;

import java.math.BigInteger;

/** Minimal edwards25519 arithmetic (affine, BigInteger). Slow but tiny and easy to check; pairing needs a handful of multiplications. */
final class Ed25519 {
    static final BigInteger P = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19));
    /** Order of the prime-order subgroup. */
    static final BigInteger L = BigInteger.ONE.shiftLeft(252).add(new BigInteger("27742317777372353535851937790883648493"));
    private static final BigInteger D = BigInteger.valueOf(-121665).multiply(BigInteger.valueOf(121666).modInverse(P)).mod(P);
    private static final BigInteger SQRT_M1 = BigInteger.TWO.modPow(P.subtract(BigInteger.ONE).shiftRight(2), P);

    /** A point (x, y) on the curve. */
    static final class Point {
        final BigInteger x, y;
        Point(BigInteger x, BigInteger y) { this.x = x; this.y = y; }
    }

    static final Point IDENTITY = new Point(BigInteger.ZERO, BigInteger.ONE);
    static final Point BASE = decode(hex("5866666666666666666666666666666666666666666666666666666666666666"));
    /** The two SPAKE2 points, as published in BoringSSL's spake25519.c. */
    static final Point M = decode(hex("5ada7e4bf6ddd9adb6626d32131c6b5c51a1e347a3478f53cfcf441b88eed12e"));
    static final Point N = decode(hex("10e3df0ae37d8e7a99b5fe74b44672103dbddcbd06af680d71329a11693bc778"));

    static Point add(Point a, Point b) {
        BigInteger x1y2 = a.x.multiply(b.y), y1x2 = a.y.multiply(b.x);
        BigInteger y1y2 = a.y.multiply(b.y), x1x2 = a.x.multiply(b.x);
        BigInteger dxy = D.multiply(x1x2).mod(P).multiply(y1y2).mod(P);
        BigInteger x3 = x1y2.add(y1x2).multiply(BigInteger.ONE.add(dxy).modInverse(P)).mod(P);
        BigInteger y3 = y1y2.add(x1x2).multiply(BigInteger.ONE.subtract(dxy).mod(P).modInverse(P)).mod(P);
        return new Point(x3, y3);
    }

    static Point negate(Point a) { return new Point(a.x.negate().mod(P), a.y); }

    /** [k]A for k >= 0, plain double-and-add. */
    static Point multiply(Point a, BigInteger k) {
        Point r = IDENTITY;
        for (int i = k.bitLength() - 1; i >= 0; i--) {
            r = add(r, r);
            if (k.testBit(i)) r = add(r, a);
        }
        return r;
    }

    static byte[] encode(Point a) {
        byte[] out = toLittleEndian(a.y, 32);
        if (a.x.testBit(0)) out[31] |= (byte) 0x80;
        return out;
    }

    /** Decodes a 32-byte point; throws if it isn't on the curve. */
    static Point decode(byte[] s) {
        if (s.length != 32) throw new IllegalArgumentException("A point is 32 bytes.");
        boolean odd = (s[31] & 0x80) != 0;
        byte[] yb = s.clone();
        yb[31] &= 0x7f;
        BigInteger y = fromLittleEndian(yb);
        if (y.compareTo(P) >= 0) throw new IllegalArgumentException("Not a valid point.");
        BigInteger y2 = y.multiply(y).mod(P);
        BigInteger u = y2.subtract(BigInteger.ONE).mod(P);
        BigInteger v = D.multiply(y2).add(BigInteger.ONE).mod(P);
        BigInteger x2 = u.multiply(v.modInverse(P)).mod(P);
        BigInteger x = x2.modPow(P.add(BigInteger.valueOf(3)).shiftRight(3), P);
        if (!x.multiply(x).mod(P).equals(x2)) x = x.multiply(SQRT_M1).mod(P);
        if (!x.multiply(x).mod(P).equals(x2)) throw new IllegalArgumentException("Not a valid point.");
        if (x.signum() == 0 && odd) throw new IllegalArgumentException("Not a valid point.");
        if (x.testBit(0) != odd) x = P.subtract(x);
        return new Point(x, y);
    }

    static BigInteger fromLittleEndian(byte[] b) {
        byte[] be = new byte[b.length + 1]; // leading zero keeps it positive
        for (int i = 0; i < b.length; i++) be[b.length - i] = b[i];
        return new BigInteger(be);
    }

    static byte[] toLittleEndian(BigInteger v, int len) {
        byte[] out = new byte[len];
        byte[] be = v.toByteArray();
        for (int i = 0; i < be.length && i < len + 1; i++) {
            int idx = be.length - 1 - i;
            if (i < len) out[i] = be[idx];
        }
        return out;
    }

    static byte[] hex(String h) {
        byte[] out = new byte[h.length() / 2];
        for (int i = 0; i < out.length; i++) out[i] = (byte) Integer.parseInt(h.substring(2 * i, 2 * i + 2), 16);
        return out;
    }

    private Ed25519() {}
}
