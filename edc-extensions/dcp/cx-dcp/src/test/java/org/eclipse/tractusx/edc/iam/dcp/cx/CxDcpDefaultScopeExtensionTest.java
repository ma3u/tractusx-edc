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
import org.eclipse.edc.junit.extensions.DependencyInjectionExtension;
import org.eclipse.edc.spi.EdcException;
import org.eclipse.edc.spi.result.ServiceResult;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.eclipse.edc.protocol.dsp.spi.type.Dsp08Constants.DATASPACE_PROTOCOL_HTTP_V_08;
import static org.eclipse.edc.protocol.dsp.spi.type.Dsp2025Constants.DATASPACE_PROTOCOL_HTTP_V_2025_1;
import static org.eclipse.tractusx.edc.TxDcpConstants.BPN_SCOPE;
import static org.eclipse.tractusx.edc.TxDcpConstants.DATA_EXCHANGE_GOVERNANCE_SCOPE;
import static org.eclipse.tractusx.edc.TxDcpConstants.MEMBERSHIP_SCOPE;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(DependencyInjectionExtension.class)
public class CxDcpDefaultScopeExtensionTest {

    private final DcpScopeRegistry scopeRegistry = mock();

    @BeforeEach
    void setup(ServiceExtensionContext context) {
        context.registerService(DcpScopeRegistry.class, scopeRegistry);
        when(scopeRegistry.register(any())).thenReturn(ServiceResult.success());
    }

    @Test
    void initialize_registersDefaultScopesPerProfile(ServiceExtensionContext context, CxDcpDefaultScopeExtension extension) {
        extension.initialize(context);

        var captor = ArgumentCaptor.forClass(DcpScope.class);
        verify(scopeRegistry, times(4)).register(captor.capture());
        assertThat(captor.getAllValues()).allSatisfy(scope -> assertThat(scope.getType()).isEqualTo(DcpScope.Type.DEFAULT));
        assertThat(captor.getAllValues()).filteredOn(scope -> DATASPACE_PROTOCOL_HTTP_V_2025_1.equals(scope.getProfile()))
                .extracting(DcpScope::getValue)
                .containsExactlyInAnyOrder(MEMBERSHIP_SCOPE, DATA_EXCHANGE_GOVERNANCE_SCOPE, BPN_SCOPE);
        assertThat(captor.getAllValues()).filteredOn(scope -> DATASPACE_PROTOCOL_HTTP_V_08.equals(scope.getProfile()))
                .extracting(DcpScope::getValue)
                .containsExactly(MEMBERSHIP_SCOPE);
    }

    @Test
    void initialize_whenRegistrationFails_throws(ServiceExtensionContext context, CxDcpDefaultScopeExtension extension) {
        when(scopeRegistry.register(any())).thenReturn(ServiceResult.conflict("already there"));

        assertThatThrownBy(() -> extension.initialize(context)).isInstanceOf(EdcException.class);
    }
}
