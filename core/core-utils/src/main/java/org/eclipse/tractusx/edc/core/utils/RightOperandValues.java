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

import jakarta.json.JsonString;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Reads the values of a list right operand (isAnyOf, isNoneOf, isAllOf) in every form it reaches a constraint function.
 * <ul>
 *   <li>EDC 1.0 transforms a JSON-LD array of more than one value into a {@code List<String>}
 *   (and an array of one value into a plain {@code String});</li>
 *   <li>earlier EDC versions passed JSON-LD value objects, {@code {"@value": JsonString}};</li>
 *   <li>a policy read back from a store serialized by Jackson carries {@code {"@value": {"string": "..."}}}.</li>
 * </ul>
 */
public final class RightOperandValues {

    private RightOperandValues() {
    }

    /**
     * The string values of a list right operand; entries of any other form are left out.
     *
     * @param rightOperand a list right operand
     * @return its string values, in order
     */
    public static List<String> of(List<?> rightOperand) {
        return rightOperand.stream()
                .map(RightOperandValues::valueOf)
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * The string value of one entry of a list right operand, or {@code null} if it has none.
     *
     * @param entry an entry of a list right operand
     * @return its string value, or {@code null}
     */
    public static String valueOf(Object entry) {
        if (entry instanceof String value) {
            return value;
        }
        if (entry instanceof JsonString value) {
            return value.getString();
        }
        if (entry instanceof Map<?, ?> map && map.containsKey("@value")) {
            var value = map.get("@value");
            if (value instanceof Map<?, ?> serialized) {
                return serialized.get("string") instanceof String string ? string : null;
            }
            return valueOf(value);
        }
        return null;
    }
}
