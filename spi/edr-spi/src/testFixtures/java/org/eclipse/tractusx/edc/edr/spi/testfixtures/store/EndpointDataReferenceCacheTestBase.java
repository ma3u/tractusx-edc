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

package org.eclipse.tractusx.edc.edr.spi.testfixtures.store;

// Taken from Eclipse EDC 0.18.2 (org.eclipse.edc:edr-store-spi), which EDC 1.0 removed
// (eclipse-edc/Connector#5896). Tractus-X keeps the consumer EDR store until EDRs are served
// by the consumer's data plane.

import org.eclipse.edc.controlplane.DataAddress;
import org.eclipse.edc.junit.assertions.AbstractResultAssert;
import org.eclipse.edc.spi.result.StoreFailure;
import org.eclipse.edc.spi.result.StoreResult;
import org.eclipse.tractusx.edc.edr.spi.store.EndpointDataReferenceCache;
import org.eclipse.tractusx.edc.edr.spi.testfixtures.TestFunctions;
import org.junit.jupiter.api.Test;

import static java.util.UUID.randomUUID;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Default test suite for {@link EndpointDataReferenceCache} implementors
 */
public abstract class EndpointDataReferenceCacheTestBase {

    @Test
    void put() {
        var tpId = "tp1";
        var assetId = "asset1";
        var dataAddress = dataAddress();
        var entry = TestFunctions.edrEntry(assetId, randomUUID().toString(), tpId, randomUUID().toString());

        getCache().put(entry.getTransferProcessId(), dataAddress);

        AbstractResultAssert.assertThat(getCache().get(tpId))
                .isSucceeded()
                .usingRecursiveComparison()
                .isEqualTo(dataAddress);

    }

    @Test
    void delete_shouldDelete_WhenFound() {

        var entry = TestFunctions.edrEntry("assetId", "agreementId", "tpId", "cnId");
        getCache().put(entry.getTransferProcessId(), DataAddress.Builder.newInstance().type("test").build());

        AbstractResultAssert.assertThat(getCache().delete(entry.getTransferProcessId())).isSucceeded();

        AbstractResultAssert.assertThat(getCache().get("tpId")).isFailed();

    }

    @Test
    void delete_shouldReturnError_whenNotFound() {
        assertThat(getCache().delete("notFound"))
                .extracting(StoreResult::reason)
                .isEqualTo(StoreFailure.Reason.GENERAL_ERROR);
    }

    protected abstract EndpointDataReferenceCache getCache();

    private DataAddress dataAddress() {
        return DataAddress.Builder.newInstance().type("test").build();
    }


}
