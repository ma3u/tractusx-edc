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

package org.eclipse.tractusx.edc.iam.dcp;

import org.eclipse.edc.iam.decentralizedclaims.spi.scope.DcpScope;
import org.eclipse.edc.iam.decentralizedclaims.spi.scope.DcpScopeRegistry;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.runtime.metamodel.annotation.Setting;
import org.eclipse.edc.spi.EdcException;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.spi.system.configuration.Config;

import java.util.List;

import static java.lang.String.format;
import static org.eclipse.tractusx.edc.iam.dcp.DcpDefaultScopeExtension.NAME;

/**
 * Registers the Tractus-X default DCP scopes (setting {@value #TX_DCP_DEFAULT_SCOPE_PREFIX}) as upstream DCP scopes
 * of type {@link DcpScope.Type#DEFAULT}, valid for every dataspace profile. Since EDC 1.0 the decentralized claims
 * core requests default scopes on every catalog, negotiation and transfer request itself, which replaces the former
 * Tractus-X policy post-validator. New deployments can configure the same scopes directly with
 * {@code edc.iam.dcp.scopes.<id>.*}.
 */
@Extension(NAME)
public class DcpDefaultScopeExtension implements ServiceExtension {

    public static final String TX_DCP_DEFAULT_SCOPE_PREFIX = "tx.edc.iam.dcp.default-scopes";
    public static final String TX_DCP_DEFAULT_SCOPE_PREFIX_CONFIG_ALIAS = TX_DCP_DEFAULT_SCOPE_PREFIX + ".<scopeAlias>.";
    @Setting(context = TX_DCP_DEFAULT_SCOPE_PREFIX_CONFIG_ALIAS, description = "The alias of the scope e.g. org.eclipse.edc.vc.type")
    public static final String ALIAS = "alias";
    @Setting(context = TX_DCP_DEFAULT_SCOPE_PREFIX_CONFIG_ALIAS, description = "The alias of the scope e.g. MembershipCredential")
    public static final String TYPE = "type";
    @Setting(context = TX_DCP_DEFAULT_SCOPE_PREFIX_CONFIG_ALIAS, description = "The alias of the scope e.g. read")
    public static final String OPERATION = "operation";
    static final String NAME = "Tractusx default scope extension";
    static final String SCOPE_ID_PREFIX = "tx-default-";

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
        defaultScopes(context.getConfig(TX_DCP_DEFAULT_SCOPE_PREFIX)).forEach(scope -> scopeRegistry.register(scope)
                .orElseThrow(failure -> new EdcException(format("Failed to register default DCP scope %s: %s", scope.getId(), failure.getFailureDetail()))));
    }

    private List<DcpScope> defaultScopes(Config config) {
        return config.partition().map(this::createScope).toList();
    }

    private DcpScope createScope(Config config) {
        var value = format("%s:%s:%s", config.getString(ALIAS), config.getString(TYPE), config.getString(OPERATION));
        return DcpScope.Builder.newInstance()
                .id(SCOPE_ID_PREFIX + config.currentNode())
                .type(DcpScope.Type.DEFAULT)
                .value(value)
                .profile(DcpScope.WILDCARD)
                .build();
    }
}
