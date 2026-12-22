# DNS Guard — Stage 1 Research & Technical Architecture Plan

## 1. Open-Source Reference Audit & Licensing

| Project | Verified License | Commercial / Proprietary Reuse | Architectural Takeaways |
|---|---|---|---|
| **DNSNet** (`t895/DNSNet`) | GPL-3.0-or-later | Copyleft; do **not** copy code into non-GPLv3 builds. | Clean Kotlin DNS-only local VPN pattern; hosts parsing and domain cache design studied conceptually only. |
| **Bloki** (`ordenada/bloki`) | GPL-3.0 | Copyleft; do **not** copy code into non-GPLv3 builds. | Minimalist on-device DoH-over-local-VPN approach studied conceptually. |
| **RethinkDNS** (`celzero/rethink-app`) | Apache-2.0 | Permissive with attribution & NOTICE retention. | Demonstrates robust multi-network callback handling, DoH/DoT abstraction, and strict zero-tracker design. |

**Decision:** All code in DNS Guard is an **original implementation** authored cleanly from Android official APIs (`VpnService`, `ConnectivityManager`, OkHttp, Room, DataStore, Jetpack Compose). Zero GPL code is copied.

## 2. Blocklist Source Audit

| Source | Typical Format | License | Notes |
|---|---|---|---|
| **StevenBlack/hosts** | Unified hosts (`0.0.0.0 domain`) | MIT | Actively maintained aggregator; attribution required. |
| **AdAway Default** (`adaway.org/hosts.txt`) | Hosts (`127.0.0.1 domain`) | GPLv3+ (software); list compiles community sources | Verify downstream source licenses before bundling statically; safer to let users fetch/enable remote URL. |
| **Peter Lowe / pgl.yoyo.org** | Hosts / domain list | Custom permissive / McRae GPL reference on site | Reliable lightweight ad/tracker domain list. |

**Safety policy:** Never bundle remote executables. Enforce HTTPS-only fetches, response size cap (15 MB max per list), strict line-by-line domain syntax validation, atomic replace on success, and duplicate removal.

## 3. Networking Architecture: DNS-Only Local `VpnService`

To avoid breaking non-DNS traffic or acting as a full packet proxy:
1. Establish a local TUN interface with virtual private addresses:
   - IPv4: `10.255.255.1/32`, DNS server: `10.255.255.2`
   - IPv6 (when enabled): `fd00:1::1/128`, DNS server: `fd00:1::2`
2. Add **host-specific `/32` and `/128` routes ONLY for the virtual DNS servers** (`10.255.255.2/32` and `fd00:1::2/128`).
   - All normal HTTP/HTTPS/media/messaging traffic bypasses the TUN completely and flows directly over the OS default network.
3. Read raw IPv4/IPv6 + UDP (and optionally fallback TCP) packets destined for port 53 from the TUN file descriptor.
4. Parse the DNS query safely (bounds-checked, max UDP length 4096, malformed packet drop without crash).
5. Run `DomainFilterEngine.evaluate(qname)`:
   - **Priority 1:** Temporary allowlist (in-memory expiring exceptions)
   - **Priority 2:** User Whitelist (exact match, then parent domain match)
   - **Priority 3:** User Blacklist (exact match, then parent domain match)
   - **Priority 4:** Enabled Blocklists (exact match, then parent domain match)
   - **Default:** ALLOW
6. If **BLOCKED**: synthesize a valid DNS response (`NOERROR` with `0.0.0.0` for `A`, `::` for `AAAA`, or `NXDOMAIN` per policy) and write back to the TUN descriptor.
7. If **ALLOWED**: check bounded LRU DNS cache (respecting TTL bounds). On miss, forward the raw DNS wire query over **DNS-over-HTTPS (RFC 8484)** via `OkHttpClient` whose `SocketFactory` binds/protects sockets via `VpnService.protect(socket)` to prevent routing loops.
8. **Limitations to disclose transparently:**
   - Android Private DNS (Strict mode / DoT) or browser built-in Secure DNS (Chrome DoH) may bypass the local VPN DNS route.
   - Only one Android `VpnService` app can run at a time.
   - DNS-level blocking cannot block first-party ads served from the same domain as legitimate content (e.g., in-stream video ads).
   - Per-app exclusion uses `VpnService.Builder.addDisallowedApplication(packageName)`. Per-app *query attribution* in DNS-only mode requires `ConnectivityManager.getConnectionOwnerUid` (API 29+) and is only displayed when genuinely resolved by the OS.

## 4. Target & Minimum SDK

- **targetSdk:** `36` (Android 16 — meets Google Play's August 31, 2026 requirement for new apps and updates).
- **compileSdk:** `36`
- **minSdk:** `26` (Android 8.0 Oreo — covers modern `NotificationChannel`, `NetworkCallback`, `DataStore`, and Compose cleanly).
