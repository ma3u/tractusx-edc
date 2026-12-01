# Vulnerability analysis: Tractus-X umbrella components and newest EDC

Scan date 2026-12-01 · `trivy image --scanners vuln --severity CRITICAL,HIGH` (trivy 0.76.2) · raw JSON kept locally.

## Known EDC security issue (not visible to image scanners)

| Issue | Affected | Fixed | Status on `main` |
|---|---|---|---|
| [CVE-2026-126086](https://nvd.nist.gov/vuln/detail/cve-2026-126086) (presentation validation, [tractusx-edc#3142](https://github.com/eclipse-tractusx/tractusx-edc/pull/3142)) | < 0.12.3, **0.13.0** | **0.12.3** (branch `release/0.12.3`) | ⚠️ **fix not on `main`**, so today's 0.18.2-based build (`sha-0d78879`) is affected. A 1.0 migration must port it. |

The umbrella's developer toolbox and the E2E workshop environment still pin umbrella **26.03.00 = EDC 0.12.0** (affected).

## Image scan (CRITICAL / HIGH)

| Image | Version | CRIT | HIGH | Main drivers |
|---|---|---:|---:|---|
| EDC control plane | 0.12.3 | 0 | 1 | OS package |
| EDC control plane | `sha-0d78879` (main, EDC 0.18.2) | 0 | 6 | jackson-core/databind 2.21.0, jetty-security 12.1.6 (auth bypass, CVE-2026-10050) |
| EDC data plane | 0.12.3 | 0 | 1 | OS package |
| EDC data plane | `sha-0d78879` | **1** | 16 | **netty-handler 4.1.135 (CVE-2026-75595, SNI routing bypass)**, netty codecs, httpcore5, jackson, jetty-security |
| IdentityHub | 0.3.2 | 3 | 55 | OpenSSL 3.3.2 (CVE-2026-31789), jackson 2.x/3.x, jetty |
| IdentityHub | **v0.5.0** | **0** | 15 | |
| IssuerService | 0.3.2 | 3 | 55 | same as IdentityHub |
| IssuerService | **v0.5.0** | **0** | 15 | |
| BDRS | 0.6.0 | 1 | 47 | brotli (CVE-2026-111497), OS packages |
| BDRS | **0.7.0** | **0** | **0** | |
| Digital Twin Registry | 0.12.0 | 3 | 43 | **spring-webmvc 6.2.18 RCE (CVE-2026-47884/-47890)**, brotli, jackson, guava |
| Digital Twin Registry | 0.13.0 | 3 | 23 | spring-webmvc 6.2.19 RCE still present (fix 7.0.9) |
| Vault | 1.18.1 | 4 | 92 | Go stdlib (crypto/tls CVE-2025-68121), Go modules |
| PostgreSQL (bitnamilegacy) | 15.4.0 | 13 | 216 | Debian 11 packages, no longer maintained |
| PostgreSQL | 18.0 | 19 | 260 | Debian 13 packages (many fixable), gobinary |

## Takeaways
1. **Update now:** IdentityHub/IssuerService → v0.5.0, BDRS → 0.7.0 remove all criticals there.
2. **EDC `main` regressed on dependencies** compared to 0.12.3: bump jackson (≥ 2.21.7), jetty (≥ 12.1.10), netty (≥ 4.1.137 / 4.2.17)
   and httpcore5; EDC 1.0 moves to Jackson 3 anyway (#6052).
3. **Port the CVE-2026-126086 fix to `main`** before any release from it, and into the 1.0 branch.
4. **Digital Twin Registry:** the Spring RCE needs spring-webmvc 7.0.9 (Spring Boot 4 line), not just DTR 0.13.0.
5. **Infrastructure images** (Postgres, Vault) dominate the raw counts. Pin patched tags (e.g. a current `postgres:18.x`, Vault ≥ 1.18 latest patch) in the umbrella.
6. Several newest Tractus-X images are **amd64-only** (IdentityHub, IssuerService, BDRS 0.7.0), so they run emulated on arm64 laptops.

## NOTICE

This work is licensed under the [CC-BY-4.0](https://creativecommons.org/licenses/by/4.0/legalcode).

- SPDX-License-Identifier: CC-BY-4.0
- SPDX-FileCopyrightText: 2026 Contributors to the Eclipse Foundation
- Source URL: <https://github.com/eclipse-tractusx/tractusx-edc>
