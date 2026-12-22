# DNS Guard Privacy Policy

**Effective Date:** December 22, 2026

DNS Guard is built as a local, on-device DNS filtering application with no cloud backend, no user accounts, no Firebase, and no hidden analytics.

## 1. What DNS Guard Processes On-Device
- DNS query domain names and query types routed through the local `VpnService` TUN interface strictly to decide whether to block or allow the lookup.
- Local statistics (total allowed/blocked counts, top blocked domains, recent activity timestamps) stored exclusively in an on-device Room database. Users control retention duration and can clear history at any time.

## 2. What Leaves Your Device
- **Allowed DNS queries** are forwarded directly from your device to the encrypted DNS provider you selected (e.g., Cloudflare, Quad9, Google Public DNS, AdGuard DNS, or your custom DoH/DoT endpoint). That provider processes queries under its own privacy policy.
- **Blocklist updates** contact only the HTTPS blocklist URLs you have enabled to download updated domain lists.

## 3. What DNS Guard Never Collects
- DNS Guard operates no developer servers and receives zero DNS queries, browsing histories, IP addresses, device identifiers, or crash telemetry.
- We never sell, rent, or monetize DNS activity.
- DNS Guard never intercepts non-DNS traffic (HTTPS payloads, messages, passwords, or files).

## 4. Security Notice
- Encrypted DNS (DoH/DoT) hides DNS lookups from local network eavesdroppers and ISPs, **not** all internet traffic, and does **not** make your browsing anonymous.
- DNS-based blocking cannot block first-party ads served from the same domain as primary content.
