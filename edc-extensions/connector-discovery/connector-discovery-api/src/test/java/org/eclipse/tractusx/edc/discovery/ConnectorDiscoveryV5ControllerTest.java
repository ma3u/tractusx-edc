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

package org.eclipse.tractusx.edc.discovery;

import jakarta.json.Json;
import jakarta.ws.rs.container.AsyncResponse;
import jakarta.ws.rs.core.SecurityContext;
import org.eclipse.edc.api.auth.spi.AuthorizationService;
import org.eclipse.edc.participantcontext.spi.types.ParticipantContext;
import org.eclipse.edc.spi.result.ServiceResult;
import org.eclipse.edc.web.spi.exception.NotAuthorizedException;
import org.eclipse.tractusx.edc.discovery.api.ConnectorDiscoveryController;
import org.eclipse.tractusx.edc.discovery.api.v5.ConnectorDiscoveryV5Controller;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ConnectorDiscoveryV5ControllerTest {

    private static final String PARTICIPANT_CONTEXT_ID = "participant-context-id";

    private final ConnectorDiscoveryController delegate = mock();
    private final AuthorizationService authorizationService = mock();
    private final SecurityContext securityContext = mock();
    private final AsyncResponse response = mock();

    private final ConnectorDiscoveryV5Controller controller = new ConnectorDiscoveryV5Controller(delegate, authorizationService);

    @Test
    void discoverDspVersionParams_shouldDelegate_whenAuthorized() {
        var input = Json.createObjectBuilder().build();
        when(authorizationService.authorize(securityContext, PARTICIPANT_CONTEXT_ID, PARTICIPANT_CONTEXT_ID, ParticipantContext.class))
                .thenReturn(ServiceResult.success());

        controller.discoverDspVersionParamsV5(PARTICIPANT_CONTEXT_ID, input, securityContext, response);

        verify(delegate).discoverDspVersionParams(input, response);
    }

    @Test
    void discoverDspVersionParams_shouldFail_whenNotAuthorized() {
        var input = Json.createObjectBuilder().build();
        when(authorizationService.authorize(any(), any(), any(), any())).thenReturn(ServiceResult.unauthorized("not authorized"));

        assertThatThrownBy(() -> controller.discoverDspVersionParamsV5(PARTICIPANT_CONTEXT_ID, input, securityContext, response))
                .isInstanceOf(NotAuthorizedException.class);
        verifyNoInteractions(delegate);
    }

    @Test
    void discoverConnectorServices_shouldDelegate_whenAuthorized() {
        var input = Json.createObjectBuilder().build();
        when(authorizationService.authorize(securityContext, PARTICIPANT_CONTEXT_ID, PARTICIPANT_CONTEXT_ID, ParticipantContext.class))
                .thenReturn(ServiceResult.success());

        controller.discoverConnectorServicesV5(PARTICIPANT_CONTEXT_ID, input, securityContext, response);

        verify(delegate).discoverConnectorServices(input, response);
    }

    @Test
    void discoverConnectorServices_shouldFail_whenNotAuthorized() {
        var input = Json.createObjectBuilder().build();
        when(authorizationService.authorize(any(), any(), any(), any())).thenReturn(ServiceResult.unauthorized("not authorized"));

        assertThatThrownBy(() -> controller.discoverConnectorServicesV5(PARTICIPANT_CONTEXT_ID, input, securityContext, response))
                .isInstanceOf(NotAuthorizedException.class);
        verifyNoInteractions(delegate);
    }
}
