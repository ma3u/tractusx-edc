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

package org.eclipse.tractusx.edc.edr.core.token;

import okhttp3.Request;
import org.eclipse.edc.http.spi.EdcHttpClient;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.ServiceResult;
import org.eclipse.tractusx.edc.edr.spi.token.DataPlaneTokenClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.function.Supplier;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Reads the access token of a consumer pull transfer from siglet's token cache API
 * ({@code GET <base url>/tokens/{participantContextId}/{transferProcessId}}). siglet renews the token with the
 * provider's refresh endpoint when it is about to expire.
 */
public class SigletTokenClient implements DataPlaneTokenClient {

    private final EdcHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    private final Supplier<String> authorizationSupplier;
    private final Monitor monitor;

    /**
     * Creates a client of the siglet token API at {@code baseUrl}.
     *
     * @param authorizationSupplier supplies the Authorization header value for siglet's token API, or {@code null} when
     *                              the token API is not authenticated
     */
    public SigletTokenClient(EdcHttpClient httpClient, ObjectMapper objectMapper, String baseUrl, Supplier<String> authorizationSupplier, Monitor monitor) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.authorizationSupplier = authorizationSupplier;
        this.monitor = monitor.withPrefix(getClass().getSimpleName());
    }

    @Override
    public ServiceResult<String> getToken(String participantContextId, String transferProcessId) {
        var url = "%s/tokens/%s/%s".formatted(baseUrl, encode(participantContextId), encode(transferProcessId));
        var builder = new Request.Builder().url(url).get();
        var authorization = authorizationSupplier == null ? null : authorizationSupplier.get();
        if (authorization != null) {
            builder.header("Authorization", authorization);
        }
        try (var response = httpClient.execute(builder.build())) {
            if (response.code() == 404) {
                return ServiceResult.notFound("The data plane holds no access token for transfer process '%s'".formatted(transferProcessId));
            }
            if (!response.isSuccessful()) {
                monitor.warning("Reading the access token of transfer process '%s' failed: HTTP %s".formatted(transferProcessId, response.code()));
                return ServiceResult.unexpected("The data plane answered HTTP %s for the access token of transfer process '%s'"
                        .formatted(response.code(), transferProcessId));
            }
            var token = objectMapper.readTree(response.body().string()).path("token").asString(null);
            return token == null || token.isBlank()
                    ? ServiceResult.unexpected("The data plane returned no access token for transfer process '%s'".formatted(transferProcessId))
                    : ServiceResult.success(token);
        } catch (IOException | JacksonException e) {
            monitor.warning("Reading the access token of transfer process '%s' failed".formatted(transferProcessId), e);
            return ServiceResult.unexpected("Could not read the access token of transfer process '%s': %s".formatted(transferProcessId, e.getMessage()));
        }
    }

    private static String encode(String segment) {
        return URLEncoder.encode(segment, UTF_8).replace("+", "%20");
    }
}
