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
import org.eclipse.edc.jsonld.CachedDocumentRegistry;
import org.eclipse.edc.jsonld.TitaniumJsonLd;
import org.eclipse.edc.jsonld.spi.JsonLd;
import org.eclipse.edc.jsonld.util.JacksonJsonLd;
import org.eclipse.tractusx.edc.api.edr.transform.JsonObjectFromEndpointDataReferenceEntryTransformer;
import org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.edc.api.management.ManagementApi.MANAGEMENT_SCOPE_V4;
import static org.eclipse.edc.jsonld.spi.JsonLdKeywords.CONTEXT;
import static org.eclipse.edc.jsonld.spi.JsonLdKeywords.ID;
import static org.eclipse.edc.jsonld.spi.JsonLdKeywords.TYPE;
import static org.eclipse.edc.jsonld.spi.JsonLdKeywords.VALUE;
import static org.eclipse.edc.junit.assertions.AbstractResultAssert.assertThat;
import static org.eclipse.edc.spi.constants.CoreConstants.EDC_CONNECTOR_MANAGEMENT_CONTEXT_V2;
import static org.eclipse.tractusx.edc.api.edr.v5.EdrCacheApiV5.EndpointDataReferenceEntrySchema.EDR_ENTRY_OUTPUT_EXAMPLE;
import static org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry.EDR_ENTRY_AGREEMENT_ID;
import static org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry.EDR_ENTRY_ASSET_ID;
import static org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry.EDR_ENTRY_CONTRACT_NEGOTIATION_ID;
import static org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry.EDR_ENTRY_CREATED_AT;
import static org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry.EDR_ENTRY_PROVIDER_ID;
import static org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry.EDR_ENTRY_TYPE;
import static org.mockito.Mockito.mock;

public class EdrCacheApiTest {

    private final ObjectMapper objectMapper = JacksonJsonLd.createObjectMapper();
    private final JsonLd jsonLd = new TitaniumJsonLd(mock());

    @BeforeEach
    void setUp() {
        // the Management API v5 uses the management context v2, which defines the EDR entry terms
        CachedDocumentRegistry.getDocuments().forEach(result -> result
                .onSuccess(document -> jsonLd.registerCachedDocument(document.url(), document.resource())));
        jsonLd.registerContext(EDC_CONNECTOR_MANAGEMENT_CONTEXT_V2, MANAGEMENT_SCOPE_V4);
    }

    @Test
    void edrEntryOutputExample() {
        var jsonObject = objectMapper.readValue(EDR_ENTRY_OUTPUT_EXAMPLE, JsonObject.class);
        var expanded = jsonLd.expand(jsonObject);

        assertThat(expanded).isSucceeded().satisfies(content -> {
            assertThat(content.getString(ID)).isNotBlank();
            assertThat(content.getJsonArray(TYPE).getString(0)).isEqualTo(EDR_ENTRY_TYPE);
            assertThat(content.getJsonArray(EDR_ENTRY_AGREEMENT_ID).getJsonObject(0).getString(VALUE)).isNotBlank();
            assertThat(content.getJsonArray(EDR_ENTRY_CONTRACT_NEGOTIATION_ID).getJsonObject(0).getString(VALUE)).isNotBlank();
            assertThat(content.getJsonArray(EDR_ENTRY_PROVIDER_ID).getJsonObject(0).getString(VALUE)).isNotBlank();
            assertThat(content.getJsonArray(EDR_ENTRY_ASSET_ID).getJsonObject(0).getString(VALUE)).isNotBlank();
            assertThat(content.getJsonArray(EDR_ENTRY_CREATED_AT).getJsonObject(0).getJsonNumber(VALUE)).isNotNull();
        });
    }

    @Test
    void edrEntryOutput_isCompactedWithTheManagementContext() {
        var entry = EndpointDataReferenceEntry.Builder.newInstance()
                .transferProcessId("transfer-process-id")
                .assetId("asset-id")
                .agreementId("agreement-id")
                .providerId("provider-id")
                .contractNegotiationId("contract-negotiation-id")
                .participantContextId("participant-context-id")
                .build();
        var json = new JsonObjectFromEndpointDataReferenceEntryTransformer(Json.createBuilderFactory(Map.of())).transform(entry, mock());

        var compacted = jsonLd.expand(json).compose(expanded -> jsonLd.compact(expanded, MANAGEMENT_SCOPE_V4));

        assertThat(compacted).isSucceeded().satisfies(content -> {
            assertThat(content.getJsonArray(CONTEXT).getString(0)).isEqualTo(EDC_CONNECTOR_MANAGEMENT_CONTEXT_V2);
            assertThat(content.getString(TYPE)).isEqualTo("EndpointDataReferenceEntry");
            assertThat(content.getString(ID)).isEqualTo("transfer-process-id");
            assertThat(content.getString("transferProcessId")).isEqualTo("transfer-process-id");
            assertThat(content.getString("assetId")).isEqualTo("asset-id");
            assertThat(content.getString("agreementId")).isEqualTo("agreement-id");
            assertThat(content.getString("providerId")).isEqualTo("provider-id");
            assertThat(content.getString("contractNegotiationId")).isEqualTo("contract-negotiation-id");
            assertThat(content.getJsonNumber("createdAt")).isNotNull();
        });
    }
}
