/********************************************************************************
 * Copyright (c) 2026 Bayerische Motoren Werke Aktiengesellschaft (BMW AG)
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

package org.eclipse.tractusx.edc.validators.contractdefinitionpolicies;

import org.eclipse.edc.connector.controlplane.policy.spi.PolicyDefinition;
import org.eclipse.edc.connector.controlplane.services.spi.policydefinition.PolicyDefinitionService;
import org.eclipse.edc.spi.query.QuerySpec;

import java.util.List;

import static org.eclipse.edc.spi.query.Criterion.criterion;

/**
 * Looks up policy definitions by id for the request validators. Since EDC 1.0 policy definitions belong to a participant
 * context, but a {@code Validator<JsonObject>} only sees the request body, not the participant context of the request
 * path. The lookup therefore returns the definitions with that id in every participant context; with a single participant
 * context this is exactly the definition the request refers to.
 */
final class PolicyDefinitions {

    private PolicyDefinitions() {
    }

    static List<PolicyDefinition> findAllById(PolicyDefinitionService service, String policyId) {
        var query = QuerySpec.Builder.newInstance().filter(criterion("id", "=", policyId)).build();
        return service.search(query).orElse(failure -> List.of());
    }
}
