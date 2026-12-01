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

import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.edc.connector.controlplane.services.spi.contractnegotiation.ContractNegotiationService;
import org.eclipse.edc.participantcontext.single.spi.SingleParticipantContextSupplier;
import org.eclipse.edc.participantcontext.spi.service.ParticipantContextService;
import org.eclipse.edc.participantcontext.spi.types.ParticipantContext;
import org.eclipse.edc.protocol.spi.DataspaceProfileContextRegistry;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.transform.spi.TypeTransformerRegistry;
import org.eclipse.edc.web.spi.validation.SchemaType;
import org.eclipse.tractusx.edc.api.edr.BaseEdrCacheApiController;
import org.eclipse.tractusx.edc.edr.spi.service.EdrService;
import org.eclipse.tractusx.edc.edr.spi.store.EndpointDataReferenceStore;

import static org.eclipse.edc.connector.controlplane.contract.spi.types.negotiation.ContractRequest.CONTRACT_REQUEST_TYPE_TERM;
import static org.eclipse.edc.spi.query.QuerySpec.EDC_QUERY_SPEC_TYPE_TERM;
import static org.eclipse.edc.web.spi.exception.ServiceResultHandler.exceptionMapper;

/**
 * EDR API on the Management API v4 of a single participant runtime. Management API v3 was removed by EDC 1.0
 * (eclipse-edc/Connector#5893), this replaces {@code /v3/edrs} with the same contract. The participant context is the
 * runtime's own one, access is guarded by the Management API authentication.
 */
@Consumes({ MediaType.APPLICATION_JSON })
@Produces({ MediaType.APPLICATION_JSON })
@Path("/v4/edrs")
public class EdrCacheApiV4Controller extends BaseEdrCacheApiController implements EdrCacheApiV4 {

    private final SingleParticipantContextSupplier participantContextSupplier;

    public EdrCacheApiV4Controller(EndpointDataReferenceStore edrStore,
                                   TypeTransformerRegistry transformerRegistry,
                                   Monitor monitor,
                                   EdrService edrService,
                                   ContractNegotiationService contractNegotiationService,
                                   ParticipantContextService participantContextService,
                                   DataspaceProfileContextRegistry profileRegistry,
                                   SingleParticipantContextSupplier participantContextSupplier) {
        super(edrStore, transformerRegistry, monitor, edrService, contractNegotiationService, participantContextService, null,
                // a single participant runtime offers every profile it has registered
                (participantContextId, profileId) -> profileRegistry.getProfile(profileId));
        this.participantContextSupplier = participantContextSupplier;
    }

    @POST
    @Override
    public JsonObject initiateEdrNegotiationV4(@SchemaType(value = CONTRACT_REQUEST_TYPE_TERM, version = "v4") JsonObject requestObject) {
        return initiateEdrNegotiation(participantContextId(), requestObject, null);
    }

    @POST
    @Path("/request")
    @Override
    public JsonArray requestEdrEntriesV4(@SchemaType(value = EDC_QUERY_SPEC_TYPE_TERM, version = "v4") JsonObject querySpecJson) {
        return requestEdrEntries(participantContextId(), querySpecJson, null);
    }

    @GET
    @Path("{transferProcessId}/dataaddress")
    @Override
    public JsonObject getEdrEntryDataAddressV4(@PathParam("transferProcessId") String transferProcessId,
                                               @DefaultValue("true") @QueryParam("auto_refresh") boolean autoRefresh) {
        return getEdrEntryDataAddress(participantContextId(), transferProcessId, autoRefresh, null);
    }

    @DELETE
    @Path("{transferProcessId}")
    @Override
    public void removeEdrEntryV4(@PathParam("transferProcessId") String transferProcessId) {
        removeEdrEntry(participantContextId(), transferProcessId, null);
    }

    @POST
    @Path("{transferProcessId}/refresh")
    @Override
    public JsonObject refreshEdrV4(@PathParam("transferProcessId") String transferProcessId) {
        return refreshEdr(participantContextId(), transferProcessId, null);
    }

    private String participantContextId() {
        return participantContextSupplier.get()
                .orElseThrow(exceptionMapper(ParticipantContext.class))
                .getParticipantContextId();
    }
}
