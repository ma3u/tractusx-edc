--
--  Copyright (c) 2026 Contributors to the Eclipse Foundation
--
--  This program and the accompanying materials are made available under the
--  terms of the Apache License, Version 2.0 which is available at
--  https://www.apache.org/licenses/LICENSE-2.0
--
--  SPDX-License-Identifier: Apache-2.0
--
--  Contributors:
--       Contributors to the Eclipse Foundation - initial API and implementation
--

--
-- Schema changes of upstream EDC 1.0 (compared with EDC 0.18.2) for the SQL stores of the control plane.
-- Upstream EDC 1.0 does not ship column migrations anymore (eclipse-edc/Connector#6186), so they are done here.
-- Columns that EDC 1.0 does not use anymore are kept (they are nullable), so that no data is lost by the update.
--

--
-- participant contexts: the stores key their entities by participant context (eclipse-edc/Connector#6055), the
-- primary keys and the conflict targets of the upserts include the participant context id
--
UPDATE edc_asset SET participant_context_id = '${ParticipantContextId}' WHERE participant_context_id IS NULL;
ALTER TABLE edc_asset ALTER COLUMN participant_context_id SET NOT NULL;
ALTER TABLE edc_asset DROP CONSTRAINT edc_asset_pkey;
ALTER TABLE edc_asset ADD CONSTRAINT edc_asset_pkey PRIMARY KEY (participant_context_id, asset_id);

UPDATE edc_contract_definitions SET participant_context_id = '${ParticipantContextId}' WHERE participant_context_id IS NULL;
ALTER TABLE edc_contract_definitions ALTER COLUMN participant_context_id SET NOT NULL;
ALTER TABLE edc_contract_definitions DROP CONSTRAINT edc_contract_definitions_pkey;
ALTER TABLE edc_contract_definitions ADD CONSTRAINT edc_contract_definitions_pkey PRIMARY KEY (participant_context_id, contract_definition_id);
CREATE INDEX IF NOT EXISTS contract_definitions_access_policy_index
    ON edc_contract_definitions (participant_context_id, access_policy_id);
CREATE INDEX IF NOT EXISTS contract_definitions_contract_policy_index
    ON edc_contract_definitions (participant_context_id, contract_policy_id);

UPDATE edc_policydefinitions SET participant_context_id = '${ParticipantContextId}' WHERE participant_context_id IS NULL;
ALTER TABLE edc_policydefinitions ALTER COLUMN participant_context_id SET NOT NULL;
DROP INDEX IF EXISTS edc_policies_id_uindex;
ALTER TABLE edc_policydefinitions DROP CONSTRAINT edc_policies_pkey;
ALTER TABLE edc_policydefinitions ADD CONSTRAINT edc_policydefinitions_pkey PRIMARY KEY (participant_context_id, policy_id);

UPDATE edc_contract_agreement SET agr_participant_context_id = '${ParticipantContextId}' WHERE agr_participant_context_id IS NULL;
ALTER TABLE edc_contract_agreement ALTER COLUMN agr_participant_context_id SET NOT NULL;
ALTER TABLE edc_contract_agreement
    ADD CONSTRAINT edc_contract_agreement_agr_agreement_id_agr_participant_con_key UNIQUE (agr_agreement_id, agr_participant_context_id);
CREATE INDEX IF NOT EXISTS contract_agreement_participant_context_id_index
    ON edc_contract_agreement (agr_participant_context_id, signing_date);
CREATE INDEX IF NOT EXISTS contract_agreement_asset_id_index
    ON edc_contract_agreement (asset_id);

UPDATE edc_contract_negotiation SET participant_context_id = '${ParticipantContextId}' WHERE participant_context_id IS NULL;
ALTER TABLE edc_contract_negotiation ALTER COLUMN participant_context_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS contract_negotiation_participant_context_id_created_at_index
    ON edc_contract_negotiation (participant_context_id, created_at);

UPDATE edc_transfer_process SET participant_context_id = '${ParticipantContextId}' WHERE participant_context_id IS NULL;
ALTER TABLE edc_transfer_process ALTER COLUMN participant_context_id SET NOT NULL;
CREATE INDEX IF NOT EXISTS transfer_process_participant_context_id_created_at_index
    ON edc_transfer_process (participant_context_id, created_at);
CREATE INDEX IF NOT EXISTS transfer_process_correlation_id_index
    ON edc_transfer_process (correlation_id, participant_context_id);

--
-- leases on the entity (eclipse-edc/Connector#6101) and entity versioning for optimistic locking
-- (eclipse-edc/Connector#6104). The rows of edc_lease are not migrated: a lease only lives for the duration of one
-- state machine iteration. The table is kept for the data plane of EDC 0.x, which shares this schema.
--
ALTER TABLE edc_contract_negotiation
    ADD COLUMN IF NOT EXISTS leased_by      VARCHAR,
    ADD COLUMN IF NOT EXISTS leased_at      BIGINT,
    ADD COLUMN IF NOT EXISTS lease_duration INTEGER,
    ADD COLUMN IF NOT EXISTS version        BIGINT DEFAULT 0 NOT NULL;
COMMENT ON COLUMN edc_contract_negotiation.leased_at IS 'posix timestamp of lease';
COMMENT ON COLUMN edc_contract_negotiation.lease_duration IS 'duration of lease in milliseconds';
COMMENT ON COLUMN edc_contract_negotiation.version IS 'version of the entity, incremented on every save, used for optimistic locking';

ALTER TABLE edc_transfer_process
    ADD COLUMN IF NOT EXISTS leased_by      VARCHAR,
    ADD COLUMN IF NOT EXISTS leased_at      BIGINT,
    ADD COLUMN IF NOT EXISTS lease_duration INTEGER,
    ADD COLUMN IF NOT EXISTS version        BIGINT DEFAULT 0 NOT NULL;
COMMENT ON COLUMN edc_transfer_process.leased_at IS 'posix timestamp of lease';
COMMENT ON COLUMN edc_transfer_process.lease_duration IS 'duration of lease in milliseconds';
COMMENT ON COLUMN edc_transfer_process.version IS 'version of the entity, incremented on every save, used for optimistic locking';

ALTER TABLE edc_policy_monitor
    ADD COLUMN IF NOT EXISTS leased_by      VARCHAR,
    ADD COLUMN IF NOT EXISTS leased_at      BIGINT,
    ADD COLUMN IF NOT EXISTS lease_duration INTEGER;
COMMENT ON COLUMN edc_policy_monitor.leased_at IS 'posix timestamp of lease';
COMMENT ON COLUMN edc_policy_monitor.lease_duration IS 'duration of lease in milliseconds';

--
-- the claims of the counter-party are kept on the negotiation
--
ALTER TABLE edc_contract_negotiation ADD COLUMN IF NOT EXISTS negotiation_claims JSON;
COMMENT ON COLUMN edc_contract_negotiation.negotiation_claims IS 'Claims of the counter-party (Map<String,Object>) serialized as JSON';

--
-- the private properties of a transfer process are JSON, as in the upstream schema
--
ALTER TABLE edc_transfer_process ALTER COLUMN private_properties DROP DEFAULT;
ALTER TABLE edc_transfer_process ALTER COLUMN private_properties TYPE JSON USING private_properties::json;

--
-- native agreement retirement (eclipse-edc/Connector#6068). The agreements retired with the Tractus-X agreement
-- retirement extension are retired upstream as well; edc_agreement_retirement is kept.
--
ALTER TABLE edc_contract_agreement
    ADD COLUMN IF NOT EXISTS retired           BOOLEAN DEFAULT FALSE NOT NULL,
    ADD COLUMN IF NOT EXISTS retirement_reason VARCHAR,
    ADD COLUMN IF NOT EXISTS retirement_date   BIGINT  DEFAULT 0 NOT NULL;

UPDATE edc_contract_agreement agreement
SET retired           = TRUE,
    retirement_reason = retirement.reason,
    retirement_date   = retirement.agreement_retirement_date
FROM edc_agreement_retirement retirement
WHERE retirement.contract_agreement_id = agreement.agr_id;

--
-- data plane instances: the JSON column is flattened (eclipse-edc/Connector#6010) and the data planes register over
-- Data Plane Signaling with an URL and an authorization profile. The instances of EDC 0.x are data planes of the legacy
-- signaling, which EDC 1.0 cannot talk to, so they are not converted: the table is kept as
-- edc_data_plane_instance_legacy and the data planes register again.
--
ALTER TABLE edc_data_plane_instance RENAME CONSTRAINT edc_data_plane_instance_pkey TO edc_data_plane_instance_legacy_pkey;
ALTER TABLE edc_data_plane_instance RENAME TO edc_data_plane_instance_legacy;

CREATE TABLE IF NOT EXISTS edc_data_plane_instance
(
    id                          VARCHAR NOT NULL,
    state                       INTEGER NOT NULL,
    state_time_stamp            BIGINT,
    created_at                  BIGINT  NOT NULL,
    updated_at                  BIGINT  NOT NULL,
    url                         VARCHAR NOT NULL,
    last_active                 BIGINT,
    participant_context_id      VARCHAR NOT NULL,
    allowed_source_types        JSON DEFAULT '[]',
    allowed_transfer_types      JSON DEFAULT '[]',
    destination_provision_types JSON DEFAULT '[]',
    labels                      JSON DEFAULT '[]',
    properties                  JSON DEFAULT '{}',
    authorization_profile       JSON,
    PRIMARY KEY (participant_context_id, id)
);
COMMENT ON COLUMN edc_data_plane_instance.allowed_source_types IS 'Java Set<String> serialized as JSON array';
COMMENT ON COLUMN edc_data_plane_instance.allowed_transfer_types IS 'Java Set<String> serialized as JSON array';
COMMENT ON COLUMN edc_data_plane_instance.destination_provision_types IS 'Java Set<String> serialized as JSON array';
COMMENT ON COLUMN edc_data_plane_instance.labels IS 'Java Set<String> serialized as JSON array';
COMMENT ON COLUMN edc_data_plane_instance.properties IS 'Java Map<String, Object> serialized as JSON';
COMMENT ON COLUMN edc_data_plane_instance.authorization_profile IS 'AuthorizationProfile serialized as JSON';
CREATE INDEX IF NOT EXISTS data_plane_instance_state ON edc_data_plane_instance (state);

--
-- JTI validation
--
CREATE INDEX IF NOT EXISTS jti_validation_expires_at_index
    ON edc_jti_validation (expires_at);
