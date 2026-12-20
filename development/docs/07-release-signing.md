# Release signing

RetroCam is signed with the `retrocam` alias in the shared keystore `~/Keys/aiyu-soft-android-keys.jsk`
(PKCS12, RSA 4096, valid 10,000 days from 2026-12-20).

- SHA-256 fingerprint: `40:B9:BD:07:08:0C:C1:85:B1:81:BE:7A:ED:2D:6D:98:CA:F2:1B:BF:D5:7E:D6:42:8B:9C:F9:82:4D:1B:F4:C0`
- Store and key passwords: see `~/Keys/README.md`. Never put them, the keystore or `keystore.properties` in this repo.
- Backup taken before the alias was added: `~/Keys/aiyu-soft-android-keys.jsk.bak-before-retrocam`.

Created with:

```bash
keytool -genkeypair -keystore ~/Keys/aiyu-soft-android-keys.jsk -storetype PKCS12 \
  -alias retrocam -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Ayaan, OU=RetroCam, O=aiyu-ayaan"   # passwords via -storepass:env / -keypass:env
```

Verify: `keytool -list -v -keystore ~/Keys/aiyu-soft-android-keys.jsk -alias retrocam`.

`apps/android/app/build.gradle.kts` defines a `release` signing config reading a git-ignored
`apps/android/keystore.properties`:

```properties
storeFile=/path/to/aiyu-soft-android-keys.jsk
storePassword=...
keyAlias=retrocam
keyPassword=...
```
