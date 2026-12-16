// Copyright 2026, AsteriskBOX contributors
// SPDX-License-Identifier: GPL-3.0

package features.outbound

import features.outbound.model.ImportedSingBoxOutbound
import features.outbound.model.OutboundImportFormat
import features.outbound.usecase.importer.OutboundImportPipeline
import features.outbound.usecase.importer.SingBoxOutboundConfigFormatter

internal data class OutboundImportResult(
    val format: OutboundImportFormat,
    val outbounds: List<ImportedSingBoxOutbound>,
)

/** Host-test entry point; the native libbox formatter is not available on the JVM. */
internal suspend fun OutboundImportPipeline.parse(content: String): OutboundImportResult {
    val outcome = parseOutcome(content, SingBoxOutboundConfigFormatter { outbound -> outbound })
    require(outcome.accepted.isNotEmpty()) {
        outcome.issues.firstOrNull()?.message ?: "No supported proxy outbounds found"
    }
    return OutboundImportResult(outcome.format as OutboundImportFormat, outcome.accepted)
}
