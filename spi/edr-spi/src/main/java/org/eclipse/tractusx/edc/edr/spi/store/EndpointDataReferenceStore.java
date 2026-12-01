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

package org.eclipse.tractusx.edc.edr.spi.store;

// Taken from Eclipse EDC 0.18.2 (org.eclipse.edc:edr-store-spi), which EDC 1.0 removed
// (eclipse-edc/Connector#5896). Tractus-X keeps the consumer EDR store until EDRs are served
// by the consumer's data plane.

import org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry;
import org.eclipse.edc.runtime.metamodel.annotation.ExtensionPoint;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.result.StoreResult;
import org.eclipse.edc.controlplane.DataAddress;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Stores and retrieves {@link DataAddress} and {@link EndpointDataReferenceEntry}.
 * in the underlying storage/cache. Implementors of {@link EndpointDataReferenceStore}
 * can decide to split the storage in two parts by using {@link EndpointDataReferenceCache} for caching
 * the actual EDRs in a secured environment and {@link EndpointDataReferenceEntryIndex} for storing the associated metadata.
 *
 * @deprecated since management-api:v3
 */
@Deprecated(since = "management-api:v3")
@ExtensionPoint
public interface EndpointDataReferenceStore {

    /**
     * Return a {@link DataAddress} associated with the transferProcessId in input
     *
     * @param transferProcessId The transferProcessId
     * @return The result containing the {@link DataAddress}
     */
    StoreResult<DataAddress> resolveByTransferProcess(String transferProcessId);

    /**
     * Return a {@link EndpointDataReferenceEntry} associated with the transferProcessId in input
     *
     * @param transferProcessId The transferProcessId
     * @return The result containing the EDR entry {@link EndpointDataReferenceEntry}
     */
    @Nullable
    EndpointDataReferenceEntry findById(String transferProcessId);

    /**
     * Returns all the EDR entries in the store that are covered by a given {@link QuerySpec}.
     *
     * @param querySpec The {@link QuerySpec}
     * @return success with the matched {@link EndpointDataReferenceEntry}s, failure if some error happens
     */
    StoreResult<List<EndpointDataReferenceEntry>> query(QuerySpec querySpec);

    /**
     * Deletes an {@link EndpointDataReferenceEntry} by the transfer process id.
     *
     * @param transferProcessId The id of the transfer process
     * @return success with the deleted {@link EndpointDataReferenceEntry}, failure if some error happens
     */
    StoreResult<EndpointDataReferenceEntry> delete(String transferProcessId);

    /**
     * Saves an {@link EndpointDataReferenceEntry} and the associated {@link DataAddress} .
     *
     * @param entry       The {@link EndpointDataReferenceEntry} to store
     * @param dataAddress The {@link DataAddress} to store
     * @return success if saved correctly, failure otherwise
     */
    StoreResult<Void> save(EndpointDataReferenceEntry entry, DataAddress dataAddress);
}
