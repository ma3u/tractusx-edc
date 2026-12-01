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

package org.eclipse.tractusx.edc.api.edr.v5;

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
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;
import org.eclipse.edc.api.auth.spi.AuthorizationService;
import org.eclipse.edc.api.auth.spi.RequiredScope;
import org.eclipse.edc.connector.controlplane.services.spi.contractnegotiation.ContractNegotiationService;
import org.eclipse.edc.participantcontext.spi.service.ParticipantContextService;
import org.eclipse.edc.protocol.spi.ParticipantProfileService;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.transform.spi.TypeTransformerRegistry;
import org.eclipse.edc.web.spi.validation.SchemaType;
import org.eclipse.tractusx.edc.api.edr.BaseEdrCacheApiController;
import org.eclipse.tractusx.edc.edr.spi.service.EdrService;
import org.eclipse.tractusx.edc.edr.spi.store.EndpointDataReferenceStore;

import static org.eclipse.edc.connector.controlplane.contract.spi.types.negotiation.ContractRequest.CONTRACT_REQUEST_TYPE_TERM;
import static org.eclipse.edc.spi.query.QuerySpec.EDC_QUERY_SPEC_TYPE_TERM;

/**
 * EDR API on the participant context scoped Management API v5. Management API v3 was removed by EDC 1.0
 * (eclipse-edc/Connector#5893), this replaces {@code /v3/edrs}.
 */
@Consumes({ MediaType.APPLICATION_JSON })
@Produces({ MediaType.APPLICATION_JSON })
@Path("/v5/participants/{participantContextId}/edrs")
public class EdrCacheApiV5Controller extends BaseEdrCacheApiController implements EdrCacheApiV5 {

    public static final String EDRS_READ_SCOPE = "management-api:edrs:read";
    public static final String EDRS_WRITE_SCOPE = "management-api:edrs:write";

    public EdrCacheApiV5Controller(EndpointDataReferenceStore edrStore,
                                   TypeTransformerRegistry transformerRegistry,
                                   Monitor monitor,
                                   EdrService edrService,
                                   ContractNegotiationService contractNegotiationService,
                                   ParticipantContextService participantContextService,
                                   AuthorizationService authorizationService,
                                   ParticipantProfileService profileService) {
        super(edrStore, transformerRegistry, monitor, edrService, contractNegotiationService, participantContextService, authorizationService, profileService::resolve);
    }

    @POST
    @RequiredScope(EDRS_WRITE_SCOPE)
    @Override
    public JsonObject initiateEdrNegotiationV5(@PathParam("participantContextId") String participantContextId,
                                               @SchemaType(value = CONTRACT_REQUEST_TYPE_TERM, version = "v4") JsonObject requestObject,
                                               @Context SecurityContext securityContext) {
        return initiateEdrNegotiation(participantContextId, requestObject, securityContext);
    }

    @POST
    @Path("/request")
    @RequiredScope(EDRS_READ_SCOPE)
    @Override
    public JsonArray requestEdrEntriesV5(@PathParam("participantContextId") String participantContextId,
                                         @SchemaType(value = EDC_QUERY_SPEC_TYPE_TERM, version = "v4") JsonObject querySpecJson,
                                         @Context SecurityContext securityContext) {
        return requestEdrEntries(participantContextId, querySpecJson, securityContext);
    }

    @GET
    @Path("{transferProcessId}/dataaddress")
    @RequiredScope(EDRS_READ_SCOPE)
    @Override
    public JsonObject getEdrEntryDataAddressV5(@PathParam("participantContextId") String participantContextId,
                                               @PathParam("transferProcessId") String transferProcessId,
                                               @DefaultValue("true") @QueryParam("auto_refresh") boolean autoRefresh,
                                               @Context SecurityContext securityContext) {
        return getEdrEntryDataAddress(participantContextId, transferProcessId, autoRefresh, securityContext);
    }

    @DELETE
    @Path("{transferProcessId}")
    @RequiredScope(EDRS_WRITE_SCOPE)
    @Override
    public void removeEdrEntryV5(@PathParam("participantContextId") String participantContextId,
                                 @PathParam("transferProcessId") String transferProcessId,
                                 @Context SecurityContext securityContext) {
        removeEdrEntry(participantContextId, transferProcessId, securityContext);
    }

    @POST
    @Path("{transferProcessId}/refresh")
    @RequiredScope(EDRS_WRITE_SCOPE)
    @Override
    public JsonObject refreshEdrV5(@PathParam("participantContextId") String participantContextId,
                                   @PathParam("transferProcessId") String transferProcessId,
                                   @Context SecurityContext securityContext) {
        return refreshEdr(participantContextId, transferProcessId, securityContext);
    }

}
