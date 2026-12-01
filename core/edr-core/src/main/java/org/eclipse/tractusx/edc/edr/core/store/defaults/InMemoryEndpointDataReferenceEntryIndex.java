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

import org.eclipse.edc.spi.query.CriterionOperatorRegistry;
import org.eclipse.edc.spi.query.QueryResolver;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.result.StoreResult;
import org.eclipse.edc.store.ReflectionBasedQueryResolver;
import org.eclipse.tractusx.edc.edr.spi.store.EndpointDataReferenceEntryIndex;
import org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * In memory implementation of {@link EndpointDataReferenceEntryIndex}
 */
public class InMemoryEndpointDataReferenceEntryIndex implements EndpointDataReferenceEntryIndex {

    private final QueryResolver<EndpointDataReferenceEntry> queryResolver;
    private final Map<String, EndpointDataReferenceEntry> cache = new ConcurrentHashMap<>();

    public InMemoryEndpointDataReferenceEntryIndex(CriterionOperatorRegistry criterionOperatorRegistry) {
        queryResolver = new ReflectionBasedQueryResolver<>(EndpointDataReferenceEntry.class, criterionOperatorRegistry);
    }

    @Override
    public @Nullable EndpointDataReferenceEntry findById(String transferProcessId) {
        return cache.get(transferProcessId);
    }

    @Override
    public StoreResult<List<EndpointDataReferenceEntry>> query(QuerySpec spec) {
        return StoreResult.success(queryResolver.query(cache.values().stream(), spec).collect(Collectors.toList()));
    }

    @Override
    public StoreResult<Void> save(EndpointDataReferenceEntry entry) {
        cache.put(entry.getTransferProcessId(), entry);
        return StoreResult.success();
    }

    @Override
    public StoreResult<EndpointDataReferenceEntry> delete(String transferProcessId) {
        return Optional.ofNullable(cache.remove(transferProcessId))
                .map(StoreResult::success)
                .orElse(StoreResult.notFound("EDR entry not found for transfer process %s".formatted(transferProcessId)));
    }
}
