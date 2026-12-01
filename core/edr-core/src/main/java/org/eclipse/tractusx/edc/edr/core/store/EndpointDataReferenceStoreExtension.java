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
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.transaction.spi.TransactionContext;
import org.eclipse.tractusx.edc.edr.spi.store.EndpointDataReferenceCache;
import org.eclipse.tractusx.edc.edr.spi.store.EndpointDataReferenceEntryIndex;
import org.eclipse.tractusx.edc.edr.spi.store.EndpointDataReferenceStore;

import static org.eclipse.tractusx.edc.edr.core.store.EndpointDataReferenceStoreExtension.NAME;

@Extension(NAME)
public class EndpointDataReferenceStoreExtension implements ServiceExtension {

    protected static final String NAME = "Endpoint Data Reference Core Extension";

    @Inject
    private EndpointDataReferenceEntryIndex edrIndex;

    @Inject
    private EndpointDataReferenceCache edrCache;

    @Inject
    private TransactionContext transactionContext;

    @Provider
    public EndpointDataReferenceStore endpointDataReferenceService() {
        return new EndpointDataReferenceStoreImpl(edrIndex, edrCache, transactionContext);
    }
}
