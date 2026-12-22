# DNS Guard — Android Privacy & DNS Protection Suite

A local-first, privacy-focused Android DNS ad, tracker, and malware blocker built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Android `VpnService`**, and **encrypted DNS-over-HTTPS (RFC 8484)**.

- **No Firebase** · **No Cloud Database** · **No Analytics SDK** · **100% On-Device Filtering**
- **Theme:** Midnight Sapphire Liquid Glass (`#070B19` → `#0E1A36`) with bespoke crystal-shield & Game Mode artwork in `app/src/main/res/drawable-nodpi/`.

---

## Architecture & Modules

```text
DNSGuard/
├── app/                     # Entry point, Liquid Glass theme, Manifest, navigation, drawables
├── core/                    # Models, DomainNormalizer, HealthScore, QrConfigCodec, Diagnostics
├── core-network/            # DohClient (RFC 8484), DnsBenchmarkEngine, DnsPlaygroundClient, RdapLookupClient
├── core-database/           # Room v2 DB (blocklists, domain_rules, dns_events, timeline_events, profiles)
├── core-preferences/        # DataStore Preferences
├── dns-engine/              # DnsPacketCodec (IPv4/IPv6+UDP), DomainFilterEngine, DnsCache, AdBlockTestLab, JUnit tests
├── vpn-service/             # DnsGuardVpnService (DNS-only /32 & /128), DnsGuardTileService, NetworkDiagnosticsHelper
├── blocklist-manager/       # HostsParser, BlocklistDownloader (HTTPS/15MB), BlocklistIntelligence, WorkManager worker
├── statistics/              # Local aggregation & retention pruning
├── feature-dashboard/       # Onboarding, Prominent VPN Disclosure, Liquid Glass Home Screen
├── feature-providers/       # DNS Provider selection & Custom DoH/DoT configuration
├── feature-blocklists/      # Blocklist Manager & Whitelist/Blacklist exceptions
├── feature-activity/        # Activity & Statistics dashboard
├── feature-settings/        # Settings, About & Privacy Policy
├── gradle/                  # libs.versions.toml (AGP 8.9.1 / API 36) & wrapper config (Gradle 8.11.1)
└── .github/workflows/       # android-build.yml (GitHub Actions CI/CD)
```

---

## Tech Stack & Compatibility

- **compileSdk / targetSdk:** `36` (Android 16 — meets Google Play's August 31, 2026 requirement)
- **minSdk:** `26` (Android 8.0 Oreo)
- **AGP:** `8.9.1` (verified minimum for API 36)
- **Gradle:** `8.11.1`
- **JDK:** `17`
- **Kotlin / Compose:** `2.0.21` / Compose BOM `2024.12.01`

---

## Termux Compatibility — Honest Reality Check

**Important:** Google does **not** ship official Linux/ARM64 `aapt2` or SDK build-tools binaries. Native Termux builds targeting **API 35/36** commonly fail with `aapt2: syntax error: unexpected ')'` or `RES_TABLE_TYPE_TYPE` resource-table errors even when using Termux's packaged `aapt2`.

### Recommended Workflow from Termux
Use **Termux** to edit code, push to GitHub, and install APKs—and let **GitHub Actions (`ubuntu-latest`, `x86_64`)** compile and test the APK cleanly in the cloud:

```bash
# 1. Termux setup
pkg update && pkg upgrade -y
pkg install -y git unzip gh

# 2. Clone your repository
git clone https://github.com/<YOUR_USER>/DNSGuard.git
cd DNSGuard

# 3. Push changes to trigger automatic APK build on GitHub Actions
git add .
git commit -m "Update DNS Guard"
git push origin main

# 4. Trigger or download the APK artifact with GitHub CLI
gh run list --workflow=android-build.yml
gh run download <RUN_ID> -n dns-guard-debug-apk
```

### Installing the APK
- Copy `app-debug.apk` from `app/build/outputs/apk/debug/` (or the downloaded GitHub Actions artifact) to your phone's storage and open it to install (allow *Install unknown apps* for your file manager/Termux).

---

## Building Locally (Android Studio / Linux x86_64)

```bash
./gradlew testDebugUnitTest
./gradlew :app:assembleDebug
```

APK output paths:
- **Debug APK:** `app/build/outputs/apk/debug/app-debug.apk`
- **Release APK:** `app/build/outputs/apk/release/app-release.apk`
- **Release AAB:** `app/build/outputs/bundle/release/app-release.aab`

*(Note: If `gradle/wrapper/gradle-wrapper.jar` is not present locally, run `gradle wrapper --gradle-version 8.11.1` once or open the folder in Android Studio. GitHub Actions automatically provisions Gradle `8.11.1` via `gradle/actions/setup-gradle@v4`.)*

---

## Secure Release Signing (Zero Hardcoded Secrets)

Never commit `.jks` / `.keystore` files or passwords. Configure either:

1. **GitHub Actions Secrets** (*Settings → Secrets and variables → Actions*):
   - `ANDROID_KEYSTORE_BASE64` — base64-encoded `.jks` keystore (`base64 -w0 release.jks`)
   - `ANDROID_KEYSTORE_PASSWORD`
   - `ANDROID_KEY_ALIAS`
   - `ANDROID_KEY_PASSWORD`
2. **Local `keystore.properties` (gitignored):**
   ```properties
   storeFile=/secure/path/to/release.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=YOUR_KEY_ALIAS
   keyPassword=YOUR_KEY_PASSWORD
   ```

Debug builds work without any keystore configured.

---

## Permissions & Privacy

| Permission | Purpose |
|---|---|
| `INTERNET` | Encrypted DoH upstream DNS & HTTPS blocklist downloads |
| `ACCESS_NETWORK_STATE` | Detect Wi-Fi / mobile data changes and offline state |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Persistent local `VpnService` notification |
| `POST_NOTIFICATIONS` | Optional protection status notification |
| `RECEIVE_BOOT_COMPLETED` | Optional auto-start on boot (user-controlled) |

- DNS Guard uses **DNS-only `/32` and `/128` host routes** so normal app traffic bypasses the TUN interface.
- Zero developer servers, zero Firebase, zero analytics, zero telemetry.

---

## Known Limitations

- DNS-level blocking cannot block first-party or in-stream video ads served from content domains.
- Encrypted DNS (DoH) protects DNS lookups from local eavesdroppers; it does **not** make browsing anonymous.
- Android permits only one active VPN at a time.
- Browser-level Secure DNS or Android Private DNS (Strict mode) may bypass local filtering.
- In this generation sandbox (no Android SDK / no outbound internet), Gradle compilation and device tests were **not** executed; run GitHub Actions or Android Studio to verify the final APK binary.

---

## License

TBD by repository owner. All source code in DNS Guard is an original implementation referencing official Android APIs (zero GPL code copied from DNSNet or Bloki). Third-party blocklists retain their own licenses (e.g., StevenBlack/hosts: MIT).
