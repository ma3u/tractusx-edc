# Agreements Retirement Extension

This extension allowed a dataspace dataset provider to _prematurely_ retire an active contract agreement.

Since upstream EDC 1.0 contract agreements can be retired natively
([eclipse-edc/Connector#6068](https://github.com/eclipse-edc/Connector/pull/6068),
[#6085](https://github.com/eclipse-edc/Connector/pull/6085)), based on this extension: a retired agreement carries a
`retired` flag, a retirement reason and date, the upstream `AgreementRetirementValidator` rejects it in the `transfer`
and `policy-monitor` scopes (active transfer processes are terminated, new ones fail), and the events
`ContractAgreementRetired` and `ContractAgreementUnretired` are published.

The Tractus-X service, policy validator and the `/v3/contractagreements/retirements` API are therefore removed. Use the
Management API instead:

| Tractus-X (until 0.12)                                   | EDC 1.0                                                                        |
|----------------------------------------------------------|--------------------------------------------------------------------------------|
| `POST /v3/contractagreements/retirements` (agreement id, reason) | `POST /v4/contractagreements/{id}/retire` with a `RetireAgreement` (reason) |
| `DELETE /v3/contractagreements/retirements/{id}`         | `POST /v4/contractagreements/{id}/unretire`                                    |
| `POST /v3/contractagreements/retirements/request`        | `POST /v4/contractagreements/request`, the agreements carry `retired`          |

The same endpoints exist below `/v5/participants/{participantContextId}/contractagreements`.

What is left are the `AgreementsRetirementStore` implementations of the former retirement entries
(`edc_agreement_retirement`). The PostgreSQL migration of the connector copies the existing entries into the upstream
agreement table, so agreements retired before the update stay retired.
