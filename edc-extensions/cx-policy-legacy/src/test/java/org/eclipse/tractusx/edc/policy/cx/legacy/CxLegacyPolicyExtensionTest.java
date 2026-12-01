/********************************************************************************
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
 ********************************************************************************/

package org.eclipse.tractusx.edc.policy.cx.legacy;

import org.eclipse.edc.connector.controlplane.catalog.spi.policy.CatalogPolicyContext;
import org.eclipse.edc.connector.controlplane.contract.spi.policy.ContractNegotiationPolicyContext;
import org.eclipse.edc.connector.controlplane.contract.spi.policy.TransferProcessPolicyContext;
import org.eclipse.edc.policy.engine.PolicyEngineImpl;
import org.eclipse.edc.policy.engine.RuleBindingRegistryImpl;
import org.eclipse.edc.policy.engine.spi.PolicyEngine;
import org.eclipse.edc.policy.engine.spi.plan.step.AtomicConstraintStep;
import org.eclipse.edc.policy.model.Action;
import org.eclipse.edc.policy.model.AtomicConstraint;
import org.eclipse.edc.policy.model.LiteralExpression;
import org.eclipse.edc.policy.model.Operator;
import org.eclipse.edc.policy.model.Permission;
import org.eclipse.edc.policy.model.Policy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.edc.connector.controlplane.catalog.spi.policy.CatalogPolicyContext.CATALOG_SCOPE;
import static org.eclipse.edc.connector.controlplane.contract.spi.policy.ContractNegotiationPolicyContext.NEGOTIATION_SCOPE;
import static org.eclipse.edc.connector.controlplane.contract.spi.policy.TransferProcessPolicyContext.TRANSFER_SCOPE;
import static org.eclipse.edc.jsonld.spi.PropertyAndTypeNames.ODRL_USE_ACTION_ATTRIBUTE;
import static org.eclipse.tractusx.edc.edr.spi.CoreConstants.CX_POLICY_NS;

/**
 * Registers the legacy Catena-X policy functions and scope bindings with the EDC policy engine and checks that EDC
 * accepts the legacy constraints and evaluates them in the negotiation and transfer scopes.
 */
class CxLegacyPolicyExtensionTest {

    private final PolicyEngine policyEngine = new PolicyEngineImpl(new RuleBindingRegistryImpl());

    @BeforeEach
    void setup() {
        policyEngine.registerScope(CATALOG_SCOPE, CatalogPolicyContext.class);
        policyEngine.registerScope(NEGOTIATION_SCOPE, ContractNegotiationPolicyContext.class);
        policyEngine.registerScope(TRANSFER_SCOPE, TransferProcessPolicyContext.class);

        CxLegacyPolicyExtension.registerFunctions(policyEngine);
        CxLegacyPolicyExtension.registerBindings(policyEngine);
    }

    @ParameterizedTest
    @ValueSource(strings = { "Membership", "FrameworkAgreement.pcf", "Dismantler.activityType", "UsagePurpose", "ContractReference" })
    void shouldBindConstraintToNegotiationAndTransfer(String leftOperand) {
        var policy = Policy.Builder.newInstance()
                .permission(Permission.Builder.newInstance()
                        .action(Action.Builder.newInstance().type(ODRL_USE_ACTION_ATTRIBUTE).build())
                        .constraint(AtomicConstraint.Builder.newInstance()
                                .leftExpression(new LiteralExpression(CX_POLICY_NS + leftOperand))
                                .operator(Operator.EQ)
                                .rightExpression(new LiteralExpression("active"))
                                .build())
                        .build())
                .build();

        var validation = policyEngine.validate(policy);
        if (validation.failed()) {
            assertThat(validation.getFailureMessages()).noneMatch(message -> message.contains("is not bound to any"));
        }

        List.of(NEGOTIATION_SCOPE, TRANSFER_SCOPE).forEach(scope -> {
            var permissionStep = policyEngine.createEvaluationPlan(scope, policy).getPermissionSteps();
            assertThat(permissionStep).singleElement().satisfies(step -> {
                assertThat(step.isFiltered()).as("rule filtered in scope %s: %s", scope, step.getFilteringReasons()).isFalse();
                assertThat(step.getConstraintSteps()).singleElement().isInstanceOfSatisfying(AtomicConstraintStep.class, constraintStep -> {
                    assertThat(constraintStep.isFiltered()).as("constraint filtered in scope %s: %s", scope, constraintStep.filteringReasons()).isFalse();
                    assertThat(constraintStep.functionName()).isNotNull();
                });
            });
        });
    }
}
