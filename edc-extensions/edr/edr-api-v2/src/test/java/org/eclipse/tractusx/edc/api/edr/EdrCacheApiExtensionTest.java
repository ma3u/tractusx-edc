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

import org.eclipse.edc.api.auth.spi.AuthorizationService;
import org.eclipse.edc.junit.extensions.DependencyInjectionExtension;
import org.eclipse.edc.participantcontext.single.spi.SingleParticipantContextSupplier;
import org.eclipse.edc.participantcontext.spi.types.ParticipantResource;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.transform.spi.TypeTransformerRegistry;
import org.eclipse.edc.web.spi.WebService;
import org.eclipse.edc.web.spi.configuration.ApiContext;
import org.eclipse.tractusx.edc.api.edr.transform.JsonObjectFromEndpointDataReferenceEntryTransformer;
import org.eclipse.tractusx.edc.api.edr.v4.EdrCacheApiV4Controller;
import org.eclipse.tractusx.edc.api.edr.v5.EdrCacheApiV5Controller;
import org.eclipse.tractusx.edc.edr.spi.store.EndpointDataReferenceStore;
import org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;

import java.util.function.BiFunction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(DependencyInjectionExtension.class)
class EdrCacheApiExtensionTest {

    private final WebService webService = mock();
    private final TypeTransformerRegistry transformerRegistry = mock();
    private final AuthorizationService authorizationService = mock();
    private final EndpointDataReferenceStore edrStore = mock();

    @BeforeEach
    void setUp(ServiceExtensionContext context) {
        context.registerService(WebService.class, webService);
        context.registerService(TypeTransformerRegistry.class, transformerRegistry);
        context.registerService(AuthorizationService.class, authorizationService);
        context.registerService(EndpointDataReferenceStore.class, edrStore);
        when(transformerRegistry.forContext("management-api")).thenReturn(transformerRegistry);
    }

    @Test
    void initialize_shouldRegisterControllers(EdrCacheApiExtension extension, ServiceExtensionContext context) {
        context.registerService(SingleParticipantContextSupplier.class, mock());

        extension.initialize(context);

        verify(webService).registerResource(eq(ApiContext.MANAGEMENT), isA(EdrCacheApiV4Controller.class));
        verify(webService).registerResource(eq(ApiContext.MANAGEMENT), isA(EdrCacheApiV5Controller.class));
    }

    @Test
    void initialize_shouldRegisterTransformers(EdrCacheApiExtension extension, ServiceExtensionContext context) {
        extension.initialize(context);
        verify(transformerRegistry).register(isA(JsonObjectFromEndpointDataReferenceEntryTransformer.class));
    }

    @SuppressWarnings("unchecked")
    @Test
    void initialize_shouldRegisterLookupFunction_thatOnlyFindsEntriesOfTheParticipantContext(EdrCacheApiExtension extension, ServiceExtensionContext context) {
        extension.initialize(context);

        ArgumentCaptor<BiFunction<String, String, ParticipantResource>> captor = ArgumentCaptor.forClass(BiFunction.class);
        verify(authorizationService).addLookupFunction(eq(EndpointDataReferenceEntry.class), captor.capture());
        var lookup = captor.getValue();

        var entry = EndpointDataReferenceEntry.Builder.newInstance()
                .transferProcessId("tp-id").assetId("asset").agreementId("agreement").providerId("provider")
                .participantContextId("owner")
                .build();
        when(edrStore.findById("tp-id")).thenReturn(entry);

        assertThat(lookup.apply("owner", "tp-id")).isSameAs(entry);
        assertThat(lookup.apply("other", "tp-id")).isNull();
        assertThat(lookup.apply("owner", "unknown")).isNull();
    }
}
