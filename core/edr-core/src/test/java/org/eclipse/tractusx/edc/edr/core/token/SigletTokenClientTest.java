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

import okhttp3.MediaType;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.eclipse.edc.http.spi.EdcHttpClient;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.ServiceFailure;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SigletTokenClientTest {

    private final EdcHttpClient httpClient = mock();
    private final Monitor monitor = mock();

    @BeforeEach
    void setUp() {
        when(monitor.withPrefix(anyString())).thenReturn(monitor);
    }

    @Test
    void getToken_shouldReadTheTokenOfTheTransfer() throws IOException {
        when(httpClient.execute(any(Request.class))).thenAnswer(i -> response(i.getArgument(0), 200, "{\"token\":\"access-token\",\"endpoint\":\"http://e\"}"));

        var result = client(() -> "Bearer caller").getToken("consumer", "tp-1");

        assertThat(result.succeeded()).isTrue();
        assertThat(result.getContent()).isEqualTo("access-token");
        var request = ArgumentCaptor.forClass(Request.class);
        verify(httpClient).execute(request.capture());
        assertThat(request.getValue().url().toString()).isEqualTo("http://siglet:8080/tokens/consumer/tp-1");
        assertThat(request.getValue().header("Authorization")).isEqualTo("Bearer caller");
    }

    @Test
    void getToken_shouldBeNotFound_whenTheDataPlaneHoldsNoToken() throws IOException {
        when(httpClient.execute(any(Request.class))).thenAnswer(i -> response(i.getArgument(0), 404, ""));

        var result = client(null).getToken("consumer", "tp-1");

        assertThat(result.failed()).isTrue();
        assertThat(result.reason()).isEqualTo(ServiceFailure.Reason.NOT_FOUND);
    }

    @Test
    void getToken_shouldFail_whenTheDataPlaneFails() throws IOException {
        when(httpClient.execute(any(Request.class))).thenAnswer(i -> response(i.getArgument(0), 500, "boom"));

        assertThat(client(null).getToken("consumer", "tp-1").failed()).isTrue();
    }

    @Test
    void getToken_shouldFail_whenTheAnswerHasNoToken() throws IOException {
        when(httpClient.execute(any(Request.class))).thenAnswer(i -> response(i.getArgument(0), 200, "{}"));

        assertThat(client(null).getToken("consumer", "tp-1").failed()).isTrue();
    }

    @Test
    void getToken_shouldFail_whenTheDataPlaneIsNotReachable() throws IOException {
        when(httpClient.execute(any(Request.class))).thenThrow(new IOException("connection refused"));

        assertThat(client(null).getToken("consumer", "tp-1").failed()).isTrue();
    }

    @Test
    void getToken_shouldEncodeThePathSegments() throws IOException {
        when(httpClient.execute(any(Request.class))).thenAnswer(i -> response(i.getArgument(0), 200, "{\"token\":\"t\"}"));

        client(null).getToken("ctx/other", "tp-1");

        var request = ArgumentCaptor.forClass(Request.class);
        verify(httpClient).execute(request.capture());
        assertThat(request.getValue().url().encodedPath()).isEqualTo("/tokens/ctx%2Fother/tp-1");
    }

    private SigletTokenClient client(Supplier<String> authorization) {
        return new SigletTokenClient(httpClient, JsonMapper.builder().build(), "http://siglet:8080/", authorization, monitor);
    }

    private Response response(Request request, int code, String body) {
        return new Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(code).message("msg")
                .body(ResponseBody.create(body, MediaType.get("application/json"))).build();
    }
}
