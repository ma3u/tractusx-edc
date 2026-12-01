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

package org.eclipse.tractusx.edc.api.edr;

import jakarta.json.Json;
import jakarta.json.JsonObject;
import org.eclipse.edc.connector.controlplane.contract.spi.types.negotiation.ContractNegotiation;

import static org.eclipse.edc.connector.controlplane.contract.spi.types.negotiation.ContractRequest.CONTRACT_REQUEST_TYPE_TERM;
import static org.eclipse.edc.jsonld.spi.JsonLdKeywords.CONTEXT;
import static org.eclipse.edc.jsonld.spi.JsonLdKeywords.ID;
import static org.eclipse.edc.jsonld.spi.JsonLdKeywords.TYPE;
import static org.eclipse.edc.spi.query.QuerySpec.EDC_QUERY_SPEC_TYPE_TERM;

public class TestFunctions {

    public static final String MANAGEMENT_CONTEXT = "https://w3id.org/edc/connector/management/v2";

    /**
     * A contract request as the Management API v5 expects it: compacted JSON-LD with the management context.
     */
    public static JsonObject negotiationRequest() {
        return Json.createObjectBuilder()
                .add(CONTEXT, Json.createArrayBuilder().add(MANAGEMENT_CONTEXT))
                .add(TYPE, CONTRACT_REQUEST_TYPE_TERM)
                .add("counterPartyAddress", "http://provider/api/dsp")
                .add("protocol", "dataspace-protocol-http:2025-1")
                .add("policy", Json.createObjectBuilder()
                        .add(TYPE, "Offer")
                        .add(ID, "offerId")
                        .add("assigner", "provider")
                        .add("target", "assetId"))
                .build();
    }

    public static JsonObject querySpec() {
        return Json.createObjectBuilder()
                .add(CONTEXT, Json.createArrayBuilder().add(MANAGEMENT_CONTEXT))
                .add(TYPE, EDC_QUERY_SPEC_TYPE_TERM)
                .add("offset", 10)
                .build();
    }

    public static ContractNegotiation createContractNegotiation() {
        return ContractNegotiation.Builder.newInstance()
                .id("id")
                .counterPartyAddress("http://test")
                .counterPartyId("provider")
                .protocol("protocol")
                .build();
    }
}
