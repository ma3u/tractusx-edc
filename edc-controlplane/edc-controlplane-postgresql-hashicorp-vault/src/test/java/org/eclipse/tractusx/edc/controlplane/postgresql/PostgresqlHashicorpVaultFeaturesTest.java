/*
 * Copyright (c) 2026 Sopra Steria SE - https://www.soprasteria.de/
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

package org.eclipse.tractusx.edc.controlplane.postgresql;

import org.eclipse.edc.spi.system.ConfigurationExtension;
import org.eclipse.edc.spi.system.configuration.ConfigFactory;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.ServiceLoader;

import static org.assertj.core.api.Assertions.assertThat;

class PostgresqlHashicorpVaultFeaturesTest {

    @Test
    void selectsSqlStoresAndHashicorpVault() {
        var config = new PostgresqlHashicorpVaultFeatures().getConfig();

        assertThat(config.getString("edc.feature.persistence")).isEqualTo("postgres");
        assertThat(config.getString("edc.feature.vault")).isEqualTo("hashicorp");
    }

    @Test
    void environmentAndSystemPropertiesOverrideTheDefaults() {
        // the runtime merges the configuration of extensions first, then environment variables and system properties
        var overrides = ConfigFactory.fromMap(Map.of("edc.feature.vault", "other"));

        var config = new PostgresqlHashicorpVaultFeatures().getConfig().merge(overrides);

        assertThat(config.getString("edc.feature.vault")).isEqualTo("other");
        assertThat(config.getString("edc.feature.persistence")).isEqualTo("postgres");
    }

    @Test
    void isRegisteredAsConfigurationExtension() {
        assertThat(ServiceLoader.load(ConfigurationExtension.class).stream().map(ServiceLoader.Provider::type))
                .contains(PostgresqlHashicorpVaultFeatures.class);
    }
}
