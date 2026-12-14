package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.PresetShiftEntity
import com.example.data.local.entity.StoreSettingsEntity
import com.example.i18n.FormatUtils
import com.example.i18n.LocalAppStrings
import com.example.i18n.ShiftFormatter
import com.example.i18n.WeekDay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditShiftCellDialog(
    employee: EmployeeEntity,
    day: WeekDay,
    presetShifts: List<PresetShiftEntity>,
    onSave: (String, Boolean) -> Unit,
    onCopyToDays: (Set<WeekDay>, String, Boolean) -> Unit,
    onSwapWithDay: (WeekDay) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    val currentShift = ShiftFormatter.getDayShift(employee, day)
    var shiftText by remember { mutableStateOf(currentShift) }
    var highlightModified by remember { mutableStateOf(ShiftFormatter.isDayModified(employee, day)) }
    var presetMenuOpen by remember { mutableStateOf(false) }
    var copyDays by remember { mutableStateOf<Set<WeekDay>>(emptySet()) }
    var swapMenuOpen by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(22.dp)) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "${strings.editShiftCell}: ${if (isAr) employee.nameAr else employee.nameEn} (${if (isAr) day.labelAr else day.labelEn})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Box {
                    OutlinedButton(
                        onClick = { presetMenuOpen = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(ShiftFormatter.localizeShift(shiftText, isAr, presetShifts))
                    }
                    DropdownMenu(expanded = presetMenuOpen, onDismissRequest = { presetMenuOpen = false }) {
                        val allOptions = (listOf(employee.regularShift) + presetShifts.map { it.canonicalShift }).distinct()
                        allOptions.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(ShiftFormatter.localizeShift(preset, isAr, presetShifts)) },
                                onClick = {
                                    shiftText = preset
                                    highlightModified = !ShiftFormatter.isOff(preset) && preset != employee.regularShift
                                    presetMenuOpen = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = shiftText,
                    onValueChange = {
                        shiftText = it
                        highlightModified = !ShiftFormatter.isOff(it) && it.trim() != employee.regularShift
                    },
                    label = { Text(strings.customShiftHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { highlightModified = !highlightModified }
                ) {
                    Checkbox(
                        checked = highlightModified,
                        onCheckedChange = { highlightModified = it }
                    )
                    Text(strings.highlightModified, style = MaterialTheme.typography.bodyMedium)
                }

                HorizontalDivider()

                // Fast Copy to Multiple Days
                Text(
                    strings.copyToSelectedDays,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    WeekDay.entries.filter { it != day }.forEach { otherDay ->
                        val selected = otherDay in copyDays
                        FilterChip(
                            selected = selected,
                            onClick = {
                                copyDays = if (selected) copyDays - otherDay else copyDays + otherDay
                            },
                            label = { Text(if (isAr) otherDay.shortAr else otherDay.shortEn) }
                        )
                    }
                }
                if (copyDays.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            val targetShift = shiftText.ifBlank { "OFF" }
                            onCopyToDays(copyDays + day, targetShift, highlightModified)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${strings.applyAction} (${copyDays.size + 1})")
                    }
                }

                // Swap with another day
                Box {
                    OutlinedButton(
                        onClick = { swapMenuOpen = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.swapWithDay)
                    }
                    DropdownMenu(expanded = swapMenuOpen, onDismissRequest = { swapMenuOpen = false }) {
                        WeekDay.entries.filter { it != day }.forEach { target ->
                            val targetShift = ShiftFormatter.localizeShift(
                                ShiftFormatter.getDayShift(employee, target),
                                isAr,
                                presetShifts
                            )
                            DropdownMenuItem(
                                text = {
                                    Text("${if (isAr) target.labelAr else target.labelEn} ($targetShift)")
                                },
                                onClick = {
                                    swapMenuOpen = false
                                    onSwapWithDay(target)
                                }
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(strings.cancel) }
                    Button(
                        onClick = {
                            onSave(shiftText.ifBlank { "OFF" }, highlightModified)
                        }
                    ) {
                        Text(strings.save)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickShiftToolsDialog(
    employee: EmployeeEntity,
    presetShifts: List<PresetShiftEntity>,
    onResetWeek: () -> Unit,
    onApplyToDays: (Set<WeekDay>, String, Boolean) -> Unit,
    onEditEmployee: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    var selectedShift by remember { mutableStateOf(employee.regularShift) }
    var selectedDays by remember { mutableStateOf<Set<WeekDay>>(emptySet()) }
    var markModified by remember { mutableStateOf(false) }
    var presetMenuOpen by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(22.dp)) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.quickShiftTools, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (isAr) employee.nameAr else employee.nameEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(onClick = onEditEmployee) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.edit)
                    }
                }

                OutlinedButton(
                    onClick = onResetWeek,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_week_button")
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.resetWeekToRegular)
                }

                HorizontalDivider()

                Text(strings.applyShiftToDays, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

                Box {
                    OutlinedButton(
                        onClick = { presetMenuOpen = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(ShiftFormatter.localizeShift(selectedShift, isAr, presetShifts))
                    }
                    DropdownMenu(expanded = presetMenuOpen, onDismissRequest = { presetMenuOpen = false }) {
                        val allOptions = (listOf(employee.regularShift) + presetShifts.map { it.canonicalShift }).distinct()
                        allOptions.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(ShiftFormatter.localizeShift(preset, isAr, presetShifts)) },
                                onClick = {
                                    selectedShift = preset
                                    markModified = !ShiftFormatter.isOff(preset) && preset != employee.regularShift
                                    presetMenuOpen = false
                                }
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    WeekDay.entries.forEach { day ->
                        val isSel = day in selectedDays
                        FilterChip(
                            selected = isSel,
                            onClick = {
                                selectedDays = if (isSel) selectedDays - day else selectedDays + day
                            },
                            label = { Text(if (isAr) day.shortAr else day.shortEn) }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { markModified = !markModified }
                ) {
                    Checkbox(checked = markModified, onCheckedChange = { markModified = it })
                    Text(strings.highlightModified, style = MaterialTheme.typography.bodyMedium)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(strings.cancel) }
                    Button(
                        onClick = { onApplyToDays(selectedDays, selectedShift, markModified) },
                        enabled = selectedDays.isNotEmpty(),
                        modifier = Modifier.testTag("apply_multi_day_shift_button")
                    ) {
                        Text(strings.applyAction)
                    }
                }
            }
        }
    }
}

@Composable
fun ManagePresetShiftsDialog(
    presetShifts: List<PresetShiftEntity>,
    onSavePreset: (PresetShiftEntity) -> Unit,
    onDeletePreset: (PresetShiftEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    var editingPreset by remember { mutableStateOf<PresetShiftEntity?>(null) }
    var canonicalText by remember { mutableStateOf("") }
    var labelArText by remember { mutableStateOf("") }
    var isDayOff by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(22.dp)) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.managePresetShifts, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = canonicalText,
                    onValueChange = { canonicalText = it },
                    label = { Text(strings.shiftLabelEn) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_shift_canonical_input")
                )
                OutlinedTextField(
                    value = labelArText,
                    onValueChange = { labelArText = it },
                    label = { Text(strings.shiftLabelAr) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_shift_ar_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.markAsDayOff, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isDayOff, onCheckedChange = { isDayOff = it })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editingPreset != null) {
                        OutlinedButton(
                            onClick = {
                                editingPreset = null
                                canonicalText = ""
                                labelArText = ""
                                isDayOff = false
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(strings.cancel) }
                    }
                    Button(
                        onClick = {
                            val cleanCanonical = canonicalText.trim()
                            if (cleanCanonical.isNotEmpty()) {
                                val entity = editingPreset?.copy(
                                    canonicalShift = cleanCanonical,
                                    labelAr = labelArText.trim(),
                                    isDayOff = isDayOff
                                ) ?: PresetShiftEntity(
                                    canonicalShift = cleanCanonical,
                                    labelAr = labelArText.trim(),
                                    isDayOff = isDayOff,
                                    sortOrder = presetShifts.size + 1
                                )
                                onSavePreset(entity)
                                editingPreset = null
                                canonicalText = ""
                                labelArText = ""
                                isDayOff = false
                            }
                        },
                        enabled = canonicalText.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_preset_shift_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (editingPreset == null) strings.addPresetShift else strings.save)
                    }
                }

                HorizontalDivider()

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(presetShifts, key = { it.id }) { item ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        ShiftFormatter.localizeShift(item.canonicalShift, isAr, presetShifts),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        item.canonicalShift,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingPreset = item
                                        canonicalText = item.canonicalShift
                                        labelArText = item.labelAr
                                        isDayOff = item.isDayOff
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = strings.edit, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeletePreset(item) }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = strings.delete,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(strings.close) }
                }
            }
        }
    }
}

@Composable
fun EmployeeEditorDialog(
    initial: EmployeeEntity?,
    nextOrder: Int,
    presetShifts: List<PresetShiftEntity>,
    onSave: (EmployeeEntity) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    var nameEn by remember { mutableStateOf(initial?.nameEn ?: "") }
    var nameAr by remember { mutableStateOf(initial?.nameAr ?: "") }
    var role by remember { mutableStateOf(initial?.role ?: "STAFF") }
    var isCourier by remember { mutableStateOf(initial?.isCourier ?: false) }
    var regularShift by remember { mutableStateOf(initial?.regularShift ?: "8:00 PM to 7:00 AM") }
    var baseSalaryText by remember { mutableStateOf(initial?.baseSalary?.toString() ?: "3000") }
    var presetDropdownOpen by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(22.dp)) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (initial == null) strings.addEmployee else strings.editEmployee,
                    style = MaterialTheme.typography.titleLarge
                )
                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it },
                    label = { Text(strings.employeeNameEn) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nameAr,
                    onValueChange = { nameAr = it },
                    label = { Text(strings.employeeNameAr) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "CASHIER" to strings.roleCashier,
                        "COURIER" to strings.roleCourier,
                        "MANAGER" to strings.roleManager,
                        "STAFF" to strings.roleStaff
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = role == code,
                            onClick = {
                                role = code
                                if (code == "COURIER") isCourier = true
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.isCourierToggle)
                    Switch(checked = isCourier, onCheckedChange = { isCourier = it })
                }

                Box {
                    OutlinedButton(
                        onClick = { presetDropdownOpen = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${strings.regularShift}: ${ShiftFormatter.localizeShift(regularShift, isAr, presetShifts)}")
                    }
                    DropdownMenu(expanded = presetDropdownOpen, onDismissRequest = { presetDropdownOpen = false }) {
                        presetShifts.filter { !it.isDayOff }.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(ShiftFormatter.localizeShift(preset.canonicalShift, isAr, presetShifts)) },
                                onClick = {
                                    regularShift = preset.canonicalShift
                                    presetDropdownOpen = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = regularShift,
                    onValueChange = { regularShift = it },
                    label = { Text(strings.regularShift) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = baseSalaryText,
                    onValueChange = { baseSalaryText = it },
                    label = { Text(strings.baseSalary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (onDelete != null) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Row {
                        TextButton(onClick = onDismiss) { Text(strings.cancel) }
                        Button(
                            onClick = {
                                val reg = regularShift.ifBlank { "8:00 PM to 7:00 AM" }
                                val sal = baseSalaryText.toDoubleOrNull() ?: 3000.0
                                val updated = if (initial == null) {
                                    EmployeeEntity(
                                        nameEn = nameEn.ifBlank { nameAr }.ifBlank { "Employee" },
                                        nameAr = nameAr.ifBlank { nameEn }.ifBlank { "موظف" },
                                        role = role,
                                        isCourier = isCourier,
                                        regularShift = reg,
                                        satShift = reg,
                                        sunShift = reg,
                                        monShift = reg,
                                        tueShift = reg,
                                        wedShift = reg,
                                        thuShift = reg,
                                        friShift = reg,
                                        baseSalary = sal,
                                        sortOrder = nextOrder
                                    )
                                } else {
                                    initial.copy(
                                        nameEn = nameEn.ifBlank { initial.nameEn },
                                        nameAr = nameAr.ifBlank { initial.nameAr },
                                        role = role,
                                        isCourier = isCourier,
                                        regularShift = reg,
                                        baseSalary = sal
                                    )
                                }
                                onSave(updated)
                            }
                        ) {
                            Text(strings.save)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditPayrollDialog(
    employee: EmployeeEntity,
    settings: StoreSettingsEntity,
    onSave: (EmployeeEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    var baseText by remember { mutableStateOf(employee.baseSalary.toString()) }
    var advText by remember { mutableStateOf(employee.advances.toString()) }
    var bonusText by remember { mutableStateOf(employee.bonuses.toString()) }
    var dedText by remember { mutableStateOf(employee.deductions.toString()) }

    val base = baseText.toDoubleOrNull() ?: 0.0
    val adv = advText.toDoubleOrNull() ?: 0.0
    val bonus = bonusText.toDoubleOrNull() ?: 0.0
    val ded = dedText.toDoubleOrNull() ?: 0.0
    val net = (base + bonus - adv - ded).coerceAtLeast(0.0)

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(22.dp)) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "${strings.editPayroll} — ${if (isAr) employee.nameAr else employee.nameEn}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = baseText,
                    onValueChange = { baseText = it },
                    label = { Text(strings.baseSalary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = advText,
                    onValueChange = { advText = it },
                    label = { Text(strings.advancesLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bonusText,
                    onValueChange = { bonusText = it },
                    label = { Text(strings.bonusesLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dedText,
                    onValueChange = { dedText = it },
                    label = { Text(strings.deductionsLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "${strings.netPayable}: ${FormatUtils.money(net, settings, isAr)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(strings.cancel) }
                    Button(
                        onClick = {
                            onSave(
                                employee.copy(
                                    baseSalary = base,
                                    advances = adv,
                                    bonuses = bonus,
                                    deductions = ded
                                )
                            )
                        }
                    ) {
                        Text(strings.save)
                    }
                }
            }
        }
    }
}
