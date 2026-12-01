/********************************************************************************
 * Copyright (c) 2024 Bayerische Motoren Werke Aktiengesellschaft (BMW AG)
 * Copyright (c) 2025 SAP SE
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
import org.eclipse.edc.junit.extensions.DependencyInjectionExtension;
import org.eclipse.edc.spi.EdcException;
import org.eclipse.edc.spi.result.ServiceResult;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.spi.system.configuration.ConfigFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.eclipse.tractusx.edc.iam.dcp.DcpDefaultScopeExtension.TX_DCP_DEFAULT_SCOPE_PREFIX;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(DependencyInjectionExtension.class)
public class DcpDefaultScopeExtensionTest {

    private final DcpScopeRegistry scopeRegistry = mock();

    @BeforeEach
    void setup(ServiceExtensionContext context) {
        context.registerService(DcpScopeRegistry.class, scopeRegistry);
        when(scopeRegistry.register(any())).thenReturn(ServiceResult.success());
    }

    @Test
    void initialize_withoutConfiguredScopes_registersNothing(ServiceExtensionContext context, DcpDefaultScopeExtension extension) {
        extension.initialize(context);

        verify(scopeRegistry, never()).register(any());
    }

    @Test
    void initialize_withConfiguredScopes_registersDefaultScopes(ServiceExtensionContext context, DcpDefaultScopeExtension extension) {
        when(context.getConfig(TX_DCP_DEFAULT_SCOPE_PREFIX)).thenReturn(ConfigFactory.fromMap(Map.of(
                "foo.alias", "org.test.alias.foo",
                "foo.type", "FooCredential",
                "foo.operation", "read",
                "bar.alias", "org.test.alias.bar",
                "bar.type", "BarCredential",
                "bar.operation", "write")));

        extension.initialize(context);

        var captor = ArgumentCaptor.forClass(DcpScope.class);
        verify(scopeRegistry, times(2)).register(captor.capture());
        assertThat(captor.getAllValues())
                .allSatisfy(scope -> {
                    assertThat(scope.getType()).isEqualTo(DcpScope.Type.DEFAULT);
                    assertThat(scope.getProfile()).isEqualTo(DcpScope.WILDCARD);
                })
                .extracting(DcpScope::getValue)
                .containsExactlyInAnyOrder("org.test.alias.foo:FooCredential:read", "org.test.alias.bar:BarCredential:write");
    }

    @Test
    void initialize_whenRegistrationFails_throws(ServiceExtensionContext context, DcpDefaultScopeExtension extension) {
        when(context.getConfig(TX_DCP_DEFAULT_SCOPE_PREFIX)).thenReturn(ConfigFactory.fromMap(Map.of(
                "foo.alias", "org.test.alias.foo",
                "foo.type", "FooCredential",
                "foo.operation", "read")));
        when(scopeRegistry.register(any())).thenReturn(ServiceResult.conflict("already there"));

        assertThatThrownBy(() -> extension.initialize(context)).isInstanceOf(EdcException.class);
    }
}
