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

package org.eclipse.tractusx.edc.edr.core.store.defaults;

// Taken from Eclipse EDC 0.18.2 (org.eclipse.edc:edr-store-core), which EDC 1.0 removed
// (eclipse-edc/Connector#5896). Tractus-X keeps the consumer EDR store until EDRs are served
// by the consumer's data plane.

import org.eclipse.edc.controlplane.DataAddress;
import org.eclipse.edc.spi.persistence.EdcPersistenceException;
import org.eclipse.edc.spi.result.StoreResult;
import org.eclipse.edc.spi.security.Vault;
import org.eclipse.tractusx.edc.edr.spi.store.EndpointDataReferenceCache;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

/**
 * Vault implementation of {@link EndpointDataReferenceCache}
 */
public class VaultEndpointDataReferenceCache implements EndpointDataReferenceCache {

    public static final String SEPARATOR = "--";
    public static final String VAULT_PREFIX = "edr" + SEPARATOR;

    private final Vault vault;
    private final String vaultPath;

    private final ObjectMapper objectMapper;

    public VaultEndpointDataReferenceCache(Vault vault, String vaultPath, ObjectMapper objectMapper) {
        this.vault = vault;
        this.vaultPath = vaultPath;
        this.objectMapper = objectMapper;
    }

    @Override
    public StoreResult<DataAddress> get(String transferProcessId) {
        var key = toKey(transferProcessId);
        return Optional.ofNullable(vault.resolveSecret(key))
                .map(this::fromJson)
                .map(StoreResult::success)
                .orElse(StoreResult.notFound("EDR not found in the vault for transfer process: %s".formatted(transferProcessId)));
    }

    @Override
    public StoreResult<Void> put(String transferProcessId, DataAddress edr) {
        var result = vault.storeSecret(toKey(transferProcessId), toJson(edr));
        if (result.failed()) {
            return StoreResult.generalError(result.getFailureDetail());
        }
        return StoreResult.success();
    }

    @Override
    public StoreResult<Void> delete(String transferProcessId) {
        var result = vault.deleteSecret(toKey(transferProcessId));
        if (result.failed()) {
            return StoreResult.generalError(result.getFailureDetail());
        }
        return StoreResult.success();
    }

    private String toJson(DataAddress dataAddress) {
        try {
            return objectMapper.writeValueAsString(dataAddress);
        } catch (JacksonException e) {
            throw new EdcPersistenceException(e);
        }
    }

    private DataAddress fromJson(String dataAddress) {
        try {
            return objectMapper.readValue(dataAddress, DataAddress.class);
        } catch (JacksonException e) {
            throw new RuntimeException(e);
        }
    }

    private String toKey(String transferProcessId) {
        return vaultPath + VAULT_PREFIX + transferProcessId;
    }
}
