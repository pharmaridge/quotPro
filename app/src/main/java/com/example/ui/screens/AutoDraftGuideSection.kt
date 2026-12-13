// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.QuoteDraftingMode
import com.example.domain.model.QuoteExecutionMode
import com.example.domain.model.QuoteWorkCategory
import com.example.domain.model.StageEstimateDraft
import com.example.domain.model.TradeType
import com.example.ui.components.StatusPill

enum class AutoGuideStep(
    val headline: String,
    val helperText: String
) {
    CLIENT_SITE(
        headline = "Who is this quote for?",
        helperText = "Pick a saved client or type the client name and site address below."
    ),
    SPECS_AND_GRADE(
        headline = "Choose quality & materials",
        helperText = "Pick the market grade, brand, or approach for this job."
    ),
    MEASUREMENTS_AND_PHASES(
        headline = "Enter sizes & work stages",
        helperText = "Select the building phases and enter site measurements."
    ),
    FAULTS_AND_SCOPE(
        headline = "Pick repair jobs & parts",
        helperText = "Select the fault checks and repair tasks needed on site."
    ),
    CREW_SERVICES_TERMS(
        headline = "Crew, transport & payment terms",
        helperText = "Set workers, workmanship pay, transport fee, and payment note."
    ),
    REVIEW_AND_SAVE(
        headline = "Check price & save quotation",
        helperText = "Review totals, edit any item or stage, then save your quote."
    )
}

fun autoGuideStepsFor(
    workCategory: QuoteWorkCategory,
    executionMode: QuoteExecutionMode
): List<AutoGuideStep> {
    val isMaintenance = workCategory == QuoteWorkCategory.MAINTENANCE ||
        executionMode == QuoteExecutionMode.MAINTENANCE
    return if (isMaintenance) {
        listOf(
            AutoGuideStep.CLIENT_SITE,
            AutoGuideStep.FAULTS_AND_SCOPE,
            AutoGuideStep.CREW_SERVICES_TERMS,
            AutoGuideStep.REVIEW_AND_SAVE
        )
    } else {
        listOf(
            AutoGuideStep.CLIENT_SITE,
            AutoGuideStep.SPECS_AND_GRADE,
            AutoGuideStep.MEASUREMENTS_AND_PHASES,
            AutoGuideStep.CREW_SERVICES_TERMS,
            AutoGuideStep.REVIEW_AND_SAVE
        )
    }
}

fun autoStepChipLabel(step: AutoGuideStep, index: Int): String = when (step) {
    AutoGuideStep.CLIENT_SITE -> "${index + 1}. Client"
    AutoGuideStep.SPECS_AND_GRADE -> "${index + 1}. Grade"
    AutoGuideStep.MEASUREMENTS_AND_PHASES -> "${index + 1}. Sizes"
    AutoGuideStep.FAULTS_AND_SCOPE -> "${index + 1}. Faults"
    AutoGuideStep.CREW_SERVICES_TERMS -> "${index + 1}. Crew & Terms"
    AutoGuideStep.REVIEW_AND_SAVE -> "${index + 1}. Save"
}

fun autoNextButtonLabel(steps: List<AutoGuideStep>, currentIndex: Int): String {
    val nextStep = steps.getOrNull(currentIndex + 1) ?: return "Save Quotation"
    return when (nextStep) {
        AutoGuideStep.SPECS_AND_GRADE -> "Next: Grade"
        AutoGuideStep.MEASUREMENTS_AND_PHASES -> "Next: Sizes"
        AutoGuideStep.FAULTS_AND_SCOPE -> "Next: Faults"
        AutoGuideStep.CREW_SERVICES_TERMS -> "Next: Crew & Terms"
        AutoGuideStep.REVIEW_AND_SAVE -> "Check Price"
        AutoGuideStep.CLIENT_SITE -> "Next"
    }
}

fun autoStepTag(step: AutoGuideStep, index: Int, lastIndex: Int): String = when {
    index == 0 -> "builder_step_0"
    index == lastIndex -> "builder_step_2"
    step == AutoGuideStep.SPECS_AND_GRADE || step == AutoGuideStep.FAULTS_AND_SCOPE -> "builder_step_1"
    else -> "builder_step_${step.name.lowercase()}"
}

@Composable
fun CompactQuoteModeBar(
    selectedTrade: TradeType,
    executionMode: QuoteExecutionMode,
    workCategory: QuoteWorkCategory,
    draftingMode: QuoteDraftingMode,
    canCopyAutoItems: Boolean,
    onOpenQuickGuide: () -> Unit,
    onSelectMode: (QuoteDraftingMode) -> Unit,
    onCopyAutoToManual: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "${selectedTrade.shortTitle} • ${executionMode.shortLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${workCategory.shortLabel} • ${draftingMode.shortLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onOpenQuickGuide,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reopen_quick_guide_btn")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Change Trade", maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = draftingMode == QuoteDraftingMode.AUTO,
                    onClick = { onSelectMode(QuoteDraftingMode.AUTO) },
                    leadingIcon = {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Auto Calculate", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("draft_mode_auto")
                )
                FilterChip(
                    selected = draftingMode == QuoteDraftingMode.MANUAL,
                    onClick = { onSelectMode(QuoteDraftingMode.MANUAL) },
                    leadingIcon = {
                        Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Manual Input", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("draft_mode_manual")
                )
            }

            if (canCopyAutoItems) {
                TextButton(
                    onClick = onCopyAutoToManual,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("copy_auto_to_manual_btn")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Auto BOQ rows into Manual Input")
                }
            }
        }
    }
}

@Composable
fun AutoGuideProgressCard(
    steps: List<AutoGuideStep>,
    currentIndex: Int,
    clientMissing: Boolean,
    onSelectIndex: (Int) -> Unit
) {
    val safeIndex = currentIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
    val activeStep = steps[safeIndex]
    val progressFraction = if (steps.isNotEmpty()) (safeIndex + 1).toFloat() / steps.size.toFloat() else 1f

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Auto Quote Guide",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusPill(
                    text = "Step ${safeIndex + 1} of ${steps.size}",
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = activeStep.headline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = activeStep.helperText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(steps) { idx, step ->
                    val selected = idx == safeIndex
                    val completed = idx < safeIndex && !(step == AutoGuideStep.CLIENT_SITE && clientMissing)
                    val chipText = if (step == AutoGuideStep.CLIENT_SITE && clientMissing) {
                        "${idx + 1}. Client *"
                    } else {
                        autoStepChipLabel(step, idx)
                    }
                    val containerColor = when {
                        selected -> MaterialTheme.colorScheme.primary
                        completed -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val textColor = when {
                        selected -> MaterialTheme.colorScheme.onPrimary
                        completed -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = containerColor,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectIndex(idx) }
                            .testTag(autoStepTag(step, idx, steps.lastIndex))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            if (completed) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = textColor,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = chipText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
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
