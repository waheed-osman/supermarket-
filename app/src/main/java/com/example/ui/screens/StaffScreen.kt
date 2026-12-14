package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.StoreSettingsEntity
import com.example.i18n.FormatUtils
import com.example.i18n.LocalAppStrings
import com.example.i18n.ShiftFormatter
import com.example.i18n.WeekDay
import com.example.ui.theme.StatusDayOffBgDark
import com.example.ui.theme.StatusDayOffBgLight
import com.example.ui.theme.StatusDayOffTextDark
import com.example.ui.theme.StatusDayOffTextLight
import com.example.ui.theme.StatusModifiedBgDark
import com.example.ui.theme.StatusModifiedBgLight
import com.example.ui.theme.StatusModifiedTextDark
import com.example.ui.theme.StatusModifiedTextLight
import com.example.ui.theme.StatusSuccess

@Composable
fun StaffScreen(
    settings: StoreSettingsEntity,
    employees: List<EmployeeEntity>,
    onSaveEmployee: (EmployeeEntity) -> Unit,
    onDeleteEmployee: (EmployeeEntity) -> Unit,
    onUpdateDayShift: (EmployeeEntity, WeekDay, String, Boolean) -> Unit,
    onPaySalary: (EmployeeEntity, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(0) } // 0 = Weekly Shifts, 1 = Payroll

    var showEmployeeDialog by remember { mutableStateOf(false) }
    var editingEmployee by remember { mutableStateOf<EmployeeEntity?>(null) }
    var cellEditTarget by remember { mutableStateOf<Pair<EmployeeEntity, WeekDay>?>(null) }
    var payrollEditTarget by remember { mutableStateOf<EmployeeEntity?>(null) }

    if (showEmployeeDialog) {
        EmployeeEditorDialog(
            initial = editingEmployee,
            nextOrder = employees.size + 1,
            onSave = {
                onSaveEmployee(it)
                showEmployeeDialog = false
            },
            onDelete = editingEmployee?.let { emp ->
                {
                    onDeleteEmployee(emp)
                    showEmployeeDialog = false
                }
            },
            onDismiss = { showEmployeeDialog = false }
        )
    }

    if (cellEditTarget != null) {
        val (emp, day) = cellEditTarget!!
        EditShiftCellDialog(
            employee = emp,
            day = day,
            onSave = { newShift, isModified ->
                onUpdateDayShift(emp, day, newShift, isModified)
                cellEditTarget = null
            },
            onDismiss = { cellEditTarget = null }
        )
    }

    if (payrollEditTarget != null) {
        EditPayrollDialog(
            employee = payrollEditTarget!!,
            settings = settings,
            onSave = { updated ->
                onSaveEmployee(updated)
                payrollEditTarget = null
            },
            onDismiss = { payrollEditTarget = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                SegmentedButton(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text(strings.tabShiftSchedule, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                SegmentedButton(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text(strings.tabPayroll, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }

            IconButton(
                onClick = {
                    val shareText = FormatUtils.buildScheduleShareText(employees, strings)
                    FormatUtils.shareText(context, strings.tabShiftSchedule, shareText)
                },
                modifier = Modifier.testTag("share_schedule_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = strings.shareSchedule)
            }

            Button(
                onClick = {
                    editingEmployee = null
                    showEmployeeDialog = true
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("add_employee_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.add)
            }
        }

        if (activeTab == 0) {
            WeeklyShiftScheduleTable(
                employees = employees,
                isDark = settings.isDarkTheme || isSystemInDarkTheme(),
                onEditEmployee = {
                    editingEmployee = it
                    showEmployeeDialog = true
                },
                onEditCell = { emp, day -> cellEditTarget = emp to day }
            )
        } else {
            PayrollList(
                settings = settings,
                employees = employees,
                onEditPayroll = { payrollEditTarget = it },
                onPaySalary = onPaySalary
            )
        }
    }
}

@Composable
private fun WeeklyShiftScheduleTable(
    employees: List<EmployeeEntity>,
    isDark: Boolean,
    onEditEmployee: (EmployeeEntity) -> Unit,
    onEditCell: (EmployeeEntity, WeekDay) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    val nameColWidth = 148.dp
    val regColWidth = 132.dp
    val dayColWidth = 118.dp
    val countColWidth = 64.dp
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(vScroll)
                .horizontalScroll(hScroll)
        ) {
            // Header Row
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                    .border(0.5.dp, borderColor)
            ) {
                TableCell(
                    text = strings.navStaff,
                    width = nameColWidth,
                    fontWeight = FontWeight.Bold,
                    borderColor = borderColor
                )
                TableCell(
                    text = strings.regularShift,
                    width = regColWidth,
                    fontWeight = FontWeight.Bold,
                    borderColor = borderColor
                )
                WeekDay.entries.forEach { day ->
                    TableCell(
                        text = if (isAr) day.labelAr else day.labelEn,
                        width = dayColWidth,
                        fontWeight = FontWeight.Bold,
                        align = TextAlign.Center,
                        borderColor = borderColor
                    )
                }
                TableCell(
                    text = strings.workDaysCol,
                    width = countColWidth,
                    fontWeight = FontWeight.Bold,
                    align = TextAlign.Center,
                    borderColor = borderColor
                )
                TableCell(
                    text = strings.daysOffCol,
                    width = countColWidth,
                    fontWeight = FontWeight.Bold,
                    align = TextAlign.Center,
                    borderColor = borderColor
                )
            }

            // Employee Rows
            employees.forEach { emp ->
                val workDays = ShiftFormatter.countWorkDays(emp)
                val offDays = 7 - workDays
                Row(modifier = Modifier.border(0.5.dp, borderColor)) {
                    // Name cell (tappable to edit employee)
                    Box(
                        modifier = Modifier
                            .width(nameColWidth)
                            .height(54.dp)
                            .border(0.5.dp, borderColor)
                            .clickable { onEditEmployee(emp) }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column {
                            Text(
                                text = if (isAr) emp.nameAr else emp.nameEn,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    emp.isCourier -> strings.roleCourier
                                    emp.role == "CASHIER" -> strings.roleCashier
                                    emp.role == "MANAGER" -> strings.roleManager
                                    else -> strings.roleStaff
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Regular shift cell
                    TableCell(
                        text = ShiftFormatter.localizeShift(emp.regularShift, isAr),
                        width = regColWidth,
                        height = 54.dp,
                        borderColor = borderColor,
                        textColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // 7 Day cells
                    WeekDay.entries.forEach { day ->
                        val rawShift = ShiftFormatter.getDayShift(emp, day)
                        val isOff = ShiftFormatter.isOff(rawShift)
                        val isModified = ShiftFormatter.isDayModified(emp, day)

                        val cellBg = when {
                            isOff -> if (isDark) StatusDayOffBgDark else StatusDayOffBgLight
                            isModified -> if (isDark) StatusModifiedBgDark else StatusModifiedBgLight
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val cellTextColor = when {
                            isOff -> if (isDark) StatusDayOffTextDark else StatusDayOffTextLight
                            isModified -> if (isDark) StatusModifiedTextDark else StatusModifiedTextLight
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Box(
                            modifier = Modifier
                                .width(dayColWidth)
                                .height(54.dp)
                                .background(cellBg)
                                .border(0.5.dp, borderColor)
                                .clickable { onEditCell(emp, day) }
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ShiftFormatter.localizeShift(rawShift, isAr),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isOff || isModified) FontWeight.Bold else FontWeight.Normal,
                                color = cellTextColor,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Work days & Days Off counts
                    TableCell(
                        text = workDays.toString(),
                        width = countColWidth,
                        height = 54.dp,
                        fontWeight = FontWeight.Bold,
                        align = TextAlign.Center,
                        borderColor = borderColor,
                        textColor = StatusSuccess
                    )
                    TableCell(
                        text = offDays.toString(),
                        width = countColWidth,
                        height = 54.dp,
                        fontWeight = FontWeight.Bold,
                        align = TextAlign.Center,
                        borderColor = borderColor,
                        textColor = if (isDark) StatusDayOffTextDark else StatusDayOffTextLight
                    )
                }
            }

            // Daily Attendance Footer Row
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .border(0.5.dp, borderColor)
            ) {
                TableCell(
                    text = strings.dailyAttendanceRow,
                    width = nameColWidth + regColWidth,
                    fontWeight = FontWeight.Bold,
                    borderColor = borderColor
                )
                WeekDay.entries.forEach { day ->
                    val presentCount = employees.count { !ShiftFormatter.isOff(ShiftFormatter.getDayShift(it, day)) }
                    TableCell(
                        text = presentCount.toString(),
                        width = dayColWidth,
                        fontWeight = FontWeight.Bold,
                        align = TextAlign.Center,
                        borderColor = borderColor,
                        textColor = StatusSuccess
                    )
                }
                TableCell(text = "-", width = countColWidth, align = TextAlign.Center, borderColor = borderColor)
                TableCell(text = "-", width = countColWidth, align = TextAlign.Center, borderColor = borderColor)
            }

            // Daily Days Off Footer Row
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .border(0.5.dp, borderColor)
            ) {
                TableCell(
                    text = strings.dailyDaysOffRow,
                    width = nameColWidth + regColWidth,
                    fontWeight = FontWeight.Bold,
                    borderColor = borderColor
                )
                WeekDay.entries.forEach { day ->
                    val offCount = employees.count { ShiftFormatter.isOff(ShiftFormatter.getDayShift(it, day)) }
                    TableCell(
                        text = offCount.toString(),
                        width = dayColWidth,
                        fontWeight = FontWeight.Bold,
                        align = TextAlign.Center,
                        borderColor = borderColor,
                        textColor = if (isDark) StatusDayOffTextDark else StatusDayOffTextLight
                    )
                }
                TableCell(text = "-", width = countColWidth, align = TextAlign.Center, borderColor = borderColor)
                TableCell(text = "-", width = countColWidth, align = TextAlign.Center, borderColor = borderColor)
            }
        }
    }
}

@Composable
private fun TableCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp = 44.dp,
    fontWeight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
    borderColor: Color,
    textColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .border(0.5.dp, borderColor)
            .padding(horizontal = 8.dp),
        contentAlignment = if (align == TextAlign.Center) Alignment.Center else Alignment.CenterStart
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = fontWeight,
            color = textColor,
            textAlign = align,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PayrollList(
    settings: StoreSettingsEntity,
    employees: List<EmployeeEntity>,
    onEditPayroll: (EmployeeEntity) -> Unit,
    onPaySalary: (EmployeeEntity, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(employees, key = { it.id }) { emp ->
            val netPayable = (emp.baseSalary + emp.bonuses - emp.advances - emp.deductions).coerceAtLeast(0.0)
            val empName = if (isAr) emp.nameAr else emp.nameEn
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(empName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${strings.netPayable}: ${FormatUtils.money(netPayable, settings, isAr)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${strings.baseSalary}: ${FormatUtils.money(emp.baseSalary, settings, isAr)}", style = MaterialTheme.typography.bodySmall)
                        Text("${strings.bonusesLabel}: +${FormatUtils.money(emp.bonuses, settings, isAr)}", style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${strings.advancesLabel}: -${FormatUtils.money(emp.advances, settings, isAr)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        Text("${strings.deductionsLabel}: -${FormatUtils.money(emp.deductions, settings, isAr)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onEditPayroll(emp) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.editPayroll, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                val title = if (isAr) "راتب: $empName" else "Salary: $empName"
                                val notes = "${strings.baseSalary}: ${emp.baseSalary}, ${strings.bonusesLabel}: ${emp.bonuses}, ${strings.advancesLabel}: ${emp.advances}, ${strings.deductionsLabel}: ${emp.deductions}"
                                onPaySalary(emp, title, notes)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.payAndLogExpense, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditShiftCellDialog(
    employee: EmployeeEntity,
    day: WeekDay,
    onSave: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    val currentShift = ShiftFormatter.getDayShift(employee, day)
    var shiftText by remember { mutableStateOf(currentShift) }
    var highlightModified by remember { mutableStateOf(ShiftFormatter.isDayModified(employee, day)) }
    var presetMenuOpen by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp)) {
            Column(
                modifier = Modifier.padding(18.dp),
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
                        Text(ShiftFormatter.localizeShift(shiftText, isAr))
                    }
                    DropdownMenu(expanded = presetMenuOpen, onDismissRequest = { presetMenuOpen = false }) {
                        val allOptions = (listOf(employee.regularShift) + ShiftFormatter.presetShifts).distinct()
                        allOptions.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(ShiftFormatter.localizeShift(preset, isAr)) },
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

@Composable
private fun EmployeeEditorDialog(
    initial: EmployeeEntity?,
    nextOrder: Int,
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
    var baseSalaryText by remember { mutableStateOf(initial?.baseSalary?.toString() ?: "6000") }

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
                                val sal = baseSalaryText.toDoubleOrNull() ?: 6000.0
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
private fun EditPayrollDialog(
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
