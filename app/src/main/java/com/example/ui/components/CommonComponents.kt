// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.Domain
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Fence
import androidx.compose.material.icons.outlined.FormatPaint
import androidx.compose.material.icons.outlined.Foundation
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Hardware
import androidx.compose.material.icons.outlined.HouseSiding
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Plumbing
import androidx.compose.material.icons.outlined.Shower
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppThemeMode
import com.example.domain.model.DimensionUnit
import com.example.domain.model.TradeType
import com.example.ui.theme.*
import com.example.util.Formatters
import com.example.util.PageSlice
import java.util.Locale

@Composable
fun DimensionFieldWithUnit(
    label: String,
    value: Double,
    unit: DimensionUnit,
    onValueChange: (Double) -> Unit,
    onUnitChange: (DimensionUnit) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "dim"
) {
    var isFocused by remember { mutableStateOf(false) }
    var textValue by remember {
        mutableStateOf(
            if (value == 0.0) "" else if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
        )
    }
    LaunchedEffect(value, isFocused) {
        if (!isFocused) {
            textValue = if (value == 0.0) "" else if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
        }
    }
    var unitMenuOpen by remember { mutableStateOf(false) }
    val meters = unit.toMeters(value)

    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = textValue,
                onValueChange = { raw ->
                    textValue = raw
                    raw.toDoubleOrNull()?.let { parsed ->
                        if (parsed >= 0.0) onValueChange(parsed)
                    } ?: run {
                        if (raw.isEmpty()) onValueChange(0.0)
                    }
                },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { isFocused = it.isFocused }
                    .testTag("${testTagPrefix}_input")
            )

            Box {
                OutlinedButton(
                    onClick = { unitMenuOpen = true },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_unit_btn")
                ) {
                    Text(
                        text = unit.shortLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Select dimension unit"
                    )
                }

                DropdownMenu(
                    expanded = unitMenuOpen,
                    onDismissRequest = { unitMenuOpen = false }
                ) {
                    DimensionUnit.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text("${option.shortLabel} (${option.label})") },
                            onClick = {
                                onUnitChange(option)
                                unitMenuOpen = false
                            }
                        )
                    }
                }
            }
        }
        Text(
            text = "Metric: ${String.format(Locale.US, "%.2f", meters)} m (${String.format(Locale.US, "%.0f", meters * 1000)} mm)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
        )
    }
}

@Composable
fun TradeAccentColor(tradeType: TradeType): Color {
    val isDark = LocalDarkTheme.current
    return when (tradeType) {
        TradeType.ALUMINUM -> if (isDark) TradeAluminumDark else TradeAluminumColor
        TradeType.WELDING -> if (isDark) TradeWeldingDark else TradeWeldingColor
        TradeType.BLOCKWORK -> if (isDark) TradeBlockworkDark else TradeBlockworkColor
        TradeType.IRON_BENDING -> if (isDark) TradeIronBendingDark else TradeIronBendingColor
        TradeType.ROOFING_WOOD -> if (isDark) TradeRoofingDark else TradeRoofingColor
        TradeType.EXCAVATION_CONCRETE -> if (isDark) TradeExcavationDark else TradeExcavationColor
        TradeType.PLASTERING -> if (isDark) TradePlasteringDark else TradePlasteringColor
        TradeType.PAINTING -> if (isDark) TradePaintingDark else TradePaintingColor
        TradeType.CABINETRY_JOINERY -> if (isDark) TradeCabinetryDark else TradeCabinetryColor
        TradeType.GLASS_CUBICLES -> if (isDark) TradeGlassDark else TradeGlassColor
        TradeType.ELECTRICAL -> if (isDark) TradeElectricalDark else TradeElectricalColor
        TradeType.PLUMBING -> if (isDark) TradePlumbingDark else TradePlumbingColor
        TradeType.BOREHOLE_WATER -> if (isDark) TradeBoreholeDark else TradeBoreholeColor
        TradeType.SOLAR -> if (isDark) TradeSolarDark else TradeSolarColor
        TradeType.TILING -> if (isDark) TradeTilingDark else TradeTilingColor
        TradeType.POP -> if (isDark) TradePopDark else TradePopColor
        TradeType.INTERLOCK -> if (isDark) TradeInterlockDark else TradeInterlockColor
        TradeType.LANDSCAPING -> if (isDark) TradeLandscapingDark else TradeLandscapingColor
        TradeType.HVAC_AC -> if (isDark) TradeHvacDark else TradeHvacColor
        TradeType.SECURITY_CCTV -> if (isDark) TradeSecurityDark else TradeSecurityColor
        TradeType.SMART_ACCESS -> if (isDark) TradeSmartAccessDark else TradeSmartAccessColor
        TradeType.SCAFFOLD_RENTAL -> if (isDark) TradeScaffoldDark else TradeScaffoldColor
        TradeType.ARCHITECTURE -> if (isDark) TradeArchitectureDark else TradeArchitectureColor
        TradeType.SITE_ENGINEERING -> if (isDark) TradeSiteEngineeringDark else TradeSiteEngineeringColor
        TradeType.SURVEY_GEOTECH -> if (isDark) TradeSurveyGeotechDark else TradeSurveyGeotechColor
    }
}

fun tradeIconFor(tradeType: TradeType): ImageVector = when (tradeType) {
    TradeType.ALUMINUM -> Icons.Outlined.Construction
    TradeType.WELDING -> Icons.Outlined.Fence
    TradeType.BLOCKWORK -> Icons.Outlined.Domain
    TradeType.IRON_BENDING -> Icons.Outlined.Hardware
    TradeType.ROOFING_WOOD -> Icons.Outlined.HouseSiding
    TradeType.EXCAVATION_CONCRETE -> Icons.Outlined.Engineering
    TradeType.PLASTERING -> Icons.Outlined.Brush
    TradeType.PAINTING -> Icons.Outlined.FormatPaint
    TradeType.CABINETRY_JOINERY -> Icons.Outlined.Kitchen
    TradeType.GLASS_CUBICLES -> Icons.Outlined.Shower
    TradeType.ELECTRICAL -> Icons.Outlined.Bolt
    TradeType.PLUMBING -> Icons.Outlined.Plumbing
    TradeType.BOREHOLE_WATER -> Icons.Outlined.WaterDrop
    TradeType.SOLAR -> Icons.Outlined.WbSunny
    TradeType.TILING -> Icons.Outlined.GridView
    TradeType.POP -> Icons.Outlined.Layers
    TradeType.INTERLOCK -> Icons.Outlined.Foundation
    TradeType.LANDSCAPING -> Icons.Outlined.Park
    TradeType.HVAC_AC -> Icons.Outlined.AcUnit
    TradeType.SECURITY_CCTV -> Icons.Outlined.Videocam
    TradeType.SMART_ACCESS -> Icons.Outlined.Lock
    TradeType.SCAFFOLD_RENTAL -> Icons.Outlined.Handyman
    TradeType.ARCHITECTURE -> Icons.Outlined.Architecture
    TradeType.SITE_ENGINEERING -> Icons.Outlined.FactCheck
    TradeType.SURVEY_GEOTECH -> Icons.Outlined.Map
}

@Composable
fun ThemeModeToggleButton(
    currentMode: AppThemeMode,
    onCycleMode: (AppThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    val nextMode = when (currentMode) {
        AppThemeMode.SYSTEM -> AppThemeMode.LIGHT
        AppThemeMode.LIGHT -> AppThemeMode.DARK
        AppThemeMode.DARK -> AppThemeMode.SYSTEM
    }
    val icon = when (currentMode) {
        AppThemeMode.SYSTEM -> Icons.Default.SettingsBrightness
        AppThemeMode.LIGHT -> Icons.Default.LightMode
        AppThemeMode.DARK -> Icons.Default.DarkMode
    }
    IconButton(
        onClick = { onCycleMode(nextMode) },
        modifier = modifier.testTag("theme_toggle_btn")
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Theme: ${currentMode.label} (tap to switch)",
            tint = tint
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun OfflineStorageBanner(
    isSupabaseConfigured: Boolean,
    pendingOfflineSyncCount: Int = 0,
    onSyncNow: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isSupabaseConfigured) Icons.Default.CloudDone else Icons.Default.CloudOff,
                contentDescription = "Storage status",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isSupabaseConfigured) {
                        "Offline-first: Quotes stay strictly on this device. Account & subscription sync via Supabase."
                    } else {
                        "Offline Local Mode: Quotes & accounts stored locally. Add Supabase keys in Secrets for team sync."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (pendingOfflineSyncCount > 0) {
                    Text(
                        text = "$pendingOfflineSyncCount offline quote usage record(s) queued — tap Sync when back online.",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("pending_offline_sync_notice")
                    )
                }
            }
            if (pendingOfflineSyncCount > 0 && onSyncNow != null) {
                FilledTonalButton(
                    onClick = onSyncNow,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("offline_banner_sync_btn")
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sync")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    label: String,
    dateEpoch: Long,
    onDateSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "date_picker_field"
) {
    var showDialog by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { showDialog = true },
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Icon(
            imageVector = Icons.Default.CalendarMonth,
            contentDescription = label,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "$label: ${Formatters.formatDate(dateEpoch)}",
            style = MaterialTheme.typography.labelLarge
        )
    }

    if (showDialog) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dateEpoch)
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let(onDateSelected)
                        showDialog = false
                    }
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun PasswordOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable (() -> Unit))? = null,
    isError: Boolean = false,
    supportingText: (@Composable (() -> Unit))? = null,
    fieldTestTag: String = "password_input",
    toggleTestTag: String = "toggle_password_visibility",
    visibilityResetKey: Any? = Unit
) {
    var passwordVisible by remember(visibilityResetKey) { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = leadingIcon,
        trailingIcon = {
            IconButton(
                onClick = { passwordVisible = !passwordVisible },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(toggleTestTag)
            ) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (passwordVisible) "Hide password" else "Show password"
                )
            }
        },
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        isError = isError,
        supportingText = supportingText,
        singleLine = true,
        modifier = modifier.testTag(fieldTestTag)
    )
}

@Composable
fun PaginationBar(
    slice: PageSlice<*>,
    onPageChange: (Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
    itemLabel: String = "items"
) {
    if (slice.totalItems <= 0) return

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_pagination_bar")
    ) {
        if (slice.totalPages <= 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Showing ${slice.startIndex}–${slice.endIndex} of ${slice.totalItems} $itemLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Page 1 / 1",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Showing ${slice.startIndex}–${slice.endIndex} of ${slice.totalItems} $itemLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Page ${slice.currentPage} of ${slice.totalPages}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("${testTagPrefix}_page_indicator")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onPageChange((slice.currentPage - 1).coerceAtLeast(1)) },
                        enabled = slice.currentPage > 1,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("${testTagPrefix}_prev_page")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous page",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Prev")
                    }
                    OutlinedButton(
                        onClick = { onPageChange((slice.currentPage + 1).coerceAtMost(slice.totalPages)) },
                        enabled = slice.currentPage < slice.totalPages,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("${testTagPrefix}_next_page")
                    ) {
                        Text("Next")
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next page",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

