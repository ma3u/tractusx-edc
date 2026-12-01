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

package org.eclipse.tractusx.edc.discovery.api.v5;

import jakarta.json.JsonObject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.container.AsyncResponse;
import jakarta.ws.rs.container.Suspended;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.SecurityContext;
import org.eclipse.edc.api.auth.spi.AuthorizationService;
import org.eclipse.edc.api.auth.spi.RequiredScope;
import org.eclipse.edc.participantcontext.spi.types.ParticipantContext;
import org.eclipse.tractusx.edc.discovery.api.ConnectorDiscoveryController;

import static jakarta.ws.rs.core.MediaType.APPLICATION_JSON;
import static org.eclipse.edc.web.spi.exception.ServiceResultHandler.exceptionMapper;

/**
 * Connector discovery in the participant context scoped Management API v5. The discovery itself does not depend on
 * the participant context, the caller has to be authorized for it nevertheless.
 */
@Consumes(APPLICATION_JSON)
@Produces(APPLICATION_JSON)
@Path("/v5/participants/{participantContextId}/connectordiscovery")
public class ConnectorDiscoveryV5Controller implements ConnectorDiscoveryV5Api {

    private final ConnectorDiscoveryController delegate;
    private final AuthorizationService authorizationService;

    public ConnectorDiscoveryV5Controller(ConnectorDiscoveryController delegate, AuthorizationService authorizationService) {
        this.delegate = delegate;
        this.authorizationService = authorizationService;
    }

    @Path("/dspversionparams")
    @POST
    @RequiredScope("management-api:discovery:read")
    @Override
    public void discoverDspVersionParamsV5(@PathParam("participantContextId") String participantContextId, JsonObject inputJson,
                                           @Context SecurityContext securityContext, @Suspended AsyncResponse response) {
        authorize(participantContextId, securityContext);
        delegate.discoverDspVersionParams(inputJson, response);
    }

    @Path("/connectors")
    @POST
    @RequiredScope("management-api:discovery:read")
    @Override
    public void discoverConnectorServicesV5(@PathParam("participantContextId") String participantContextId, JsonObject inputJson,
                                            @Context SecurityContext securityContext, @Suspended AsyncResponse response) {
        authorize(participantContextId, securityContext);
        delegate.discoverConnectorServices(inputJson, response);
    }

    private void authorize(String participantContextId, SecurityContext securityContext) {
        authorizationService.authorize(securityContext, participantContextId, participantContextId, ParticipantContext.class)
                .orElseThrow(exceptionMapper(ParticipantContext.class, participantContextId));
    }
}
