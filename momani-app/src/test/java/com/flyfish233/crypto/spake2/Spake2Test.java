package com.flyfish233.crypto.spake2;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import org.junit.Test;

public class Spake2Test {
    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02x", x));
        return s.toString();
    }

    @Test public void curveArithmeticMatchesRfc8032() throws Exception {
        byte[] seed = Ed25519.hex("9d61b19deffd5a60ba844af492ec2cc44449c5697b326919703bac031cae7f60");
        byte[] h = MessageDigest.getInstance("SHA-512").digest(seed);
        byte[] s = Arrays.copyOf(h, 32);
        s[0] &= 248; s[31] &= 127; s[31] |= 64;
        String pub = hex(Ed25519.encode(Ed25519.multiply(Ed25519.BASE, Ed25519.fromLittleEndian(s))));
        assertEquals("d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a", pub);
    }

    @Test public void groupOrderAndSpakePoints() {
        Ed25519.Point lb = Ed25519.multiply(Ed25519.BASE, Ed25519.L);
        assertTrue(lb.x.signum() == 0 && lb.y.equals(BigInteger.ONE));
        assertEquals("5ada7e4bf6ddd9adb6626d32131c6b5c51a1e347a3478f53cfcf441b88eed12e", hex(Ed25519.encode(Ed25519.M)));
        assertEquals("10e3df0ae37d8e7a99b5fe74b44672103dbddcbd06af680d71329a11693bc778", hex(Ed25519.encode(Ed25519.N)));
    }

    @Test public void bothSidesDeriveTheSameKey() {
        byte[] pw = "123456".getBytes(StandardCharsets.UTF_8);
        Spake2Context a = Spake2Context.forPairing(Spake2Role.Alice), b = Spake2Context.forPairing(Spake2Role.Bob);
        byte[] ma = a.generateMessage(pw), mb = b.generateMessage(pw);
        byte[] ka = a.processMessage(mb), kb = b.processMessage(ma);
        assertEquals(64, ka.length);
        assertArrayEquals(ka, kb);
    }

    @Test public void aWrongPasswordGivesADifferentKey() {
        Spake2Context a = Spake2Context.forPairing(Spake2Role.Alice), b = Spake2Context.forPairing(Spake2Role.Bob);
        byte[] ma = a.generateMessage("123456".getBytes(StandardCharsets.UTF_8));
        byte[] mb = b.generateMessage("654321".getBytes(StandardCharsets.UTF_8));
        assertFalse(Arrays.equals(a.processMessage(mb), b.processMessage(ma)));
    }
}
