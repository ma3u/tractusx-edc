/*
 * Copyright (c) 2024 Bayerische Motoren Werke Aktiengesellschaft (BMW AG)
 * Copyright (c) 2026 Contributors to the Eclipse Foundation
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Apache License, Version 2.0 which is available at
 * https://www.apache.org/licenses/LICENSE-2.0.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations
 * under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package org.eclipse.tractusx.edc.edr.index.sql.schema.postgres;

// Taken from Eclipse EDC 0.18.2 (org.eclipse.edc:edr-index-sql), which EDC 1.0 removed
// (eclipse-edc/Connector#5896). Tractus-X keeps the consumer EDR store until EDRs are served
// by the consumer's data plane.

import org.eclipse.edc.sql.translation.TranslationMapping;
import org.eclipse.tractusx.edc.edr.index.sql.schema.EndpointDataReferenceEntryStatements;
import org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry;

/**
 * Maps fields of a {@link EndpointDataReferenceEntry} onto the
 * corresponding SQL schema (= column names)
 */
public class EndpointDataReferenceEntryMapping extends TranslationMapping {
    public EndpointDataReferenceEntryMapping(EndpointDataReferenceEntryStatements statements) {
        add("assetId", statements.getAssetIdColumn());
        add("agreementId", statements.getAgreementIdColumn());
        add("transferProcessId", statements.getTransferProcessIdColumn());
        add("providerId", statements.getProviderIdColumn());
        add("contractNegotiationId", statements.getContractNegotiationIdColumn());
        add("createdAt", statements.getCreatedAtColumn());
        add("participantContextId", statements.getParticipantContextIdColumn());
    }
}
