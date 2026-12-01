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

package org.eclipse.tractusx.edc.edr.core.receiver;

// Taken from Eclipse EDC 0.18.2 (org.eclipse.edc:edr-store-receiver), which EDC 1.0 removed
// (eclipse-edc/Connector#5896). Tractus-X keeps the consumer EDR store until EDRs are served
// by the consumer's data plane.

import org.eclipse.edc.connector.controlplane.transfer.spi.event.TransferProcessEvent;
import org.eclipse.edc.connector.controlplane.transfer.spi.types.TransferProcess;
import org.eclipse.edc.controlplane.CallbackAddress;
import org.eclipse.edc.spi.event.Event;
import org.eclipse.edc.spi.event.EventEnvelope;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public class TestFunctions {

    @SuppressWarnings("unchecked")
    public static <T extends Event> EventEnvelope<T> envelopeFor(T event) {

        return EventEnvelope.Builder
                .newInstance()
                .id(UUID.randomUUID().toString())
                .at(System.currentTimeMillis())
                .payload(event)
                .build();
    }

    public static <T extends TransferProcessEvent, B extends TransferProcessEvent.Builder<T, B>> B baseBuilder(B builder) {
        var callbacks = List.of(CallbackAddress.Builder.newInstance().uri("http://local").events(Set.of("test")).build());
        return builder.transferProcessId("id")
                .assetId("assetId")
                .type(TransferProcess.Type.CONSUMER.name())
                .contractId("agreementId")
                .participantContextId("participantContextId")
                .callbackAddresses(callbacks);
    }

}
