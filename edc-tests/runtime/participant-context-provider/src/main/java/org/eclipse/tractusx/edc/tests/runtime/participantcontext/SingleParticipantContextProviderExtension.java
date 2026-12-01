/*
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
package org.eclipse.tractusx.edc.tests.runtime.participantcontext;

import org.eclipse.edc.participantcontext.single.spi.SingleParticipantContextSupplier;
import org.eclipse.edc.participantcontext.spi.types.ParticipantContext;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Provider;
import org.eclipse.edc.runtime.metamodel.annotation.Setting;
import org.eclipse.edc.spi.EdcException;
import org.eclipse.edc.spi.result.ServiceResult;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;

/**
 * Provides the single participant context of the TCK test runtimes with a regular provider.
 * <p>
 * EDC 1.0 builds it in a default provider from the settings {@code edc.participant.context.id} and
 * {@code edc.participant.id}. Default providers are not part of the extension ordering, so an extension that injects
 * the supplier (the DSP TCK extension does) can trigger it before the providing extension got its settings, and the
 * context is built without an id. A regular provider is ordered before the extensions that depend on it.
 */
@Extension(SingleParticipantContextProviderExtension.NAME)
public class SingleParticipantContextProviderExtension implements ServiceExtension {

    public static final String NAME = "Single participant context (test runtimes)";

    @Setting(key = "edc.participant.id", description = "The participant id (identity) of the runtime")
    private String participantId;

    @Setting(key = "edc.participant.context.id", description = "The participant context id of the runtime", required = false)
    private String participantContextId;

    private ServiceExtensionContext context;

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        this.context = context;
    }

    @Provider
    public SingleParticipantContextSupplier participantContextSupplier() {
        var identity = participantId != null ? participantId : context.getSetting("edc.participant.id", null);
        var contextId = participantContextId != null ? participantContextId : context.getSetting("edc.participant.context.id", identity);
        if (identity == null || contextId == null) {
            throw new EdcException("edc.participant.id and edc.participant.context.id must be set");
        }
        var participantContext = ParticipantContext.Builder.newInstance().participantContextId(contextId).identity(identity).build();
        return () -> ServiceResult.success(participantContext);
    }
}
