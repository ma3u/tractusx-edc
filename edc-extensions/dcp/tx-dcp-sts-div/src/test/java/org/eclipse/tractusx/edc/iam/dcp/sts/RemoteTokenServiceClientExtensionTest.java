/*
 * Copyright (c) 2024 Bayerische Motoren Werke Aktiengesellschaft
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

package org.eclipse.tractusx.edc.iam.dcp.sts;

import org.eclipse.edc.boot.system.injection.ObjectFactory;
import org.eclipse.edc.iam.decentralizedclaims.sts.remote.RemoteSecureTokenService;
import org.eclipse.edc.iam.decentralizedclaims.sts.remote.StsRemoteClientConfiguration;
import org.eclipse.edc.iam.oauth2.spi.client.Oauth2Client;
import org.eclipse.edc.iam.oauth2.spi.client.SharedSecretOauth2CredentialsRequest;
import org.eclipse.edc.junit.extensions.DependencyInjectionExtension;
import org.eclipse.edc.participantcontext.spi.config.ParticipantContextConfig;
import org.eclipse.edc.spi.iam.TokenRepresentation;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.Result;
import org.eclipse.edc.spi.security.Vault;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.spi.system.configuration.ConfigFactory;
import org.eclipse.tractusx.edc.iam.dcp.sts.div.DivSecureTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.tractusx.edc.iam.dcp.sts.RemoteTokenServiceClientExtension.DIV_URL;
import static org.eclipse.tractusx.edc.iam.dcp.sts.StsClientConfigurationExtension.CLIENT_ID;
import static org.eclipse.tractusx.edc.iam.dcp.sts.StsClientConfigurationExtension.CLIENT_SECRET_ALIAS;
import static org.eclipse.tractusx.edc.iam.dcp.sts.StsClientConfigurationExtension.TOKEN_URL;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(DependencyInjectionExtension.class)
public class RemoteTokenServiceClientExtensionTest {

    private static final String DIV_CONFIGURED_LOG = "DIV URL configured, will use DIV STS client";
    private static final String DIV_NOT_CONFIGURED_LOG = "DIV URL not configured, will use the standard EDC Remote STS client";

    private final Monitor monitor = mock();
    private final ParticipantContextConfig participantContextConfig = mock();
    private final Oauth2Client oauth2Client = mock();
    private final Vault vault = mock();

    @BeforeEach
    void setup(ServiceExtensionContext context) {
        context.registerService(Monitor.class, monitor);
        context.registerService(ParticipantContextConfig.class, participantContextConfig);
        context.registerService(Oauth2Client.class, oauth2Client);
        context.registerService(Vault.class, vault);
        context.registerService(StsRemoteClientConfiguration.class, new StsRemoteClientConfiguration("https://sts/token", "client-id", "secret-alias"));
    }

    @Test
    void initialize(ServiceExtensionContext context, ObjectFactory factory) {
        var configMap = Map.of(
                DIV_URL, "url"
        );
        var config = ConfigFactory.fromMap(configMap);
        when(context.getConfig()).thenReturn(config);

        var extension = factory.constructInstance(RemoteTokenServiceClientExtension.class);
        assertThat(extension.secureTokenService()).isInstanceOf(DivSecureTokenService.class);
        verify(monitor).info(DIV_CONFIGURED_LOG);
        verify(monitor, never()).info(DIV_NOT_CONFIGURED_LOG);
    }

    @Test
    void initialize_whenUrlIsMissing_fallsBackToRemoteSts(ServiceExtensionContext context, ObjectFactory f) {
        var configMap = new HashMap<String, String>();
        var config = ConfigFactory.fromMap(configMap);
        when(context.getConfig()).thenReturn(config);

        var extension = f.constructInstance(RemoteTokenServiceClientExtension.class);

        assertThat(extension.secureTokenService())
                .isInstanceOf(RemoteSecureTokenService.class);
        verify(monitor).info(DIV_NOT_CONFIGURED_LOG);
        verify(monitor, never()).info(DIV_CONFIGURED_LOG);
    }

    @ParameterizedTest
    @ValueSource(strings = { "", " ", "/" })
    void initialize_whenUrlIsBlank_fallsBackToRemoteSts(String divUrl, ServiceExtensionContext context, ObjectFactory f) {
        var config = ConfigFactory.fromMap(Map.of(DIV_URL, divUrl));
        when(context.getConfig()).thenReturn(config);

        var extension = f.constructInstance(RemoteTokenServiceClientExtension.class);

        assertThat(extension.secureTokenService())
                .isInstanceOf(RemoteSecureTokenService.class);
        verify(monitor).info(DIV_NOT_CONFIGURED_LOG);
        verify(monitor, never()).info(DIV_CONFIGURED_LOG);
    }

    @Test
    void remoteSts_shouldUseTheParticipantContextConfiguration(ServiceExtensionContext context, ObjectFactory f) {
        when(context.getConfig()).thenReturn(ConfigFactory.empty());
        when(participantContextConfig.getString(eq("participant-context-id"), anyString(), anyString())).thenAnswer(i -> switch (i.getArgument(1, String.class)) {
            case TOKEN_URL -> "https://participant-sts/token/";
            case CLIENT_ID -> "participant-client-id";
            case CLIENT_SECRET_ALIAS -> "participant-secret-alias";
            default -> i.getArgument(2);
        });
        when(vault.resolveSecret("participant-context-id", "participant-secret-alias")).thenReturn("secret");
        when(oauth2Client.requestToken(any())).thenReturn(Result.success(TokenRepresentation.Builder.newInstance().token("token").build()));

        var extension = f.constructInstance(RemoteTokenServiceClientExtension.class);
        var result = extension.secureTokenService().createToken("participant-context-id", Map.of(), null);

        assertThat(result.succeeded()).isTrue();
        verify(oauth2Client).requestToken(argThat(request -> request instanceof SharedSecretOauth2CredentialsRequest sharedSecret &&
                sharedSecret.getUrl().equals("https://participant-sts/token") &&
                sharedSecret.getClientId().equals("participant-client-id") &&
                sharedSecret.getClientSecret().equals("secret")));
    }

    @Test
    void remoteSts_shouldFallBackToTheRuntimeConfiguration(ServiceExtensionContext context, ObjectFactory f) {
        when(context.getConfig()).thenReturn(ConfigFactory.empty());
        when(participantContextConfig.getString(anyString(), anyString(), anyString())).thenAnswer(i -> i.getArgument(2));
        when(vault.resolveSecret("participant-context-id", "secret-alias")).thenReturn("secret");
        when(oauth2Client.requestToken(any())).thenReturn(Result.success(TokenRepresentation.Builder.newInstance().token("token").build()));

        var extension = f.constructInstance(RemoteTokenServiceClientExtension.class);
        var result = extension.secureTokenService().createToken("participant-context-id", Map.of(), null);

        assertThat(result.succeeded()).isTrue();
        verify(oauth2Client).requestToken(argThat(request -> request instanceof SharedSecretOauth2CredentialsRequest sharedSecret &&
                sharedSecret.getUrl().equals("https://sts/token") &&
                sharedSecret.getClientId().equals("client-id")));
    }
}
