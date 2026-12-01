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

package org.eclipse.tractusx.edc.edr.index.sql.schema;

// Taken from Eclipse EDC 0.18.2 (org.eclipse.edc:edr-index-sql), which EDC 1.0 removed
// (eclipse-edc/Connector#5896). Tractus-X keeps the consumer EDR store until EDRs are served
// by the consumer's data plane.

import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.sql.translation.SqlOperatorTranslator;
import org.eclipse.edc.sql.translation.SqlQueryStatement;
import org.eclipse.tractusx.edc.edr.index.sql.schema.postgres.EndpointDataReferenceEntryMapping;

import static java.lang.String.format;

public class BaseSqlDialectStatements implements EndpointDataReferenceEntryStatements {

    protected final SqlOperatorTranslator operatorTranslator;

    public BaseSqlDialectStatements(SqlOperatorTranslator operatorTranslator) {
        this.operatorTranslator = operatorTranslator;
    }

    @Override
    public String getDeleteByIdTemplate() {
        return executeStatement().delete(getEdrEntryTable(), getTransferProcessIdColumn());
    }

    @Override
    public String getFindByTemplate() {
        return format("SELECT * FROM %s WHERE %s = ?", getEdrEntryTable(), getTransferProcessIdColumn());
    }

    @Override
    public String getInsertTemplate() {
        return executeStatement()
                .column(getTransferProcessIdColumn())
                .column(getAssetIdColumn())
                .column(getProviderIdColumn())
                .column(getAgreementIdColumn())
                .column(getContractNegotiationIdColumn())
                .column(getCreatedAtColumn())
                .column(getParticipantContextIdColumn())
                .insertInto(getEdrEntryTable());
    }

    @Override
    public String getCountTemplate() {
        return format("SELECT COUNT (%s) FROM %s WHERE %s = ?",
                getTransferProcessIdColumn(),
                getEdrEntryTable(),
                getTransferProcessIdColumn());
    }

    @Override
    public String getUpdateTemplate() {
        return executeStatement()
                .column(getTransferProcessIdColumn())
                .column(getAssetIdColumn())
                .column(getProviderIdColumn())
                .column(getAgreementIdColumn())
                .column(getContractNegotiationIdColumn())
                .column(getCreatedAtColumn())
                .update(getEdrEntryTable(), getTransferProcessIdColumn());

    }

    @Override
    public SqlQueryStatement createQuery(QuerySpec querySpec) {
        var select = format("SELECT * FROM %s", getEdrEntryTable());
        return new SqlQueryStatement(select, querySpec, new EndpointDataReferenceEntryMapping(this), operatorTranslator);
    }

}
