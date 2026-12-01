/*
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
 */

package org.eclipse.tractusx.edc.edr.spi.token;

import org.eclipse.edc.runtime.metamodel.annotation.ExtensionPoint;
import org.eclipse.edc.spi.result.ServiceResult;

/**
 * Reads the access token of a consumer pull transfer from the consumer's data plane.
 * <p>
 * With EDC 1.0 Data Plane Signaling the access token of a pull transfer is handed to the consumer's data plane, which
 * caches and renews it (e.g. siglet). The control plane only keeps the endpoint. The EDR API uses this client to
 * return a complete EDR (endpoint and token) to the consumer's applications.
 */
@ExtensionPoint
public interface DataPlaneTokenClient {

    /**
     * The current access token of a transfer.
     *
     * @param participantContextId the participant context that owns the transfer process
     * @param transferProcessId    the id of the consumer's transfer process (the data flow id at the data plane)
     * @return the access token, not found if the data plane holds no token for the transfer
     */
    ServiceResult<String> getToken(String participantContextId, String transferProcessId);
}
