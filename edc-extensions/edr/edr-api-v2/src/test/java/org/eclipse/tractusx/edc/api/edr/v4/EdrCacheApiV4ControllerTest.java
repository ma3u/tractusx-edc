/*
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

package org.eclipse.tractusx.edc.api.edr.v4;

import io.restassured.specification.RequestSpecification;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import org.eclipse.edc.api.model.IdResponse;
import org.eclipse.edc.connector.controlplane.contract.spi.types.negotiation.ContractRequest;
import org.eclipse.edc.connector.controlplane.contract.spi.types.offer.ContractOffer;
import org.eclipse.edc.connector.controlplane.services.spi.contractnegotiation.ContractNegotiationService;
import org.eclipse.edc.controlplane.DataAddress;
import org.eclipse.edc.junit.annotations.ApiTest;
import org.eclipse.edc.participantcontext.single.spi.SingleParticipantContextSupplier;
import org.eclipse.edc.participantcontext.spi.service.ParticipantContextService;
import org.eclipse.edc.participantcontext.spi.types.ParticipantContext;
import org.eclipse.edc.policy.model.Policy;
import org.eclipse.edc.protocol.spi.DataspaceProfileContext;
import org.eclipse.edc.protocol.spi.DataspaceProfileContextRegistry;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.result.Result;
import org.eclipse.edc.spi.result.ServiceResult;
import org.eclipse.edc.spi.result.StoreResult;
import org.eclipse.edc.transform.spi.TypeTransformerRegistry;
import org.eclipse.edc.web.jersey.testfixtures.RestControllerTestBase;
import org.eclipse.tractusx.edc.edr.spi.service.EdrService;
import org.eclipse.tractusx.edc.edr.spi.store.EndpointDataReferenceStore;
import org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.edc.api.model.IdResponse.ID_RESPONSE_TYPE;
import static org.eclipse.edc.jsonld.spi.JsonLdKeywords.ID;
import static org.eclipse.edc.jsonld.spi.JsonLdKeywords.TYPE;
import static org.eclipse.edc.participantcontext.spi.types.ParticipantResource.filterByParticipantContextId;
import static org.eclipse.tractusx.edc.api.edr.TestFunctions.createContractNegotiation;
import static org.eclipse.tractusx.edc.api.edr.TestFunctions.negotiationRequest;
import static org.eclipse.tractusx.edc.edr.spi.types.RefreshMode.AUTO_REFRESH;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ApiTest
class EdrCacheApiV4ControllerTest extends RestControllerTestBase {

    private static final String PARTICIPANT_CONTEXT_ID = "runtime-participant-context";

    private final TypeTransformerRegistry transformerRegistry = mock();
    private final EndpointDataReferenceStore edrStore = mock();
    private final EdrService edrService = mock();
    private final ContractNegotiationService contractNegotiationService = mock();
    private final ParticipantContextService participantContextService = mock();
    private final DataspaceProfileContextRegistry profileRegistry = mock();
    private final SingleParticipantContextSupplier participantContextSupplier = mock();
    private final ParticipantContext participantContext = ParticipantContext.Builder.newInstance()
            .participantContextId(PARTICIPANT_CONTEXT_ID).identity("identity").build();

    @BeforeEach
    void setUp() {
        when(participantContextSupplier.get()).thenReturn(ServiceResult.success(participantContext));
        when(participantContextService.getParticipantContext(PARTICIPANT_CONTEXT_ID)).thenReturn(ServiceResult.success(participantContext));
        when(profileRegistry.getProfile(any())).thenReturn(mock(DataspaceProfileContext.class));
    }

    @Test
    void initEdrNegotiation_shouldUseTheParticipantContextOfTheRuntime() {
        var contractNegotiation = createContractNegotiation();
        when(transformerRegistry.transform(any(JsonObject.class), eq(ContractRequest.class))).thenReturn(Result.success(contractRequest()));
        when(contractNegotiationService.initiateNegotiation(any(), any())).thenReturn(ServiceResult.success(contractNegotiation));
        when(transformerRegistry.transform(any(IdResponse.class), eq(JsonObject.class)))
                .thenReturn(Result.success(Json.createObjectBuilder().add(TYPE, ID_RESPONSE_TYPE).add(ID, contractNegotiation.getId()).build()));

        baseRequest()
                .contentType(JSON)
                .body(negotiationRequest())
                .post("/edrs")
                .then()
                .statusCode(200)
                .body(ID, is(contractNegotiation.getId()));

        verify(contractNegotiationService).initiateNegotiation(eq(participantContext), any());
    }

    @Test
    void initEdrNegotiation_shouldUseTheProfilesOfTheRuntime() {
        when(transformerRegistry.transform(any(JsonObject.class), eq(ContractRequest.class))).thenReturn(Result.success(contractRequest()));
        when(contractNegotiationService.initiateNegotiation(any(), any())).thenReturn(ServiceResult.success(createContractNegotiation()));
        when(transformerRegistry.transform(any(IdResponse.class), eq(JsonObject.class)))
                .thenReturn(Result.success(Json.createObjectBuilder().add(TYPE, ID_RESPONSE_TYPE).build()));

        baseRequest()
                .contentType(JSON)
                .body(negotiationRequest())
                .post("/edrs")
                .then()
                .statusCode(200);

        verify(profileRegistry).getProfile("test-protocol");
    }

    @Test
    void initEdrNegotiation_shouldReturnBadRequest_whenProfileUnknownToTheRuntime() {
        when(transformerRegistry.transform(any(JsonObject.class), eq(ContractRequest.class))).thenReturn(Result.success(contractRequest()));
        when(profileRegistry.getProfile(any())).thenReturn(null);

        baseRequest()
                .contentType(JSON)
                .body(negotiationRequest())
                .post("/edrs")
                .then()
                .statusCode(400);

        verifyNoInteractions(contractNegotiationService);
    }

    @Test
    void requestEdrEntries_shouldBeScopedToTheParticipantContextOfTheRuntime() {
        when(edrStore.query(any())).thenReturn(StoreResult.success(List.of()));

        baseRequest()
                .contentType(JSON)
                .post("/edrs/request")
                .then()
                .statusCode(200)
                .body("size()", is(0));

        var queryCaptor = ArgumentCaptor.forClass(QuerySpec.class);
        verify(edrStore).query(queryCaptor.capture());
        assertThat(queryCaptor.getValue().getFilterExpression())
                .usingRecursiveFieldByFieldElementComparator()
                .contains(filterByParticipantContextId(PARTICIPANT_CONTEXT_ID));
    }

    @Test
    void getEdrEntryDataAddress_shouldReturnDataAddress_whenEntryOfTheRuntime() {
        when(edrStore.findById("tp-id")).thenReturn(edrEntry(PARTICIPANT_CONTEXT_ID));
        var dataAddress = DataAddress.Builder.newInstance().type("type").build();
        when(edrService.resolveByTransferProcess("tp-id", AUTO_REFRESH)).thenReturn(ServiceResult.success(dataAddress));
        when(transformerRegistry.transform(isA(DataAddress.class), eq(JsonObject.class)))
                .thenReturn(Result.success(Json.createObjectBuilder().add(TYPE, "DataAddress").build()));

        baseRequest()
                .get("/edrs/tp-id/dataaddress")
                .then()
                .statusCode(200);

        verify(edrService).resolveByTransferProcess("tp-id", AUTO_REFRESH);
    }

    @Test
    void getEdrEntryDataAddress_shouldReturnNotFound_whenEntryOfOtherParticipantContext() {
        when(edrStore.findById("tp-id")).thenReturn(edrEntry("other-participant-context"));

        baseRequest()
                .get("/edrs/tp-id/dataaddress")
                .then()
                .statusCode(404);

        verifyNoInteractions(edrService);
    }

    @Test
    void refreshEdr_shouldReturnNotFound_whenEntryDoesNotExist() {
        baseRequest()
                .contentType(JSON)
                .post("/edrs/tp-id/refresh")
                .then()
                .statusCode(404);

        verifyNoInteractions(edrService);
    }

    @Test
    void removeEdrEntry_shouldDelete_whenEntryOfTheRuntime() {
        when(edrStore.findById("tp-id")).thenReturn(edrEntry(PARTICIPANT_CONTEXT_ID));
        when(edrStore.delete("tp-id")).thenReturn(StoreResult.success(edrEntry(PARTICIPANT_CONTEXT_ID)));

        baseRequest()
                .delete("/edrs/tp-id")
                .then()
                .statusCode(204);

        verify(edrStore).delete("tp-id");
    }

    @Test
    void removeEdrEntry_shouldReturnNotFound_whenEntryOfOtherParticipantContext() {
        when(edrStore.findById("tp-id")).thenReturn(edrEntry("other-participant-context"));

        baseRequest()
                .delete("/edrs/tp-id")
                .then()
                .statusCode(404);

        verify(edrStore, never()).delete(anyString());
    }

    @Override
    protected Object controller() {
        var monitor = mock(Monitor.class);
        when(monitor.withPrefix(anyString())).thenReturn(monitor);
        return new EdrCacheApiV4Controller(edrStore, transformerRegistry, monitor, edrService, contractNegotiationService,
                participantContextService, profileRegistry, participantContextSupplier);
    }

    private RequestSpecification baseRequest() {
        return given()
                .baseUri("http://localhost:" + port + "/v4")
                .when();
    }

    private EndpointDataReferenceEntry edrEntry(String participantContextId) {
        return EndpointDataReferenceEntry.Builder.newInstance()
                .transferProcessId("tp-id").assetId("asset").agreementId("agreement").providerId("provider")
                .participantContextId(participantContextId)
                .build();
    }

    private ContractRequest contractRequest() {
        return ContractRequest.Builder.newInstance()
                .protocol("test-protocol")
                .counterPartyAddress("test-cb")
                .contractOffer(ContractOffer.Builder.newInstance()
                        .id("test-offer-id")
                        .assetId("asset")
                        .policy(Policy.Builder.newInstance().build())
                        .build())
                .build();
    }
}
