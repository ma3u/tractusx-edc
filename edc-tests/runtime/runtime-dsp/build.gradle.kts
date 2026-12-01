/********************************************************************************
 * Copyright (c) 2025 Cofinity-X GmbH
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
}


dependencies {
    // The DSP TCK covers the control plane protocol only: the Postgres control plane without a data plane. Since EDC
    // 0.18 the tck-extension provides its own no-op DataFlowController; the legacy data plane signaling is left out so
    // that this controller is the only one. (runtime-postgresql also brings the Tractus-X data plane, which EDC 1.0
    // does not run inside the connector.)
    implementation(project(":edc-controlplane:edc-controlplane-postgresql-hashicorp-vault")) {
        exclude("org.eclipse.edc", "vault-hashicorp")
        exclude(module = "cx-dcp")
        exclude(module = "legacy-data-plane-signaling")
    }
    implementation(project(":edc-extensions:single-participant-vault"))
    runtimeOnly(libs.tck.extension)
    // provides the single participant context before the extensions that inject it (see the module)
    runtimeOnly(project(":edc-tests:runtime:participant-context-provider"))
}
