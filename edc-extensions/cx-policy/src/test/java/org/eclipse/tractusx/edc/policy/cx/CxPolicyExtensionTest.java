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

package org.eclipse.tractusx.edc.policy.cx;

import org.eclipse.edc.connector.controlplane.catalog.spi.policy.CatalogPolicyContext;
import org.eclipse.edc.connector.controlplane.contract.spi.policy.ContractNegotiationPolicyContext;
import org.eclipse.edc.connector.controlplane.contract.spi.policy.TransferProcessPolicyContext;
import org.eclipse.edc.connector.policy.monitor.spi.PolicyMonitorContext;
import org.eclipse.edc.junit.extensions.DependencyInjectionExtension;
import org.eclipse.edc.policy.engine.PolicyEngineImpl;
import org.eclipse.edc.policy.engine.RuleBindingRegistryImpl;
import org.eclipse.edc.policy.engine.spi.PolicyEngine;
import org.eclipse.edc.policy.engine.spi.plan.PolicyEvaluationPlan;
import org.eclipse.edc.policy.engine.spi.plan.step.AtomicConstraintStep;
import org.eclipse.edc.policy.engine.spi.plan.step.RuleStep;
import org.eclipse.edc.policy.model.Action;
import org.eclipse.edc.policy.model.AtomicConstraint;
import org.eclipse.edc.policy.model.Duty;
import org.eclipse.edc.policy.model.LiteralExpression;
import org.eclipse.edc.policy.model.Operator;
import org.eclipse.edc.policy.model.Permission;
import org.eclipse.edc.policy.model.Policy;
import org.eclipse.edc.policy.model.Prohibition;
import org.eclipse.edc.policy.model.Rule;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.validator.spi.JsonObjectValidatorRegistry;
import org.eclipse.tractusx.edc.spi.identity.mapper.BdrsClient;
import org.eclipse.tractusx.edc.validation.businesspartner.spi.store.BusinessPartnerStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.edc.connector.controlplane.catalog.spi.policy.CatalogPolicyContext.CATALOG_SCOPE;
import static org.eclipse.edc.connector.controlplane.contract.spi.policy.ContractNegotiationPolicyContext.NEGOTIATION_SCOPE;
import static org.eclipse.edc.connector.controlplane.contract.spi.policy.TransferProcessPolicyContext.TRANSFER_SCOPE;
import static org.eclipse.edc.connector.policy.monitor.spi.PolicyMonitorContext.POLICY_MONITOR_SCOPE;
import static org.eclipse.edc.jsonld.spi.PropertyAndTypeNames.ODRL_USE_ACTION_ATTRIBUTE;
import static org.eclipse.tractusx.edc.edr.spi.CoreConstants.CX_POLICY_2025_09_NS;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.Mockito.mock;

/**
 * Registers the Catena-X policy functions and scope bindings with the EDC policy engine and checks, for every Catena-X
 * constraint, that EDC accepts it (the action and the left operand are bound to a scope and to a function) and that it
 * is evaluated, not filtered out, in each scope it belongs to.
 */
@ExtendWith(DependencyInjectionExtension.class)
class CxPolicyExtensionTest {

    private static final String ACCESS_ACTION = CX_POLICY_2025_09_NS + "access";
    private static final Set<String> ALL_SCOPES = Set.of(CATALOG_SCOPE, NEGOTIATION_SCOPE, TRANSFER_SCOPE, POLICY_MONITOR_SCOPE);
    private static final Set<String> NEGOTIATION_AND_TRANSFER = Set.of(NEGOTIATION_SCOPE, TRANSFER_SCOPE);
    private static final Set<String> TRANSFER_AND_MONITOR = Set.of(TRANSFER_SCOPE, POLICY_MONITOR_SCOPE);
    private static final Set<String> CATALOG_NEGOTIATION_TRANSFER = Set.of(CATALOG_SCOPE, NEGOTIATION_SCOPE, TRANSFER_SCOPE);

    private final PolicyEngine policyEngine = new PolicyEngineImpl(new RuleBindingRegistryImpl());

    @BeforeEach
    void setup(ServiceExtensionContext context) {
        // the scopes and the "use" bindings that the upstream contract and policy monitor cores register
        policyEngine.registerScope(CATALOG_SCOPE, CatalogPolicyContext.class);
        policyEngine.registerScope(NEGOTIATION_SCOPE, ContractNegotiationPolicyContext.class);
        policyEngine.registerScope(TRANSFER_SCOPE, TransferProcessPolicyContext.class);
        policyEngine.registerScope(POLICY_MONITOR_SCOPE, PolicyMonitorContext.class);
        policyEngine.bindScope(ODRL_USE_ACTION_ATTRIBUTE, TRANSFER_SCOPE);
        policyEngine.bindScope(ODRL_USE_ACTION_ATTRIBUTE, POLICY_MONITOR_SCOPE);

        context.registerService(PolicyEngine.class, policyEngine);
        context.registerService(BusinessPartnerStore.class, mock());
        context.registerService(BdrsClient.class, mock());
        context.registerService(JsonObjectValidatorRegistry.class, mock());
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("catenaxConstraints")
    void shouldBindConstraintToScopesAndFunctions(Class<? extends Rule> ruleType, String leftOperand, String action, Set<String> expectedScopes,
                                                  ServiceExtensionContext context, CxPolicyExtension extension) {
        extension.initialize(context);
        var policy = policyWith(ruleType, action, leftOperand);

        var validation = policyEngine.validate(policy);
        if (validation.failed()) {
            assertThat(validation.getFailureMessages()).noneMatch(message -> message.contains("is not bound to any"));
        }

        expectedScopes.forEach(scope -> {
            var plan = policyEngine.createEvaluationPlan(scope, policy);
            var ruleStep = ruleStep(plan, ruleType);
            assertThat(ruleStep.isFiltered()).as("rule filtered in scope %s: %s", scope, ruleStep.getFilteringReasons()).isFalse();
            assertThat(ruleStep.getConstraintSteps()).singleElement().isInstanceOfSatisfying(AtomicConstraintStep.class, step -> {
                assertThat(step.isFiltered()).as("constraint filtered in scope %s: %s", scope, step.filteringReasons()).isFalse();
                assertThat(step.functionName()).isNotNull();
            });
        });

        ALL_SCOPES.stream().filter(scope -> !expectedScopes.contains(scope)).forEach(scope -> {
            var plan = policyEngine.createEvaluationPlan(scope, policy);
            var ruleStep = ruleStep(plan, ruleType);
            var constraintFiltered = ruleStep.getConstraintSteps().stream()
                    .map(AtomicConstraintStep.class::cast)
                    .allMatch(AtomicConstraintStep::isFiltered);
            assertThat(ruleStep.isFiltered() || constraintFiltered).as("evaluated in scope %s", scope).isTrue();
        });

        // a constraint that is kept in a scope the policy is evaluated in, but has no function there, fails the evaluation
        scopesEvaluating(action).forEach(scope -> {
            var plan = policyEngine.createEvaluationPlan(scope, policy);
            var ruleStep = ruleStep(plan, ruleType);
            if (!ruleStep.isFiltered()) {
                assertThat(ruleStep.getConstraintSteps()).map(AtomicConstraintStep.class::cast)
                        .allSatisfy(step -> assertThat(step.functionName() != null || isOutOfScope(step))
                                .as("constraint kept in scope %s without a function", scope).isTrue());
            }
        });
    }

    /**
     * The scopes in which EDC evaluates an access policy (catalog, also during the negotiation) or a usage policy.
     */
    private static Set<String> scopesEvaluating(String action) {
        return ACCESS_ACTION.equals(action) ? Set.of(CATALOG_SCOPE) : Set.of(NEGOTIATION_SCOPE, TRANSFER_SCOPE, POLICY_MONITOR_SCOPE);
    }

    private static boolean isOutOfScope(AtomicConstraintStep step) {
        return step.filteringReasons().stream().anyMatch(reason -> reason.contains("is not bound to scope"));
    }

    private static Stream<Arguments> catenaxConstraints() {
        return Stream.of(
                // access policies
                arguments(Permission.class, "Membership", ACCESS_ACTION, CATALOG_NEGOTIATION_TRANSFER),
                arguments(Permission.class, "FrameworkAgreement", ACCESS_ACTION, CATALOG_NEGOTIATION_TRANSFER),
                arguments(Permission.class, "BusinessPartnerGroup", ACCESS_ACTION, Set.of(CATALOG_SCOPE)),
                arguments(Permission.class, "BusinessPartnerNumber", ACCESS_ACTION, Set.of(CATALOG_SCOPE)),
                // usage policies: permissions
                arguments(Permission.class, "Membership", ODRL_USE_ACTION_ATTRIBUTE, CATALOG_NEGOTIATION_TRANSFER),
                arguments(Permission.class, "FrameworkAgreement", ODRL_USE_ACTION_ATTRIBUTE, CATALOG_NEGOTIATION_TRANSFER),
                arguments(Permission.class, "UsagePurpose", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Permission.class, "ContractReference", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Permission.class, "AffiliatesBpnl", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Permission.class, "AffiliatesRegion", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Permission.class, "DataFrequency", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Permission.class, "DataUsageEndDefinition", ODRL_USE_ACTION_ATTRIBUTE, TRANSFER_AND_MONITOR),
                arguments(Permission.class, "DataUsageEndDate", ODRL_USE_ACTION_ATTRIBUTE, TRANSFER_AND_MONITOR),
                arguments(Permission.class, "DataUsageEndDurationDays", ODRL_USE_ACTION_ATTRIBUTE, TRANSFER_AND_MONITOR),
                arguments(Permission.class, "JurisdictionLocation", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Permission.class, "JurisdictionLocationReference", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Permission.class, "Liability", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Permission.class, "ExclusiveUsage", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Permission.class, "Precedence", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Permission.class, "VersionChanges", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Permission.class, "Warranty", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Permission.class, "WarrantyDefinition", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Permission.class, "WarrantyDurationMonths", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Permission.class, "ContractTermination", ODRL_USE_ACTION_ATTRIBUTE, Set.of(NEGOTIATION_SCOPE)),
                arguments(Permission.class, "ConfidentialInformationMeasures", ODRL_USE_ACTION_ATTRIBUTE, Set.of(NEGOTIATION_SCOPE)),
                arguments(Permission.class, "ConfidentialInformationSharing", ODRL_USE_ACTION_ATTRIBUTE, Set.of(NEGOTIATION_SCOPE)),
                // usage policies: prohibitions
                arguments(Prohibition.class, "AffiliatesBpnl", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Prohibition.class, "AffiliatesRegion", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                arguments(Prohibition.class, "UsageRestriction", ODRL_USE_ACTION_ATTRIBUTE, NEGOTIATION_AND_TRANSFER),
                // usage policies: obligations
                arguments(Duty.class, "DataProvisioningEndDurationDays", ODRL_USE_ACTION_ATTRIBUTE, TRANSFER_AND_MONITOR),
                arguments(Duty.class, "DataProvisioningEndDate", ODRL_USE_ACTION_ATTRIBUTE, TRANSFER_AND_MONITOR)
        );
    }

    private static Policy policyWith(Class<? extends Rule> ruleType, String action, String leftOperand) {
        var constraint = AtomicConstraint.Builder.newInstance()
                .leftExpression(new LiteralExpression(CX_POLICY_2025_09_NS + leftOperand))
                .operator(Operator.EQ)
                .rightExpression(new LiteralExpression("value"))
                .build();
        var odrlAction = Action.Builder.newInstance().type(action).build();
        var policy = Policy.Builder.newInstance();
        if (ruleType == Permission.class) {
            policy.permission(Permission.Builder.newInstance().action(odrlAction).constraint(constraint).build());
        } else if (ruleType == Prohibition.class) {
            policy.prohibition(Prohibition.Builder.newInstance().action(odrlAction).constraint(constraint).build());
        } else {
            policy.duty(Duty.Builder.newInstance().action(odrlAction).constraint(constraint).build());
        }
        return policy.build();
    }

    private static RuleStep<?> ruleStep(PolicyEvaluationPlan plan, Class<? extends Rule> ruleType) {
        if (ruleType == Permission.class) {
            assertThat(plan.getPermissionSteps()).hasSize(1);
            return plan.getPermissionSteps().get(0);
        } else if (ruleType == Prohibition.class) {
            assertThat(plan.getProhibitionSteps()).hasSize(1);
            return plan.getProhibitionSteps().get(0);
        }
        assertThat(plan.getObligationSteps()).hasSize(1);
        return plan.getObligationSteps().get(0);
    }
}
