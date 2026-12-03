package com.flyfish233.crypto.spake2;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;

/**
 * SPAKE2 over edwards25519, byte-compatible with BoringSSL's SPAKE25519 as used by Android 11+ wireless
 * debugging pairing. Written for this app (Apache-2.0) from the published BoringSSL algorithm; it takes the
 * place of the GPL-3.0 "spake2-java" library that Kadb would otherwise pull in, and exposes the same
 * package and method names so Kadb's pairing code can call it unchanged.
 *
 * <p>Use a fresh context per pairing attempt.
 */
public final class Spake2Context implements AutoCloseable {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final Spake2Role role;
    private final byte[] myName;
    private final byte[] theirName;
    private BigInteger privateKey;
    private BigInteger passwordScalar;
    private byte[] passwordHash;
    private byte[] myMessage;
    private int state; // 0 new, 1 message generated, 2 key derived
    private boolean noPasswordScalarHack;

    public Spake2Context(Spake2Role role, byte[] myName, byte[] theirName) {
        this.role = role;
        this.myName = myName.clone();
        this.theirName = theirName.clone();
    }

    public Spake2Context(Spake2Role role, String myName, String theirName) {
        this(role, myName.getBytes(StandardCharsets.UTF_8), theirName.getBytes(StandardCharsets.UTF_8));
    }

    /** A context with the names Android's adb pairing uses (each ends with a NUL byte, as in AOSP). */
    public static Spake2Context forPairing(Spake2Role role) {
        byte[] client = "adb pair client\0".getBytes(StandardCharsets.UTF_8);
        byte[] server = "adb pair server\0".getBytes(StandardCharsets.UTF_8);
        return role == Spake2Role.Alice ? new Spake2Context(role, client, server) : new Spake2Context(role, server, client);
    }

    /** Only for talking to very old BoringSSL builds; never needed for Android 11+. */
    public void setDisablePasswordScalarHack(boolean disable) {
        this.noPasswordScalarHack = disable;
    }

    /** The 32-byte message to send to the peer. */
    public byte[] generateMessage(byte[] password) {
        if (state != 0) throw new IllegalStateException("The message was already generated.");
        byte[] priv = new byte[64];
        RANDOM.nextBytes(priv);
        // Multiplying by the cofactor (8) keeps everything in the prime-order subgroup.
        privateKey = Ed25519.fromLittleEndian(priv).mod(Ed25519.L).shiftLeft(3);
        passwordHash = sha512(password);
        passwordScalar = Ed25519.fromLittleEndian(passwordHash).mod(Ed25519.L);
        if (!noPasswordScalarHack) passwordScalar = passwordScalar.shiftLeft(3);

        Ed25519.Point mine = Ed25519.multiply(Ed25519.BASE, privateKey);
        Ed25519.Point mask = Ed25519.multiply(role == Spake2Role.Alice ? Ed25519.M : Ed25519.N, passwordScalar);
        myMessage = Ed25519.encode(Ed25519.add(mine, mask));
        state = 1;
        return myMessage.clone();
    }

    /** Takes the peer's 32-byte message and returns the 64-byte shared key. */
    public byte[] processMessage(byte[] theirMessage) {
        if (state != 1) throw new IllegalStateException("Call generateMessage first, and only once.");
        if (theirMessage.length != 32) throw new IllegalArgumentException("The peer's message must be 32 bytes.");
        state = 2;
        Ed25519.Point q = Ed25519.decode(theirMessage);
        Ed25519.Point theirMask = Ed25519.multiply(role == Spake2Role.Alice ? Ed25519.N : Ed25519.M, passwordScalar);
        Ed25519.Point unmasked = Ed25519.add(q, Ed25519.negate(theirMask));
        byte[] shared = Ed25519.encode(Ed25519.multiply(unmasked, privateKey));

        MessageDigest sha = sha512();
        boolean alice = role == Spake2Role.Alice;
        update(sha, alice ? myName : theirName);
        update(sha, alice ? theirName : myName);
        update(sha, alice ? myMessage : theirMessage);
        update(sha, alice ? theirMessage : myMessage);
        update(sha, shared);
        update(sha, passwordHash);
        return sha.digest();
    }

    @Override
    public void close() {
        privateKey = null;
        passwordScalar = null;
        if (passwordHash != null) Arrays.fill(passwordHash, (byte) 0);
        passwordHash = null;
        myMessage = null;
    }

    /** Each item is hashed behind its length as 8 little-endian bytes. */
    private static void update(MessageDigest sha, byte[] data) {
        byte[] len = new byte[8];
        long n = data.length;
        for (int i = 0; i < 8; i++) { len[i] = (byte) n; n >>>= 8; }
        sha.update(len);
        sha.update(data);
    }

    private static MessageDigest sha512() {
        try { return MessageDigest.getInstance("SHA-512"); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    private static byte[] sha512(byte[] data) { return sha512().digest(data); }
}
