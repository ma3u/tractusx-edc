/********************************************************************************
 * Copyright (c) 2024 Bayerische Motoren Werke Aktiengesellschaft (BMW AG)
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
    `maven-publish`
    id(libs.plugins.swagger.get().pluginId)
}

// EDC 1.0 removed the Management API v3 and retires contract agreements natively (eclipse-edc/Connector#6068,
// #6085): POST /v4/contractagreements/{id}/retire and /unretire, or the same below
// /v5/participants/{participantContextId}/contractagreements. The Tractus-X /v3/contractagreements/retirements API
// is therefore not carried over and this module has no code left.
