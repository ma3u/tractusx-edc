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

package org.eclipse.tractusx.edc.edr.spi.testfixtures;

// Taken from Eclipse EDC 0.18.2 (org.eclipse.edc:edr-store-spi), which EDC 1.0 removed
// (eclipse-edc/Connector#5896). Tractus-X keeps the consumer EDR store until EDRs are served
// by the consumer's data plane.

import org.eclipse.edc.controlplane.DataAddress;
import org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry;

import java.util.UUID;

public class TestFunctions {

    public static EndpointDataReferenceEntry edrEntry(String assetId, String agreementId, String transferProcessId, String contractNegotiationId, String providerId) {
        return EndpointDataReferenceEntry.Builder.newInstance()
                .assetId(assetId)
                .agreementId(agreementId)
                .transferProcessId(transferProcessId)
                .providerId(UUID.randomUUID().toString())
                .contractNegotiationId(contractNegotiationId)
                .participantContextId("participantContextId")
                .build();
    }

    public static EndpointDataReferenceEntry edrEntry(String assetId, String agreementId, String transferProcessId, String contractNegotiationId) {
        return edrEntry(assetId, agreementId, transferProcessId, contractNegotiationId, UUID.randomUUID().toString());
    }

    public static EndpointDataReferenceEntry.Builder edrEntryBuilder(String assetId, String agreementId, String transferProcessId, String contractNegotiationId, String providerId) {
        return EndpointDataReferenceEntry.Builder.newInstance()
                .assetId(assetId)
                .agreementId(agreementId)
                .transferProcessId(transferProcessId)
                .providerId(UUID.randomUUID().toString())
                .contractNegotiationId(contractNegotiationId)
                .participantContextId("participantContextId");
    }

    public static EndpointDataReferenceEntry.Builder edrEntryBuilder(String assetId, String agreementId, String transferProcessId, String contractNegotiationId) {
        return edrEntryBuilder(assetId, agreementId, transferProcessId, contractNegotiationId, UUID.randomUUID().toString());
    }

    public static EndpointDataReferenceEntry.Builder edrEntryBuilder() {
        return edrEntryBuilder("assetId", "agreementId", "transferProcessId", "contractNegotiationId");
    }

    public static EndpointDataReferenceEntry edrEntry() {
        return edrEntry("assetId", "agreementId", "transferProcessId", "contractNegotiationId");
    }

    public static DataAddress dataAddress() {
        return DataAddress.Builder.newInstance().type("test").build();
    }

}
