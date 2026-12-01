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

import org.eclipse.edc.spi.query.Criterion;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.result.StoreResult;
import org.eclipse.tractusx.edc.edr.spi.store.EndpointDataReferenceStore;
import org.eclipse.tractusx.edc.edr.spi.testfixtures.TestFunctions;
import org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry;
import org.junit.jupiter.api.Test;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static java.util.UUID.randomUUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.edc.spi.result.StoreFailure.Reason.GENERAL_ERROR;

/**
 * Default test suite for {@link EndpointDataReferenceStore} implementors
 */
public abstract class EndpointDataReferenceStoreTestBase {

    @Test
    void save() {

        var tpId = "tp1";
        var assetId = "asset1";

        var entry = TestFunctions.edrEntry(assetId, randomUUID().toString(), tpId, randomUUID().toString());

        getStore().save(entry, TestFunctions.dataAddress());

        var result = getStore().query(QuerySpec.max());
        assertThat(result.succeeded()).isTrue();
        assertThat(result.getContent())
                .first()
                .isNotNull()
                .extracting(EndpointDataReferenceEntry::getTransferProcessId)
                .isEqualTo(tpId);


        assertThat(getStore().resolveByTransferProcess(tpId)).extracting(StoreResult::getContent)
                .isNotNull();
    }

    @Test
    void query_noQuerySpec() {
        var all = IntStream.range(0, 10)
                .mapToObj(i -> TestFunctions.edrEntry("assetId" + i, "agreementId" + i, "tpId" + i, "cnId" + i))
                .peek(entry -> getStore().save(entry, TestFunctions.dataAddress()))
                .collect(Collectors.toList());


        var result = getStore().query(QuerySpec.none());
        assertThat(result.succeeded()).isTrue();
        assertThat(result.getContent()).containsExactlyInAnyOrderElementsOf(all);

    }

    @Test
    void query_assetIdQuerySpec() {
        IntStream.range(0, 10)
                .mapToObj(i -> TestFunctions.edrEntry("assetId" + i, "agreementId" + i, "tpId" + i, "cnId" + i))
                .forEach(entry -> getStore().save(entry, TestFunctions.dataAddress()));

        var entry = TestFunctions.edrEntry("assetId", "agreementId", "tpId", "cnId");
        getStore().save(entry, TestFunctions.dataAddress());

        var filter = Criterion.Builder.newInstance()
                .operandLeft("assetId")
                .operator("=")
                .operandRight(entry.getAssetId())
                .build();

        var result = getStore().query(QuerySpec.Builder.newInstance().filter(filter).build());
        assertThat(result.succeeded()).isTrue();
        assertThat(result.getContent()).containsOnly(entry);
    }

    @Test
    void query_agreementIdQuerySpec() {
        IntStream.range(0, 10)
                .mapToObj(i -> TestFunctions.edrEntry("assetId" + i, "agreementId" + i, "tpId" + i, "cnId" + i))
                .forEach(entry -> getStore().save(entry, TestFunctions.dataAddress()));


        var entry = TestFunctions.edrEntry("assetId", "agreementId", "tpId", "cnId");
        getStore().save(entry, TestFunctions.dataAddress());

        var filter = Criterion.Builder.newInstance()
                .operandLeft("agreementId")
                .operator("=")
                .operandRight(entry.getAgreementId())
                .build();


        var result = getStore().query(QuerySpec.Builder.newInstance().filter(filter).build());
        assertThat(result.succeeded()).isTrue();
        assertThat(result.getContent()).containsOnly(entry);
    }

    @Test
    void delete_shouldDelete_WhenFound() {

        var entry = TestFunctions.edrEntry("assetId", "agreementId", "tpId", "cnId");
        getStore().save(entry, TestFunctions.dataAddress());

        assertThat(getStore().delete(entry.getTransferProcessId()))
                .extracting(StoreResult::getContent)
                .isEqualTo(entry);

        var result = getStore().query(QuerySpec.max());

        assertThat(result.succeeded()).isTrue();
        assertThat(result.getContent()).hasSize(0);

    }

    @Test
    void deleteX_shouldReturnError_whenNotFound() {
        assertThat(getStore().delete("notFound"))
                .extracting(StoreResult::reason)
                .isEqualTo(GENERAL_ERROR);
    }

    protected abstract EndpointDataReferenceStore getStore();

}
