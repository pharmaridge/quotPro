// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.QuoteDraftingMode
import com.example.domain.model.QuoteExecutionMode
import com.example.domain.model.QuoteWorkCategory
import com.example.domain.model.StageEstimateDraft

enum class AutoGuideStep(
    val headline: String,
    val helperText: String
) {
    EXECUTION_MODE(
        headline = "Materials & Labor",
        helperText = "Choose whether you are quoting Materials + Labor or Labor only."
    ),
    WORK_CATEGORY(
        headline = "Fresh Work or Maintenance?",
        helperText = "Choose whether this is brand-new work or maintenance/repair."
    ),
    CLIENT_SITE(
        headline = "Client & Job Details",
        helperText = "Pick a saved client or type the client name and site address below."
    ),
    SPECS_AND_GRADE(
        headline = "Choose quality & materials",
        helperText = "Pick the market grade, brand, or approach for this job."
    ),
    MEASUREMENTS_AND_PHASES(
        headline = "Enter sizes & work stages",
        helperText = "Select the work phases and enter site measurements."
    ),
    FAULTS_AND_SCOPE(
        headline = "Pick repair jobs & parts",
        helperText = "Select the fault checks and repair tasks needed on site."
    ),
    CREW_SERVICES_TERMS(
        headline = "Workers, workmanship & terms",
        helperText = "Set workers, workmanship pay, transport fee, and payment note."
    ),
    REVIEW_AND_SAVE(
        headline = "Check price & save quotation",
        helperText = "Review totals, edit any item or stage, then save your quote."
    ),
    MANUAL_WORKMANSHIP(
        headline = "Workers & Workmanship",
        helperText = "Set workers on site and enter workmanship rows."
    ),
    MANUAL_MATERIALS(
        headline = "Materials & Supplies",
        helperText = "Add materials or pick saved market rates row by row."
    ),
    MANUAL_SERVICES(
        headline = "Site Services & Extras",
        helperText = "Add equipment hire, testing, supervision, or site visits."
    ),
    MANUAL_ADJUSTMENTS(
        headline = "Wastage & Deductions",
        helperText = "Add buffer allowances (+) or client discounts (-)."
    ),
    MANUAL_TRANSPORT_TERMS(
        headline = "Transport, Schedule & Terms",
        helperText = "Set delivery fee, stage days, and payment terms."
    ),
    MANUAL_REVIEW_SAVE(
        headline = "Review & Save Quotation",
        helperText = "Verify all subtotals before saving this quotation."
    )
}

fun autoGuideStepsFor(
    workCategory: QuoteWorkCategory,
    executionMode: QuoteExecutionMode,
    draftingMode: QuoteDraftingMode = QuoteDraftingMode.AUTO
): List<AutoGuideStep> {
    if (draftingMode == QuoteDraftingMode.MANUAL) {
        return listOf(
            AutoGuideStep.EXECUTION_MODE,
            AutoGuideStep.WORK_CATEGORY,
            AutoGuideStep.CLIENT_SITE,
            AutoGuideStep.MANUAL_WORKMANSHIP,
            AutoGuideStep.MANUAL_MATERIALS,
            AutoGuideStep.MANUAL_SERVICES,
            AutoGuideStep.MANUAL_ADJUSTMENTS,
            AutoGuideStep.MANUAL_TRANSPORT_TERMS,
            AutoGuideStep.MANUAL_REVIEW_SAVE
        )
    }
    val isMaintenance = workCategory == QuoteWorkCategory.MAINTENANCE ||
        executionMode == QuoteExecutionMode.MAINTENANCE
    return if (isMaintenance) {
        listOf(
            AutoGuideStep.EXECUTION_MODE,
            AutoGuideStep.WORK_CATEGORY,
            AutoGuideStep.CLIENT_SITE,
            AutoGuideStep.FAULTS_AND_SCOPE,
            AutoGuideStep.CREW_SERVICES_TERMS,
            AutoGuideStep.REVIEW_AND_SAVE
        )
    } else {
        listOf(
            AutoGuideStep.EXECUTION_MODE,
            AutoGuideStep.WORK_CATEGORY,
            AutoGuideStep.CLIENT_SITE,
            AutoGuideStep.SPECS_AND_GRADE,
            AutoGuideStep.MEASUREMENTS_AND_PHASES,
            AutoGuideStep.CREW_SERVICES_TERMS,
            AutoGuideStep.REVIEW_AND_SAVE
        )
    }
}

fun autoNextButtonLabel(steps: List<AutoGuideStep>, currentIndex: Int): String {
    val nextStep = steps.getOrNull(currentIndex + 1) ?: return "Save Quotation"
    return when (nextStep) {
        AutoGuideStep.EXECUTION_MODE -> "Next"
        AutoGuideStep.WORK_CATEGORY -> "Next: Work Type"
        AutoGuideStep.CLIENT_SITE -> "Next: Client Details"
        AutoGuideStep.SPECS_AND_GRADE -> "Next: Grade"
        AutoGuideStep.MEASUREMENTS_AND_PHASES -> "Next: Sizes"
        AutoGuideStep.FAULTS_AND_SCOPE -> "Next: Faults"
        AutoGuideStep.CREW_SERVICES_TERMS -> "Next: Workmanship"
        AutoGuideStep.REVIEW_AND_SAVE -> "Check Price"
        AutoGuideStep.MANUAL_WORKMANSHIP -> "Next: Workmanship"
        AutoGuideStep.MANUAL_MATERIALS -> "Next: Materials"
        AutoGuideStep.MANUAL_SERVICES -> "Next: Services"
        AutoGuideStep.MANUAL_ADJUSTMENTS -> "Next: Adjustments"
        AutoGuideStep.MANUAL_TRANSPORT_TERMS -> "Next: Terms"
        AutoGuideStep.MANUAL_REVIEW_SAVE -> "Review Quote"
    }
}

@Composable
fun EditDraftStageDialog(
    stage: StageEstimateDraft,
    onDismiss: () -> Unit,
    onSave: (stageName: String, durationDays: Int, milestonePercent: Int) -> Unit
) {
    var stageName by remember(stage.stageOrder) { mutableStateOf(stage.stageName) }
    var daysText by remember(stage.stageOrder) { mutableStateOf(stage.durationDays.toString()) }
    var milestoneText by remember(stage.stageOrder) { mutableStateOf(stage.milestonePercent.toString()) }
    var errMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Work Stage ${stage.stageOrder}") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                errMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                OutlinedTextField(
                    value = stageName,
                    onValueChange = { stageName = it; errMsg = null },
                    label = { Text("Stage Title *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("draft_stage_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = daysText,
                        onValueChange = { daysText = it.filter { ch -> ch.isDigit() }; errMsg = null },
                        label = { Text("Duration (Days) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("draft_stage_days_input")
                    )
                    OutlinedTextField(
                        value = milestoneText,
                        onValueChange = { milestoneText = it.filter { ch -> ch.isDigit() }; errMsg = null },
                        label = { Text("Milestone %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("draft_stage_milestone_input")
                    )
                }
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Updating days automatically recalculates finish dates across all following stages.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val days = daysText.toIntOrNull()
                    val milestone = milestoneText.toIntOrNull() ?: stage.milestonePercent
                    when {
                        stageName.isBlank() -> errMsg = "Stage title cannot be blank."
                        days == null || days < 1 -> errMsg = "Duration must be at least 1 day."
                        else -> onSave(stageName.trim(), days.coerceIn(1, 365), milestone.coerceIn(0, 100))
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_edit_draft_stage_btn")
            ) {
                Text("Update Stage")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Cancel")
            }
        }
    )
}
