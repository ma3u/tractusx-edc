# Tractus-X EDC → upstream Eclipse EDC 1.0: migration analysis

Branch `edc-1.0` (based on Tractus-X `main` @ `0d788793`, upstream EDC **0.18.2**) · target upstream EDC **1.0.0-RC8** (2026-11-19) ·
analysis date 2026-12-01. `main` and the released 0.12.x line are not touched.

## TL;DR

- **Not a version bump.** EDC 1.0 removed the data-plane framework the Tractus-X data plane is built on
  ([#5852](https://github.com/eclipse-edc/Connector/pull/5852)), the EDR store ([#5896](https://github.com/eclipse-edc/Connector/pull/5896)),
  Management API v3 ([#5893](https://github.com/eclipse-edc/Connector/pull/5893)), and merged ~40 SPI/lib artifacts into a few
  ([#5842](https://github.com/eclipse-edc/Connector/pull/5842), [#5844](https://github.com/eclipse-edc/Connector/pull/5844)).
- **Build result with `edc = "1.0.0-RC8"`:** 40 Gradle tasks fail at **dependency resolution**, before any compile. 30 upstream artifacts that
  Tractus-X uses are not published for 1.0.0-RC8 (latest 0.18.2), including `transfer-spi`, `policy-spi`, `web-spi`, `json-ld-spi`,
  `transform-lib`, `validator-lib`, `http-spi`, `data-plane-spi`, all `dsp-*-lib`, `verifiable-credentials-*`.
- **Impact report** (`bump-impact.sh 0.18.2 1.0.0-RC8`): 363 upstream types used. **153 removed, 10 moved, 75 changed**, plus SQL schema
  changes (asset key now `(participant_context_id, asset_id)`, lease table, entity versioning). 61 RC8 artifacts publish no sources, so
  some "removed" entries may be relocations.
- **No Tractus-X work on 1.0 has started yet** (no issue, branch or PR). Today's merge of upstream 0.18.2 ([tractusx-edc#3186](https://github.com/eclipse-tractusx/tractusx-edc/pull/3186)) is the newest base.
- **Recommendation:** Option A as a scoped proof of concept: control plane on 1.0.0-RC8 + a minimal **Data Plane Signaling** data plane
  (HttpData-PULL only) on `dataplane-sdk-java` 1.2.1, enough to run the E2E TCK in `tck/e2e`.

## 1. What changed upstream (EDC 1.0.0-RC1…RC8)

| Area | Change | Tractus-X impact |
|---|---|---|
| Data plane | framework removed ([#5852](https://github.com/eclipse-edc/Connector/pull/5852)), `data-plane-spi` removed (#5865), Kafka DP removed (#5841), control API + selector client removed (#5860), selector inlined into control-plane-core (#5906) | `edc-dataplane/*` runtimes, proxy, public API v2, token refresh, non-finite push, Kafka, legacy signaling backport: **no base left** |
| Signaling | **Data Plane Signaling (DPS) 1.0-RC4** only (#5970). Plain-JSON `/dataflows/prepare|start|…`, callbacks `/api/signaling/transfers/{id}/dataflow/*`, registration `PUT /v4/dataplanes` / `/v5/participants/{pc}/dataplanes` with `profiles` + `authorizationProfile` (oauth2 / token-exchange) | the 0.18.2 legacy JSON-LD signaling is **not wire-compatible**, and neither is 0.18.2's own DPS (≈RC2; RC2→RC3 breaking, #5878) |
| DPS start message | no longer carries the asset's **source DataAddress** (only datasetId, agreementId, claims, `dataplaneMetadata`) | data plane must resolve the backend itself (asset `dataplaneMetadata` or config) |
| EDR | EDR store/cache removed (#5896, DR `2026-04-09-edr-cache-deprecation`): EDR handling moves to the data plane | `edr-api-v2`, `edr-core`, `edr-index-lock-sql`, `tokenrefresh-handler`, `/v3/edrs` used by the tests and Bruno |
| Management API | v3 removed (#5893, #5914); v4 4.4.0 and **v5** 5.4.0 stable (#5980) | Tractus-X v3 endpoints (`/v3/edrs`, `/v3/business-partner-groups`, `/v3/contractagreements/retirements`, `/v3/connectordiscovery`) and all `/v3` clients/tests |
| Modules | SPI consolidation (#5842) into `core-spi`, `control-plane-spi`, `dcp-spi`…; lib consolidation (#5844) into `core-lib`, `control-plane-lib`, `dsp-lib` | rewire ~40 Gradle modules; `DataAddress` moved to `org.eclipse.edc.controlplane` (42 files) |
| JSON | Jackson **3** (#6052), object mappers merged (#6063) | 46 files import `com.fasterxml.jackson.databind` |
| Policy | `extensibleProperties` removed (#5976), `@id` rejected in rightOperands (#6164), `Operator.IN` → `IS_PART_OF` (#6008), rule binding in PolicyEngine (#6033) | `cx-policy` functions and validators |
| Participant context | hierarchy simplified (#5964); state enforced on DSP (#6142); asset ids per participant context (#6055) | DCP, BPN/DID resolution, SQL keys |
| DSP | only `dsp-2025` upstream; dsp libs merged into `dsp-lib`; error codes realigned (#6222) | the `dsp-*-08` backports (DSP 0.8 compatibility) |
| SQL | schema optimised (#6037), column migrations removed (#6186), leases on entity (#6101), versioning (#6104), DP instance columns flattened (#6010) | new Flyway migrations in `connector-migration` |
| SQL (1.0.0) | schema bootstrapper removed ([#6339](https://github.com/eclipse-edc/Connector/pull/6339)): the runtime no longer creates the tables of the newer stores (participant contexts, partners, dataspace profiles, DCP scopes, CEL expressions, document cache, schema validation, tasks); one migration script `V1.0.0__init.sql` instead | `V1_12_0` in `connector-migration` adds them, copied from that script: the connector schema has every upstream 1.0.0 table except the target node directory and the federated catalog, which this runtime does not use |
| Features (1.0.0) | SQL stores and HashiCorp Vault are only loaded when selected: `edc.feature.persistence=postgres`, `edc.feature.vault=hashicorp` (decision record 2026-11-24) | without them `edc-controlplane-postgresql-hashicorp-vault` fails at start (the Tractus-X SQL stores find no `QueryExecutor`): the launcher selects both by default (`PostgresqlHashicorpVaultFeatures`, overridable by environment and system properties); the Helm chart sets them as well. The launcher also excludes the federated catalog again, which the 1.0 `controlplane-feature-sql` BOM brought back |
| Security | default OAuth STS for validation removed (#6152); LDP VCs opt-in (#6242); stricter VC/VP validation (#6136, #6156, #6214) | `tx-dcp-sts-div`, DCP config |
| Agreements | native agreement retirement upstream (#6068, #6085) | overlaps the Tractus-X `agreements` extension |

## 2. Tractus-X modules affected by the data-plane removal

| Module | Files importing `org.eclipse.edc.connector.dataplane.*` |
|---|---|
| `edc-extensions/dataplane/kafka/kafka-broker-extension` | 9 |
| `dataplane-proxy/dataplane-proxy-http` | 6 |
| `non-finite-provider-push-core` | 6 |
| `dataplane-token-refresh/token-refresh-core` | 6 |
| `dataplane-proxy/dataplane-public-api-v2` | 5 |
| `dataplane-util` | 4 |
| `legacy-data-plane-signaling`, `edc-dataplane-proxy-consumer-api`, `dataflow-service` | 3 each |

EDR / removed signaling types: `edr-api-v2` (8), `edr-core` (6), `edr-index-lock-sql` (4), `non-finite-provider-push-core` (4),
`legacy-data-plane-signaling` (4), `edr-spi` (3), `tokenrefresh-handler` (3) … 23 `build.gradle.kts` reference removed artifacts.
Note: Tractus-X already **excludes upstream DPS** on the control plane and runs a backport of the 0.18.2 legacy controller
(`edc-extensions/legacy-data-plane-signaling`). That backport depends on types that no longer exist in 1.0.

## 3. Options

| | Approach | Effort (estimate) | Risk |
|---|---|---|---|
| **A** | Control plane 1.0 + **new data plane on `dataplane-sdk-java` 1.2.1** (DPS 1.0-RC4), HttpData-PULL first; proxy/token validation/token refresh ported from the existing Tractus-X modules | control-plane port 2–4 weeks; DP proof of concept 1–2 weeks | low architectural risk: upstream direction. SDK README: "not production-ready" |
| B | Control plane 1.0 + keep the 0.18.2 data plane through a **ported legacy signaling stack** (controller, client, JSON-LD, control API, registration, EDR store) | ~3–5k LOC carried from 0.18.2 plus a two-version build | high: maintains code upstream deleted; DP frozen on 0.18.2 |
| C | Wait for upstream GA | – | GA won't bring the data plane back |

**Proof-of-concept scope for A** (to run the existing `tck/e2e` journey: catalog → negotiate → EDR → HTTP pull with token):
1. Control plane on 1.0.0-RC8 with upstream `data-plane-signaling` (+ an auth profile; MVD has a `signaling-auth-none` example).
2. Minimal Java data plane on `dataplane-sdk-java`: `OnStart` for HttpData-PULL issues a JWT and returns endpoint + `authorization`.
   Public proxy validates the token and forwards to the backend taken from the asset's `dataplaneMetadata`. Register via `PUT /v4/dataplanes`.
3. Consumer EDR: small Tractus-X-owned EDR store fed by `TransferProcessStarted` (still carries the `dataAddress` in RC8), exposing the
   EDR to the tests. End state: move to the consumer data plane.
4. Port Management API usage `/v3` → `/v5` (or `/v4`), in the tests and the Bruno collection too.
5. Deferred: token refresh, Kafka, non-finite push, cloud transfers, DSP 0.8 backports.

## 4. Component updates for the test environment (umbrella 26.06.01)

| Component | In umbrella | Newest | Note |
|---|---|---|---|
| Tractus-X EDC | 0.12.3 | `main` @ upstream 0.18.2 (image `sha-0d78879`, 2026-12-01) | 1.0 needs the migration above |
| IdentityHub / IssuerService | 0.3.2 | **v0.5.0** (2026-11-25); upstream IdentityHub 1.0.0-RC8 | amd64-only images |
| BDRS | 0.6.0 | **0.7.0** (2026-11-27) | amd64-only images |
| Digital Twin Registry | 0.12.0 | **0.13.0** | |

See [VULNERABILITIES.md](VULNERABILITIES.md) for the scan.

## 5. Sources and how to reproduce
- the repository's `bump-impact.sh` script (upstream-edc-bump skill): `bump-impact.sh 0.18.2 1.0.0-RC8 --main-only`
- set `edc = "1.0.0-RC8"` in `gradle/libs.versions.toml`, run `./gradlew compileJava --continue`
- Release notes: https://github.com/eclipse-edc/Connector/releases/tag/v1.0.0-RC8 ·
  DPS spec: https://github.com/eclipse-dataplane-signaling/dataplane-signaling (v1.0-RC4) ·
  SDK: https://github.com/eclipse-dataplane-core/dataplane-sdk-java (v1.2.1)

## NOTICE

This work is licensed under the [CC-BY-4.0](https://creativecommons.org/licenses/by/4.0/legalcode).

- SPDX-License-Identifier: CC-BY-4.0
- SPDX-FileCopyrightText: 2026 Contributors to the Eclipse Foundation
- Source URL: <https://github.com/eclipse-tractusx/tractusx-edc>
