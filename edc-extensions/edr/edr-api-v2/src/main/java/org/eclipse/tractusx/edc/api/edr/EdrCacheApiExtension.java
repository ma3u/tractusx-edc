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
import org.eclipse.edc.api.auth.spi.AuthorizationService;
import org.eclipse.edc.connector.controlplane.services.spi.contractnegotiation.ContractNegotiationService;
import org.eclipse.edc.jsonld.spi.JsonLd;
import org.eclipse.edc.participantcontext.single.spi.SingleParticipantContextSupplier;
import org.eclipse.edc.participantcontext.spi.service.ParticipantContextService;
import org.eclipse.edc.participantcontext.spi.types.ParticipantResource;
import org.eclipse.edc.protocol.spi.DataspaceProfileContextRegistry;
import org.eclipse.edc.protocol.spi.ParticipantProfileService;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.spi.types.TypeManager;
import org.eclipse.edc.transform.spi.TypeTransformerRegistry;
import org.eclipse.edc.web.jersey.providers.jsonld.JerseyJsonLdInterceptor;
import org.eclipse.edc.web.spi.WebService;
import org.eclipse.edc.web.spi.configuration.ApiContext;
import org.eclipse.tractusx.edc.api.edr.transform.JsonObjectFromEndpointDataReferenceEntryTransformer;
import org.eclipse.tractusx.edc.api.edr.v4.EdrCacheApiV4Controller;
import org.eclipse.tractusx.edc.api.edr.v5.EdrCacheApiV5Controller;
import org.eclipse.tractusx.edc.edr.spi.service.EdrService;
import org.eclipse.tractusx.edc.edr.spi.store.EndpointDataReferenceStore;
import org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry;

import java.util.Map;
import java.util.Objects;

import static org.eclipse.edc.api.management.ManagementApi.MANAGEMENT_SCOPE_V4;
import static org.eclipse.edc.spi.constants.CoreConstants.JSON_LD;

/**
 * Registers the EDR API on the Management API v4 ({@code /v4/edrs}) of single participant runtimes and on the participant
 * context scoped Management API v5 ({@code /v5/participants/{participantContextId}/edrs}) where it is available.
 */
@Extension(EdrCacheApiExtension.NAME)
public class EdrCacheApiExtension implements ServiceExtension {

    public static final String NAME = "Management API: EDR";

    @Inject
    private WebService webService;
    @Inject
    private EdrService edrService;
    @Inject
    private TypeTransformerRegistry transformerRegistry;
    @Inject
    private ContractNegotiationService contractNegotiationService;
    @Inject
    private Monitor monitor;
    @Inject
    private EndpointDataReferenceStore edrStore;
    @Inject
    private ParticipantContextService participantContextService;
    // provided by runtimes with the participant context scoped Management API v5 (management-api-authorization)
    @Inject(required = false)
    private AuthorizationService authorizationService;
    // provided by single participant runtimes (participant-context-connector-classic-core)
    @Inject(required = false)
    private SingleParticipantContextSupplier participantContextSupplier;
    @Inject
    private ParticipantProfileService profileService;
    @Inject
    private DataspaceProfileContextRegistry profileRegistry;
    @Inject
    private JsonLd jsonLd;
    @Inject
    private TypeManager typeManager;

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        var mgmtApiTransformerRegistry = transformerRegistry.forContext("management-api");
        mgmtApiTransformerRegistry.register(new JsonObjectFromEndpointDataReferenceEntryTransformer(Json.createBuilderFactory(Map.of())));

        if (participantContextSupplier != null) {
            webService.registerResource(ApiContext.MANAGEMENT, new EdrCacheApiV4Controller(edrStore, mgmtApiTransformerRegistry, monitor, edrService,
                    contractNegotiationService, participantContextService, profileRegistry, participantContextSupplier));
            webService.registerDynamicResource(ApiContext.MANAGEMENT, EdrCacheApiV4Controller.class, new JerseyJsonLdInterceptor(jsonLd, typeManager, JSON_LD, MANAGEMENT_SCOPE_V4));
        }

        if (authorizationService != null) {
            authorizationService.addLookupFunction(EndpointDataReferenceEntry.class, this::findEdrEntry);
            webService.registerResource(ApiContext.MANAGEMENT, new EdrCacheApiV5Controller(edrStore, mgmtApiTransformerRegistry, monitor, edrService,
                    contractNegotiationService, participantContextService, authorizationService, profileService));
            webService.registerDynamicResource(ApiContext.MANAGEMENT, EdrCacheApiV5Controller.class, new JerseyJsonLdInterceptor(jsonLd, typeManager, JSON_LD, MANAGEMENT_SCOPE_V4));
        }
    }

    private ParticipantResource findEdrEntry(String participantContextId, String transferProcessId) {
        var entry = edrStore.findById(transferProcessId);
        if (entry == null || !Objects.equals(participantContextId, entry.getParticipantContextId())) {
            return null;
        }
        return entry;
    }
}
