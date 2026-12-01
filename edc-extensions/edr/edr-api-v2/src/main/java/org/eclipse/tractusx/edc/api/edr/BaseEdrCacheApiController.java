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

package org.eclipse.tractusx.edc.api.edr;

import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.ws.rs.core.SecurityContext;
import org.eclipse.edc.api.auth.spi.AuthorizationService;
import org.eclipse.edc.api.model.IdResponse;
import org.eclipse.edc.connector.controlplane.contract.spi.types.negotiation.ContractNegotiation;
import org.eclipse.edc.connector.controlplane.contract.spi.types.negotiation.ContractRequest;
import org.eclipse.edc.connector.controlplane.services.spi.contractnegotiation.ContractNegotiationService;
import org.eclipse.edc.controlplane.CallbackAddress;
import org.eclipse.edc.participantcontext.spi.service.ParticipantContextService;
import org.eclipse.edc.participantcontext.spi.types.ParticipantContext;
import org.eclipse.edc.protocol.spi.DataspaceProfileContext;
import org.eclipse.edc.spi.EdcException;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.result.Result;
import org.eclipse.edc.spi.result.ServiceResult;
import org.eclipse.edc.transform.spi.TypeTransformerRegistry;
import org.eclipse.edc.web.spi.exception.InvalidRequestException;
import org.eclipse.edc.web.spi.exception.ObjectNotFoundException;
import org.eclipse.edc.web.spi.exception.ValidationFailureException;
import org.eclipse.tractusx.edc.edr.spi.service.EdrService;
import org.eclipse.tractusx.edc.edr.spi.store.EndpointDataReferenceStore;
import org.eclipse.tractusx.edc.edr.spi.types.EndpointDataReferenceEntry;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static jakarta.json.stream.JsonCollectors.toJsonArray;
import static org.eclipse.edc.participantcontext.spi.types.ParticipantResource.filterByParticipantContextId;
import static org.eclipse.edc.validator.spi.Violation.violation;
import static org.eclipse.edc.web.spi.exception.ServiceResultHandler.exceptionMapper;
import static org.eclipse.tractusx.edc.edr.spi.types.RefreshMode.AUTO_REFRESH;
import static org.eclipse.tractusx.edc.edr.spi.types.RefreshMode.FORCE_REFRESH;
import static org.eclipse.tractusx.edc.edr.spi.types.RefreshMode.NO_REFRESH;

/**
 * EDR API operations, scoped to a participant context: EDR entries are only visible to the participant context that owns
 * the transfer process. If an {@link AuthorizationService} is given (Management API v5), every operation is also authorized
 * against the participant context of the caller.
 */
public class BaseEdrCacheApiController {

    public static final String LOCAL_ADAPTER_URI = "local://adapter";
    public static final Set<String> LOCAL_EVENTS = Set.of("contract.negotiation", "transfer.process");
    public static final CallbackAddress LOCAL_CALLBACK = CallbackAddress.Builder.newInstance()
            .transactional(true)
            .uri(LOCAL_ADAPTER_URI)
            .events(LOCAL_EVENTS)
            .build();
    protected final Monitor monitor;
    private final EndpointDataReferenceStore edrStore;
    private final TypeTransformerRegistry transformerRegistry;
    private final EdrService edrService;
    private final ContractNegotiationService contractNegotiationService;
    private final ParticipantContextService participantContextService;
    private final AuthorizationService authorizationService;
    private final ProfileResolver profileResolver;

    public BaseEdrCacheApiController(EndpointDataReferenceStore edrStore,
                                     TypeTransformerRegistry transformerRegistry,
                                     Monitor monitor,
                                     EdrService edrService,
                                     ContractNegotiationService contractNegotiationService,
                                     ParticipantContextService participantContextService,
                                     AuthorizationService authorizationService,
                                     ProfileResolver profileResolver) {
        this.edrStore = edrStore;
        this.transformerRegistry = transformerRegistry;
        this.monitor = monitor.withPrefix(getClass().getSimpleName());
        this.edrService = edrService;
        this.contractNegotiationService = contractNegotiationService;
        this.participantContextService = participantContextService;
        this.authorizationService = authorizationService;
        this.profileResolver = profileResolver;
    }

    public JsonObject initiateEdrNegotiation(String participantContextId, JsonObject requestObject, SecurityContext securityContext) {
        authorizeParticipantContext(participantContextId, securityContext);

        var contractRequest = transformerRegistry.transform(requestObject, ContractRequest.class)
                .orElseThrow(InvalidRequestException::new);

        var participantContext = participantContextService.getParticipantContext(participantContextId)
                .orElseThrow(exceptionMapper(ParticipantContext.class, participantContextId));

        checkProfile(participantContextId, contractRequest.getProfile());

        return contractNegotiationService.initiateNegotiation(participantContext, enrichContractRequest(contractRequest))
                .map(cn -> IdResponse.Builder.newInstance().id(cn.getId()).createdAt(cn.getCreatedAt()).build())
                .compose(idResponse -> ServiceResult.from(transformerRegistry.transform(idResponse, JsonObject.class)))
                .orElseThrow(exceptionMapper(ContractNegotiation.class, null));
    }

    public JsonArray requestEdrEntries(String participantContextId, JsonObject querySpecJson, SecurityContext securityContext) {
        authorizeParticipantContext(participantContextId, securityContext);

        QuerySpec querySpec;
        if (querySpecJson == null) {
            querySpec = QuerySpec.Builder.newInstance().build();
        } else {
            querySpec = transformerRegistry.transform(querySpecJson, QuerySpec.class)
                    .orElseThrow(InvalidRequestException::new);
        }

        var query = querySpec.toBuilder()
                .filter(filterByParticipantContextId(participantContextId))
                .build();

        return edrStore.query(query)
                .flatMap(ServiceResult::from)
                .orElseThrow(exceptionMapper(QuerySpec.class, null)).stream()
                .map(it -> transformerRegistry.transform(it, JsonObject.class))
                .peek(r -> r.onFailure(f -> monitor.warning(f.getFailureDetail())))
                .filter(Result::succeeded)
                .map(Result::getContent)
                .collect(toJsonArray());
    }

    public JsonObject getEdrEntryDataAddress(String participantContextId, String transferProcessId, boolean autoRefresh, SecurityContext securityContext) {
        authorizeEdrEntry(participantContextId, transferProcessId, securityContext);

        var mode = autoRefresh ? AUTO_REFRESH : NO_REFRESH;
        var dataAddress = edrService.resolveByTransferProcess(transferProcessId, mode)
                .orElseThrow(exceptionMapper(EndpointDataReferenceEntry.class, transferProcessId));

        return transformerRegistry.transform(dataAddress, JsonObject.class)
                .orElseThrow(f -> new EdcException(f.getFailureDetail()));
    }

    public void removeEdrEntry(String participantContextId, String transferProcessId, SecurityContext securityContext) {
        authorizeEdrEntry(participantContextId, transferProcessId, securityContext);

        edrStore.delete(transferProcessId)
                .flatMap(ServiceResult::from)
                .orElseThrow(exceptionMapper(EndpointDataReferenceEntry.class, transferProcessId));
    }

    public JsonObject refreshEdr(String participantContextId, String transferProcessId, SecurityContext securityContext) {
        authorizeEdrEntry(participantContextId, transferProcessId, securityContext);

        var updatedEdr = edrService.resolveByTransferProcess(transferProcessId, FORCE_REFRESH)
                .orElseThrow(exceptionMapper(EndpointDataReferenceEntry.class, transferProcessId));

        return transformerRegistry.transform(updatedEdr, JsonObject.class)
                .orElseThrow(f -> new EdcException(f.getFailureDetail()));
    }

    // without an AuthorizationService (single participant runtime, Management API v4) the management API authentication
    // is the only check, the participant context is the runtime's own one
    private void authorizeParticipantContext(String participantContextId, SecurityContext securityContext) {
        if (authorizationService == null) {
            return;
        }
        authorizationService.authorize(securityContext, participantContextId, participantContextId, ParticipantContext.class)
                .orElseThrow(exceptionMapper(ParticipantContext.class, participantContextId));
    }

    private void authorizeEdrEntry(String participantContextId, String transferProcessId, SecurityContext securityContext) {
        if (authorizationService == null) {
            var entry = edrStore.findById(transferProcessId);
            if (entry == null || !participantContextId.equals(entry.getParticipantContextId())) {
                throw new ObjectNotFoundException(EndpointDataReferenceEntry.class, transferProcessId);
            }
            return;
        }
        authorizationService.authorize(securityContext, participantContextId, transferProcessId, EndpointDataReferenceEntry.class)
                .orElseThrow(exceptionMapper(EndpointDataReferenceEntry.class, transferProcessId));
    }

    private void checkProfile(String participantContextId, String profileId) {
        var profile = profileResolver.resolve(participantContextId, profileId);
        if (profile == null) {
            throw new ValidationFailureException(List.of(violation("No profile '%s' for participant '%s'".formatted(profileId, participantContextId), null)));
        }
    }

    private ContractRequest enrichContractRequest(ContractRequest request) {
        var callbacks = Stream.concat(request.getCallbackAddresses().stream(), Stream.of(LOCAL_CALLBACK)).collect(Collectors.toList());

        return ContractRequest.Builder.newInstance()
                .counterPartyAddress(request.getCounterPartyAddress())
                .contractOffer(request.getContractOffer())
                // in EDC 1.0 protocol and profile are the same property of the request
                .protocol(request.getProtocol())
                .callbackAddresses(callbacks).build();
    }

    /**
     * Resolves the dataspace profile a contract request names for a participant context, {@code null} if it has none.
     */
    @FunctionalInterface
    public interface ProfileResolver {
        DataspaceProfileContext resolve(String participantContextId, String profileId);
    }
}
