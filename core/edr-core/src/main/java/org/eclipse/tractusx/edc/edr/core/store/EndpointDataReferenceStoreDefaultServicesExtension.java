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

import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.runtime.metamodel.annotation.Provider;
import org.eclipse.edc.runtime.metamodel.annotation.Setting;
import org.eclipse.edc.spi.query.CriterionOperatorRegistry;
import org.eclipse.edc.spi.security.Vault;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.types.TypeManager;
import org.eclipse.tractusx.edc.edr.core.store.defaults.InMemoryEndpointDataReferenceEntryIndex;
import org.eclipse.tractusx.edc.edr.core.store.defaults.VaultEndpointDataReferenceCache;
import org.eclipse.tractusx.edc.edr.spi.store.EndpointDataReferenceCache;
import org.eclipse.tractusx.edc.edr.spi.store.EndpointDataReferenceEntryIndex;

@Extension(EndpointDataReferenceStoreDefaultServicesExtension.NAME)
public class EndpointDataReferenceStoreDefaultServicesExtension implements ServiceExtension {

    @Setting(description = "Directory/Path where to store EDRs in the vault for vaults that supports hierarchical structuring.", key = "edc.edr.vault.path", required = false)
    private String vaultPath = "";
    protected static final String NAME = "Endpoint Data Reference Core Default Services Extension";

    @Inject
    private CriterionOperatorRegistry criterionOperatorRegistry;

    @Inject
    private Vault vault;

    @Inject
    private TypeManager typeManager;


    @Provider(isDefault = true)
    public EndpointDataReferenceCache endpointDataReferenceCache() {
        return new VaultEndpointDataReferenceCache(vault, vaultPath, typeManager.getMapper());
    }

    @Override
    public String name() {
        return NAME;
    }

    @Provider(isDefault = true)
    public EndpointDataReferenceEntryIndex endpointDataReferenceEntryStore() {
        return new InMemoryEndpointDataReferenceEntryIndex(criterionOperatorRegistry);
    }
}
