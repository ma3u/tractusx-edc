/********************************************************************************
 * Copyright (c) 2022 Mercedes-Benz Tech Innovation GmbH
 * Copyright (c) 2021,2022 Contributors to the Eclipse Foundation
 * Copyright (c) 2026 Sopra Steria SE - https://www.soprasteria.de/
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
plugins {
    `java-library`
    id("application")
    alias(libs.plugins.shadow)
}

configurations.all {
    // target-node-directory-sql excluded because we provide our own file based target node directory implementation
    exclude(group = "org.eclipse.edc", module = "target-node-directory-sql")

    // no federated catalog in this runtime (see edc-controlplane-base): since EDC 1.0 the controlplane-feature-sql BOM
    // brings its SQL cache, whose table the connector migration does not create (V1_7_0 dropped it)
    exclude("org.eclipse.edc", "federated-catalog-api")
    exclude("org.eclipse.edc", "federated-catalog-spi")
    exclude("org.eclipse.edc", "catalog-crawler-core")
    exclude("org.eclipse.edc", "federated-catalog-cache-sql")
}

dependencies {
    implementation(project(":edc-controlplane:edc-controlplane-base"))
    // PostgresqlHashicorpVaultFeatures selects the SQL stores and the HashiCorp Vault (EDC 1.0 features)
    implementation(libs.edc.spi.core)

    runtimeOnly(libs.edc.bom.controlplane.feature.sql)

    implementation(project(":edc-extensions:agreements:retirement-evaluation-store-sql"))
    implementation(project(":edc-extensions:agreements-bpns:bpns-evaluation-store-sql"))
    implementation(project(":edc-extensions:bpn-validation:business-partner-store-sql"))
    implementation(project(":edc-extensions:edr:edr-index-lock-sql"))
    implementation(project(":edc-extensions:migrations:connector-migration"))

    runtimeOnly(libs.edc.vault.hashicorp)
}

tasks.shadowJar {
    mergeServiceFiles()
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
    archiveFileName.set("${project.name}.jar")
    transform(com.github.jengelman.gradle.plugins.shadow.transformers.Log4j2PluginsCacheFileTransformer())
}

application {
    mainClass.set("org.eclipse.edc.boot.system.runtime.BaseRuntime")
}
