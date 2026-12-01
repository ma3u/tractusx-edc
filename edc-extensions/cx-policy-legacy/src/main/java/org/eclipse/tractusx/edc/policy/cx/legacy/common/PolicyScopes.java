/********************************************************************************
 * Copyright (c) 2023 Bayerische Motoren Werke Aktiengesellschaft (BMW AG)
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

package org.eclipse.tractusx.edc.policy.cx.legacy.common;

/**
 * Defines standard EDC policy scopes.
 * <p>
 * EDC 1.0 no longer evaluates policies in the request scopes ({@code request.catalog},
 * {@code request.contract.negotiation}, {@code request.transfer.process}): the DCP scopes of a request are
 * extracted from the whole policy, so constraints do not need to be bound to a request scope any more.
 */
public interface PolicyScopes {
    String CATALOG_SCOPE = "catalog";
    String NEGOTIATION_SCOPE = "contract.negotiation";
    String TRANSFER_PROCESS_SCOPE = "transfer.process";
}
