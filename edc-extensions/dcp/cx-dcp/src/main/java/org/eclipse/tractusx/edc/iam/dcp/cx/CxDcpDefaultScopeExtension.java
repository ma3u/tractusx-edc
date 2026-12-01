/********************************************************************************
 * Copyright (c) 2024 Bayerische Motoren Werke Aktiengesellschaft (BMW AG)
 * Copyright (c) 2026 SAP SE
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
 ********************************************************************************/

package org.eclipse.tractusx.edc.iam.dcp.cx;

import org.eclipse.edc.iam.decentralizedclaims.spi.scope.DcpScope;
import org.eclipse.edc.iam.decentralizedclaims.spi.scope.DcpScopeRegistry;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.spi.EdcException;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;

import java.util.Set;

import static java.lang.String.format;
import static org.eclipse.edc.protocol.dsp.spi.type.Dsp08Constants.DATASPACE_PROTOCOL_HTTP_V_08;
import static org.eclipse.edc.protocol.dsp.spi.type.Dsp2025Constants.DATASPACE_PROTOCOL_HTTP_V_2025_1;
import static org.eclipse.tractusx.edc.TxDcpConstants.DEFAULT_SCOPES;
import static org.eclipse.tractusx.edc.TxDcpConstants.V08_DEFAULT_SCOPES;
import static org.eclipse.tractusx.edc.iam.dcp.cx.CxDcpDefaultScopeExtension.NAME;

/**
 * Registers the Catena-X default DCP scopes as upstream {@link DcpScope}s of type {@link DcpScope.Type#DEFAULT}: the
 * Membership, DataExchangeGovernance and BPN credentials on the DSP 2025-1 profile, the Membership credential on the
 * DSP 0.8 profile. Since EDC 1.0 the decentralized claims core requests default scopes per dataspace profile itself.
 */
@Extension(NAME)
public class CxDcpDefaultScopeExtension implements ServiceExtension {

    static final String NAME = "CX default scope extension";
    static final String SCOPE_ID_PREFIX = "cx-default-";

    @Inject
    private DcpScopeRegistry scopeRegistry;

    @Inject
    private Monitor monitor;

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        register(DATASPACE_PROTOCOL_HTTP_V_2025_1, DEFAULT_SCOPES);
        register(DATASPACE_PROTOCOL_HTTP_V_08, V08_DEFAULT_SCOPES);
    }

    private void register(String profile, Set<String> scopes) {
        monitor.info(format("Registering catena-x default scopes %s for profile %s", scopes, profile));
        scopes.stream().sorted().forEach(value -> {
            var scope = DcpScope.Builder.newInstance()
                    .id(SCOPE_ID_PREFIX + profile + "-" + value)
                    .type(DcpScope.Type.DEFAULT)
                    .value(value)
                    .profile(profile)
                    .build();
            scopeRegistry.register(scope)
                    .orElseThrow(failure -> new EdcException(format("Failed to register default DCP scope %s: %s", scope.getId(), failure.getFailureDetail())));
        });
    }
}
