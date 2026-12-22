# Google Play Store Readiness Checklist — DNS Guard

> **Note:** Meeting technical requirements does not guarantee Google Play approval. Review the current Play Console policy before submission.

## 1. Target SDK & Build
- [x] `targetSdk = 36` (Android 16) configured (Google Play requirement effective August 31, 2026).
- [x] `minSdk = 26` (Android 8.0).
- [x] Release signing configuration template in `app/build.gradle.kts` (uses environment variables / `keystore.properties`, zero hardcoded secrets).
- [ ] Run `./gradlew :app:bundleRelease` locally with your release keystore to generate the signed AAB.

## 2. `VpnService` Policy Compliance
- [x] Uses `android.permission.BIND_VPN_SERVICE` on `DnsGuardVpnService`.
- [x] Uses `FOREGROUND_SERVICE_SPECIAL_USE` / `FOREGROUND_SERVICE_SYSTEM_EXEMPTED` declaration reviewed for targetSdk 36.
- [x] Prominent disclosure screen shown **before** calling `VpnService.prepare()`, requiring explicit affirmative consent.
- [x] Only routes virtual DNS server IPs (`10.255.255.2/32`, `fd00:1::2/128`); does not hijack or monetize non-DNS traffic.
- [x] Upstream DNS queries encrypted via DoH (HTTPS/TLS 1.3+).
- [ ] Complete the **VPN Service Declaration Form** in Play Console (Category: *Device security* / *Network-related tools* — verify exact wording against current Play Console prompts).
- [ ] Record a <= 90-second video demonstrating app launch, full prominent disclosure & consent, granting `VpnService`, and declining `VpnService`.

## 3. Data Safety & Permissions
- [x] No Firebase, no ad SDK, no analytics SDK.
- [x] Minimum permissions: `INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` (optional auto-start).
- [x] Host `PRIVACY_POLICY.md` at a public HTTPS URL and link it in Play Console.
- [x] Declare in Data Safety: *No data collected by developer; no data shared with third parties.*

## 4. Known Limitations to Document in Store Listing
- Cannot block first-party or in-stream video ads delivered from content domains.
- Cannot run simultaneously with another VPN app.
- Browser-level Secure DNS or Android Private DNS (Strict mode) may bypass local filtering.
