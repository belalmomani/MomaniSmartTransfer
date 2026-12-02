# Pairing notes

Kadb (Apache-2.0) implements the Android 11+ pairing protocol (TLS, AES-GCM PeerInfo) but depends on spake2-java (GPL-3.0) for SPAKE2.
This app excludes that dependency and ships its own `com.flyfish233.crypto.spake2.Spake2Context` / `Spake2Role` with the same names:
`new Spake2Context(role, myName, theirName)`, `forPairing(role)`, `generateMessage(byte[])`, `processMessage(byte[])`, `close()`.

Verified here (JVM tests): edwards25519 arithmetic (RFC 8032 vector), M/N points from BoringSSL, Alice/Bob agree, wrong password differs.
NOT verified here: a real handshake with a TV, and that Kadb 2.1.5 only uses the methods above.

If pairing crashes with `NoSuchMethodError` / `ClassNotFoundException` mentioning `spake2`, send me the stack trace: it names the missing method and I add it.
Algorithm facts used (from AOSP `pairing_auth.cpp` and BoringSSL `spake25519.c`): names "adb pair client\0" / "adb pair server\0", Alice = client,
password = pairing code + TLS-exported key, password scalar = 8 * (SHA-512(password) mod l), private = 8 * (random mod l),
message = x*B + w*M (Alice) / w*N (Bob), key = SHA-512 over length-prefixed (names, messages, shared point, password hash).
