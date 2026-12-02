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

package org.eclipse.tractusx.edc.core.utils;

import jakarta.json.Json;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RightOperandValuesTest {

    @Test
    void of_plainStrings_asEdc10TransformsAnArray() {
        assertThat(RightOperandValues.of(List.of("BPNL000000000002", "BPNL000000000003")))
                .containsExactly("BPNL000000000002", "BPNL000000000003");
    }

    @Test
    void of_jsonLdValueObjects() {
        var list = List.of(Map.of("@value", Json.createValue("BPNL000000000002")), Map.of("@value", Json.createValue("BPNL000000000003")));
        assertThat(RightOperandValues.of(list)).containsExactly("BPNL000000000002", "BPNL000000000003");
    }

    @Test
    void of_valueObjectsSerializedByJackson() {
        var list = List.of(Map.of("@value", Map.of("string", "BPNL000000000002", "chars", "BPNL000000000002", "valueType", "STRING")));
        assertThat(RightOperandValues.of(list)).containsExactly("BPNL000000000002");
    }

    @Test
    void of_jsonStrings() {
        assertThat(RightOperandValues.of(List.of(Json.createValue("a"), Json.createValue("b")))).containsExactly("a", "b");
    }

    @Test
    void of_leavesOutEntriesWithoutStringValue() {
        assertThat(RightOperandValues.of(List.of(Map.of("other", "x"), 42, Map.of("@value", Map.of("number", 1)), "a"))).containsExactly("a");
    }
}
