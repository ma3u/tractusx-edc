/*
 * Copyright (c) 2024 Bayerische Motoren Werke Aktiengesellschaft (BMW AG)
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

package org.eclipse.tractusx.edc.api.edr.v5;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.ws.rs.core.SecurityContext;
import org.eclipse.edc.api.management.schema.ManagementApiJsonSchema;
import org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry;

import static org.eclipse.edc.jsonld.spi.JsonLdKeywords.ID;
import static org.eclipse.edc.jsonld.spi.JsonLdKeywords.TYPE;

@OpenAPIDefinition(info = @Info(version = "v5"))
@Tag(name = "Control Plane EDR Api v5")
public interface EdrCacheApiV5 {

    @Operation(description = "Initiates an EDR negotiation by handling a contract negotiation first and then a transfer process for a given offer and with the given counter part. Please note that successfully invoking this endpoint " +
            "only means that the negotiation was initiated.",
            parameters = { @Parameter(name = "participantContextId", description = "The ID of the participant context", required = true) },
            requestBody = @RequestBody(content = @Content(schema = @Schema(ref = ManagementApiJsonSchema.V4.CONTRACT_REQUEST))),
            responses = {
                    @ApiResponse(responseCode = "200", description = "The negotiation was successfully initiated.",
                            content = @Content(schema = @Schema(ref = ManagementApiJsonSchema.V4.ID_RESPONSE))),
                    @ApiResponse(responseCode = "400", description = "Request body was malformed",
                            content = @Content(array = @ArraySchema(schema = @Schema(ref = ManagementApiJsonSchema.V4.API_ERROR)))),
            })
    JsonObject initiateEdrNegotiationV5(String participantContextId, JsonObject dto, SecurityContext securityContext);

    @Operation(description = "Request all Edr entries of the participant context according to a particular query",
            parameters = { @Parameter(name = "participantContextId", description = "The ID of the participant context", required = true) },
            requestBody = @RequestBody(content = @Content(schema = @Schema(ref = ManagementApiJsonSchema.V4.QUERY_SPEC))),
            responses = {
                    @ApiResponse(responseCode = "200", description = "The edr entries matching the query",
                            content = @Content(array = @ArraySchema(schema = @Schema(implementation = EndpointDataReferenceEntrySchema.class)))),
                    @ApiResponse(responseCode = "400", description = "Request body was malformed",
                            content = @Content(array = @ArraySchema(schema = @Schema(ref = ManagementApiJsonSchema.V4.API_ERROR))))
            })
    JsonArray requestEdrEntriesV5(String participantContextId, JsonObject querySpecJson, SecurityContext securityContext);

    @Operation(description = "Gets the EDR data address with the given transfer process ID",
            parameters = {
                    @Parameter(name = "participantContextId", description = "The ID of the participant context", required = true),
                    @Parameter(name = "transferProcessId", description = "The ID of the transferprocess for which the EDR should be fetched", required = true),
                    @Parameter(name = "auto_refresh", description = "Whether the access token that is stored on the EDR should be checked for expiry, and renewed if necessary. Default is true.")
            },
            responses = {
                    @ApiResponse(responseCode = "200", description = "The data address",
                            content = @Content(schema = @Schema(type = "object"))),
                    @ApiResponse(responseCode = "400", description = "Request was malformed, e.g. id was null",
                            content = @Content(array = @ArraySchema(schema = @Schema(ref = ManagementApiJsonSchema.V4.API_ERROR)))),
                    @ApiResponse(responseCode = "404", description = "An EDR data address with the given transfer process ID does not exist",
                            content = @Content(array = @ArraySchema(schema = @Schema(ref = ManagementApiJsonSchema.V4.API_ERROR))))
            }
    )
    JsonObject getEdrEntryDataAddressV5(String participantContextId, String transferProcessId, boolean autoRefresh, SecurityContext securityContext);

    @Operation(description = "Removes an EDR entry given the transfer process ID",
            parameters = {
                    @Parameter(name = "participantContextId", description = "The ID of the participant context", required = true),
                    @Parameter(name = "transferProcessId", description = "The ID of the transferprocess of the EDR entry", required = true)
            },
            responses = {
                    @ApiResponse(responseCode = "204", description = "EDR entry was deleted successfully"),
                    @ApiResponse(responseCode = "400", description = "Request was malformed, e.g. id was null",
                            content = @Content(array = @ArraySchema(schema = @Schema(ref = ManagementApiJsonSchema.V4.API_ERROR)))),
                    @ApiResponse(responseCode = "404", description = "An EDR entry with the given ID does not exist",
                            content = @Content(array = @ArraySchema(schema = @Schema(ref = ManagementApiJsonSchema.V4.API_ERROR))))
            })
    void removeEdrEntryV5(String participantContextId, String transferProcessId, SecurityContext securityContext);

    @Operation(description = "Refreshes and returns the EDR data address with the given transfer process ID",
            parameters = {
                    @Parameter(name = "participantContextId", description = "The ID of the participant context", required = true),
                    @Parameter(name = "transferProcessId", description = "The ID of the transferprocess for which the EDR should be fetched", required = true),
            },
            responses = {
                    @ApiResponse(responseCode = "200", description = "The data address",
                            content = @Content(schema = @Schema(type = "object"))),
                    @ApiResponse(responseCode = "400", description = "Request was malformed, e.g. id was null",
                            content = @Content(array = @ArraySchema(schema = @Schema(ref = ManagementApiJsonSchema.V4.API_ERROR)))),
                    @ApiResponse(responseCode = "404", description = "An EDR data address with the given transfer process ID does not exist",
                            content = @Content(array = @ArraySchema(schema = @Schema(ref = ManagementApiJsonSchema.V4.API_ERROR))))
            }
    )
    JsonObject refreshEdrV5(String participantContextId, String transferProcessId, SecurityContext securityContext);


    @ArraySchema()
    @Schema(name = "EndpointDataReferenceEntry", example = EndpointDataReferenceEntrySchema.EDR_ENTRY_OUTPUT_EXAMPLE)
    record EndpointDataReferenceEntrySchema(
            @Schema(name = ID)
            String id,
            @Schema(name = TYPE, example = EndpointDataReferenceEntry.EDR_ENTRY_TYPE)
            String type
    ) {
        public static final String EDR_ENTRY_OUTPUT_EXAMPLE = """
                {
                    "@context": [ "https://w3id.org/edc/connector/management/v2" ],
                    "@id": "transfer-process-id",
                    "@type": "EndpointDataReferenceEntry",
                    "transferProcessId": "transfer-process-id",
                    "agreementId": "agreement-id",
                    "contractNegotiationId": "contract-negotiation-id",
                    "assetId": "asset-id",
                    "providerId": "provider-id",
                    "createdAt": 1688465655
                }
                """;
    }
}
