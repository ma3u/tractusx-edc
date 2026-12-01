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

package org.eclipse.tractusx.edc.edr.core.store;

// Taken from Eclipse EDC 0.18.2 (org.eclipse.edc:edr-store-core), which EDC 1.0 removed
// (eclipse-edc/Connector#5896). Tractus-X keeps the consumer EDR store until EDRs are served
// by the consumer's data plane.

import org.eclipse.edc.controlplane.DataAddress;
import org.eclipse.edc.json.JacksonTypeManager;
import org.eclipse.edc.junit.extensions.DependencyInjectionExtension;
import org.eclipse.edc.junit.extensions.TestExtensionContext;
import org.eclipse.edc.spi.result.Result;
import org.eclipse.edc.spi.security.Vault;
import org.eclipse.edc.spi.system.configuration.ConfigFactory;
import org.eclipse.edc.spi.types.TypeManager;
import org.eclipse.tractusx.edc.edr.core.store.defaults.InMemoryEndpointDataReferenceEntryIndex;
import org.eclipse.tractusx.edc.edr.core.store.defaults.VaultEndpointDataReferenceCache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(DependencyInjectionExtension.class)
public class EndpointDataReferenceStoreDefaultServicesExtensionTest {

    private final Vault vault = mock();
    private final TypeManager typeManager = mock();

    @BeforeEach
    void setUp(TestExtensionContext context) {
        context.registerService(Vault.class, vault);
        context.registerService(TypeManager.class, typeManager);

        context.setConfig(ConfigFactory.fromMap(Map.of(
                "edc.edr.vault.path", "path/"
        )));
    }

    @Test
    void initializeTheCache(EndpointDataReferenceStoreDefaultServicesExtension extension) {

        var cache = extension.endpointDataReferenceCache();
        assertThat(cache).isInstanceOf(VaultEndpointDataReferenceCache.class);
    }

    @Test
    void createExtension_withPath(EndpointDataReferenceStoreDefaultServicesExtension extension) {

        when(typeManager.getMapper()).thenReturn(new JacksonTypeManager().getMapper());
        when(vault.storeSecret(any(), any())).thenReturn(Result.success());

        var cache = extension.endpointDataReferenceCache();

        cache.put("id", DataAddress.Builder.newInstance().type("type").build());
        verify(vault).storeSecret(startsWith("path/"), any());
    }

    @Test
    void initializeTheStore(EndpointDataReferenceStoreDefaultServicesExtension extension) {
        var store = extension.endpointDataReferenceEntryStore();
        assertThat(store).isInstanceOf(InMemoryEndpointDataReferenceEntryIndex.class);
    }

}
