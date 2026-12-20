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
import org.eclipse.edc.spi.system.configuration.Config;
import org.eclipse.edc.spi.system.configuration.ConfigFactory;

import java.util.Map;

/**
 * Selects the features this runtime is built for: the SQL stores ({@value #PERSISTENCE_KEY}={@value #PERSISTENCE})
 * and the HashiCorp Vault ({@value #VAULT_KEY}={@value #VAULT}).
 * <p>
 * Since EDC 1.0, the SQL and HashiCorp Vault extensions are only loaded when their feature is selected. Without the
 * selection, upstream stores fall back to memory, while the Tractus-X SQL stores of this runtime fail the start-up
 * because there is no {@code QueryExecutor}. The configuration of extensions is merged before environment variables
 * and system properties, so both still override these values.
 */
public class PostgresqlHashicorpVaultFeatures implements ConfigurationExtension {

    public static final String NAME = "Features of the PostgreSQL and HashiCorp Vault runtime";
    public static final String PERSISTENCE_KEY = "edc.feature.persistence";
    public static final String PERSISTENCE = "postgres";
    public static final String VAULT_KEY = "edc.feature.vault";
    public static final String VAULT = "hashicorp";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public Config getConfig() {
        return ConfigFactory.fromMap(Map.of(PERSISTENCE_KEY, PERSISTENCE, VAULT_KEY, VAULT));
    }
}
