--
--  Copyright (c) 2026 Sopra Steria SE - https://www.soprasteria.de/
--  Copyright (c) 2026 Contributors to the Eclipse Foundation
--
--  This program and the accompanying materials are made available under the
--  terms of the Apache License, Version 2.0 which is available at
--  https://www.apache.org/licenses/LICENSE-2.0
--
--  SPDX-License-Identifier: Apache-2.0
--

--
-- Tables of the upstream EDC 1.0.0 control plane stores that the connector schema does not have yet.
--
-- Up to EDC 1.0.0-RC9 the runtime created the tables of these stores itself (schema bootstrapper). EDC 1.0.0 removed
-- the bootstrapper (eclipse-edc/Connector#6339) and creates the schema with one migration script instead
-- (migrations/controlplane/V1.0.0__init.sql of eclipse-edc/Connector). The statements below are the sections of that
-- script for the stores that V1_0_0 to V1_11_0 do not cover, unchanged. With them, the connector schema has every
-- table of the upstream 1.0.0 schema, except:
--   - edc_target_node_directory: the runtime has its own file based target node directory (target-node-directory-sql
--     is excluded)
--   - edc_federated_catalog: the runtime has no federated catalog (V1_7_0 dropped the table)
--
-- Every statement is idempotent (IF NOT EXISTS), so a database that already has these tables is left as it is.
--

-- ---------------------------------------------------------------------------------------------------------------------
-- participantcontext-store-sql
-- ---------------------------------------------------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS participant_context
(
    participant_context_id VARCHAR PRIMARY KEY NOT NULL, -- ID of the ParticipantContext
    identity               VARCHAR UNIQUE NOT NULL,      -- identity of the Participant
    created_date           BIGINT              NOT NULL, -- POSIX timestamp of the creation of the PC
    last_modified_date     BIGINT,                       -- POSIX timestamp of the last modified date
    state                  INTEGER             NOT NULL, -- 0 = CREATED, 1 = ACTIVE, 2 = DEACTIVATED
    properties             JSON DEFAULT '{}'             -- JSON object containing additional information, such as OAuth2 client secret aliases
);


-- ---------------------------------------------------------------------------------------------------------------------
-- participantcontext-config-store-sql
-- ---------------------------------------------------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS edc_participant_context_config
(
    participant_context_id VARCHAR PRIMARY KEY NOT NULL, -- ID of the ParticipantContext
    created_date           BIGINT              NOT NULL, -- POSIX creation timestamp of the PC
    last_modified_date     BIGINT,                       -- POSIX timestamp of the last modified date
    entries                JSON DEFAULT '{}',            -- JSON object containing the configuration data
    private_entries        JSON DEFAULT '{}'             -- JSON object containing sensitive configuration data
);


-- ---------------------------------------------------------------------------------------------------------------------
-- partner-store-sql
-- ---------------------------------------------------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS edc_partner_group
(
    participant_context_id VARCHAR NOT NULL,        -- ID of the owning ParticipantContext
    id                     VARCHAR NOT NULL,        -- ID of the group, unique within the participant context
    name                   VARCHAR NOT NULL,
    description            VARCHAR,
    properties             JSON DEFAULT '{}',       -- Java Map<String,Object> serialized as JSON
    created_at             BIGINT  NOT NULL,        -- POSIX timestamp of the creation
    PRIMARY KEY (participant_context_id, id)
);

CREATE TABLE IF NOT EXISTS edc_partner
(
    participant_context_id VARCHAR NOT NULL,        -- ID of the owning ParticipantContext
    id                     VARCHAR NOT NULL,        -- ID of the partner, unique within the participant context
    identity               VARCHAR NOT NULL,        -- counterparty identity (e.g. DID), unique within the participant context
    name                   VARCHAR,
    properties             JSON DEFAULT '{}',       -- Java Map<String,Object> serialized as JSON
    group_ids              JSON DEFAULT '[]',       -- Java Set<String> of PartnerGroup ids serialized as JSON array
    created_at             BIGINT  NOT NULL,        -- POSIX timestamp of the creation
    PRIMARY KEY (participant_context_id, id),
    CONSTRAINT edc_partner_identity_uq UNIQUE (participant_context_id, identity)
);


-- ---------------------------------------------------------------------------------------------------------------------
-- dataspace-profile-store-sql
-- ---------------------------------------------------------------------------------------------------------------------

-- table: edc_dataspace_profiles
CREATE TABLE IF NOT EXISTS edc_dataspace_profiles
(
    name                VARCHAR NOT NULL,
    protocol_version    VARCHAR,
    path                VARCHAR,
    binding             VARCHAR,
    namespace           VARCHAR,
    jsonld_contexts_url JSON,
    created_at          BIGINT  NOT NULL,
    trusted_issuers     JSON DEFAULT '[]',
    PRIMARY KEY (name)
);

COMMENT ON COLUMN edc_dataspace_profiles.jsonld_contexts_url IS 'Java List<String> serialized as JSON';


-- ---------------------------------------------------------------------------------------------------------------------
-- decentralized-claims-store-sql
-- ---------------------------------------------------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS edc_dcp_scope
(
    id             VARCHAR NOT NULL PRIMARY KEY,
    type           VARCHAR NOT NULL,
    value          VARCHAR NOT NULL,
    profile        VARCHAR NOT NULL,
    prefix_mapping VARCHAR
);

COMMENT ON COLUMN edc_dcp_scope.type IS 'DcpScope type (DEFAULT or POLICY)';
COMMENT ON COLUMN edc_dcp_scope.value IS 'The value identifying the actual scope';
COMMENT ON COLUMN edc_dcp_scope.prefix_mapping IS 'Optional prefix mapping, required for POLICY type';


-- ---------------------------------------------------------------------------------------------------------------------
-- cel-store-sql
-- ---------------------------------------------------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS edc_cel_expression
(
    id VARCHAR PRIMARY KEY NOT NULL, -- ID
    scopes                 JSON DEFAULT '[]',
    left_operand           TEXT NOT NULL,
    expression             TEXT NOT NULL,
    description            TEXT NOT NULL,
    actions                JSON DEFAULT '[]',
    supported_operators    JSON DEFAULT '[]',
    created_date           BIGINT              NOT NULL, -- POSIX timestamp of the creation of the PC
    last_modified_date     BIGINT              NOT NULL       -- POSIX timestamp of the last modified date
);

-- Supports the lookup of expressions by left operand during policy evaluation
CREATE INDEX IF NOT EXISTS cel_expression_left_operand_index
    ON edc_cel_expression (left_operand);


-- ---------------------------------------------------------------------------------------------------------------------
-- document-cache-store-sql
-- ---------------------------------------------------------------------------------------------------------------------

-- table: edc_cached_document
CREATE TABLE IF NOT EXISTS edc_cached_document
(
    id            VARCHAR NOT NULL,
    url           VARCHAR NOT NULL,
    content       JSON,
    document_type VARCHAR NOT NULL,
    pull_strategy VARCHAR NOT NULL,
    created_at    BIGINT  NOT NULL,
    updated_at    BIGINT  NOT NULL,
    PRIMARY KEY (id)
);

COMMENT ON COLUMN edc_cached_document.content IS 'The cached document (a JSON-LD context or a JSON schema), serialized as JSON';

COMMENT ON COLUMN edc_cached_document.document_type IS 'The kind of cached document: JSON_LD or JSON_SCHEMA';

CREATE UNIQUE INDEX IF NOT EXISTS edc_cached_document_url_uindex
    ON edc_cached_document (url);


-- ---------------------------------------------------------------------------------------------------------------------
-- schema-validation-store-sql
-- ---------------------------------------------------------------------------------------------------------------------

-- table: edc_schema_validator_registration
CREATE TABLE IF NOT EXISTS edc_schema_validator_registration
(
    id             VARCHAR NOT NULL,
    version        VARCHAR NOT NULL,
    validated_type VARCHAR NOT NULL,
    schema_id      VARCHAR NOT NULL,
    profiles       JSON,
    created_at     BIGINT  NOT NULL,
    updated_at     BIGINT  NOT NULL,
    PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS edc_schema_validator_registration_version_type_index
    ON edc_schema_validator_registration (version, validated_type);


-- ---------------------------------------------------------------------------------------------------------------------
-- task-store-sql
-- ---------------------------------------------------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS edc_tasks
(
    id                      VARCHAR PRIMARY KEY NOT NULL,
    name                    VARCHAR             NOT NULL,
    task_group              VARCHAR             NOT NULL,
    payload                 JSON DEFAULT '{}',
    retry_count             INT                 NOT NULL,
    timestamp               BIGINT              NOT NULL
);
