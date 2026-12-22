package com.dnsguard.core

object DefaultCatalog {
    val defaultProviders: List<DnsProvider> = listOf(
        DnsProvider(
            id = "cloudflare-standard",
            name = "Cloudflare",
            protocol = DnsProtocol.DOH,
            endpoint = "https://cloudflare-dns.com/dns-query",
            supportsFiltering = false,
            description = "Encrypted DNS without provider-side ad filtering. Filtering happens locally via your enabled blocklists."
        ),
        DnsProvider(
            id = "quad9-security",
            name = "Quad9",
            protocol = DnsProtocol.DOH,
            endpoint = "https://dns.quad9.net/dns-query",
            supportsFiltering = true,
            description = "Encrypted DNS with provider-side malware and phishing protection."
        ),
        DnsProvider(
            id = "adguard-default",
            name = "AdGuard DNS",
            protocol = DnsProtocol.DOH,
            endpoint = "https://dns.adguard-dns.com/dns-query",
            supportsFiltering = true,
            description = "Encrypted DNS with built-in ad, tracker, and phishing filtering."
        ),
        DnsProvider(
            id = "google-dns",
            name = "Google Public DNS",
            protocol = DnsProtocol.DOH,
            endpoint = "https://dns.google/dns-query",
            supportsFiltering = false,
            description = "Encrypted public DNS without ad blocking. Relies on your local DNS Guard rules."
        ),
        DnsProvider(
            id = "quad9-dot",
            name = "Quad9 (DoT Reference)",
            protocol = DnsProtocol.DOT,
            endpoint = "dns.quad9.net",
            supportsFiltering = true,
            description = "DNS-over-TLS hostname reference for Android Private DNS or compatible resolvers."
        )
    )

    val defaultBlocklists: List<BlocklistSource> = listOf(
        BlocklistSource(
            id = "stevenblack-base",
            name = "StevenBlack Unified Hosts",
            url = "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts",
            description = "Consolidated adware and malware hosts file combining multiple community lists.",
            license = "MIT License",
            attribution = "github.com/StevenBlack/hosts",
            enabled = true
        ),
        BlocklistSource(
            id = "pgl-yoyo",
            name = "Peter Lowe's Ad & Tracker List",
            url = "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=hosts&showintro=0&mimetype=plaintext",
            description = "Lightweight list of advertising and tracking server hostnames.",
            license = "See pgl.yoyo.org terms",
            attribution = "pgl.yoyo.org/adservers/",
            enabled = true
        ),
        BlocklistSource(
            id = "adaway-default",
            name = "AdAway Default Hosts",
            url = "https://adaway.org/hosts.txt",
            description = "Community-maintained mobile advertising hosts list.",
            license = "GPLv3+ (project) / verify upstream sources",
            attribution = "github.com/AdAway/AdAway",
            enabled = false
        )
    )
}
