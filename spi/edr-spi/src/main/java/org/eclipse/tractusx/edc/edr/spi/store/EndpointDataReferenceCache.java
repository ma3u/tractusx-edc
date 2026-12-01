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

import org.eclipse.edc.runtime.metamodel.annotation.ExtensionPoint;
import org.eclipse.edc.spi.result.StoreResult;
import org.eclipse.edc.controlplane.DataAddress;

/**
 * Client side Cache for {@link DataAddress} associated to a transfer process in PULL scenario
 *
 * @deprecated since management-api:v
 */
@Deprecated(since = "management-api:v3")
@ExtensionPoint
public interface EndpointDataReferenceCache {

    /**
     * Resolves an {@link DataAddress} for the transfer process
     *
     * @param transferProcessId The id of the transfer process
     * @return The {@link DataAddress} if found, failure otherwise
     */
    StoreResult<DataAddress> get(String transferProcessId);

    /**
     * Caches a {@link DataAddress} for a transfer process
     *
     * @param transferProcessId The id of the transfer process
     * @param edr               The {@link DataAddress} to cache
     * @return success if cached correctly, failure otherwise
     */
    StoreResult<Void> put(String transferProcessId, DataAddress edr);

    /**
     * Deletes a {@link DataAddress} from the cache
     *
     * @param transferProcessId The id of the transfer process
     * @return success if deleted correctly, failure otherwise
     */
    StoreResult<Void> delete(String transferProcessId);

}
