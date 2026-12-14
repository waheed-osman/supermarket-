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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.PresetShiftEntity
import com.example.data.local.entity.StoreSettingsEntity
import com.example.i18n.FormatUtils
import com.example.i18n.LocalAppStrings
import com.example.i18n.ShiftFormatter
import com.example.i18n.WeekDay
import com.example.i18n.WeeklyScheduleStats
import com.example.ui.components.EditPayrollDialog
import com.example.ui.components.EditShiftCellDialog
import com.example.ui.components.EmployeeEditorDialog
import com.example.ui.components.ManagePresetShiftsDialog
import com.example.ui.components.QuickShiftToolsDialog
import com.example.ui.theme.StatusDayOffBgDark
import com.example.ui.theme.StatusDayOffBgLight
import com.example.ui.theme.StatusDayOffTextDark
import com.example.ui.theme.StatusDayOffTextLight
import com.example.ui.theme.StatusModifiedBgDark
import com.example.ui.theme.StatusModifiedBgLight
import com.example.ui.theme.StatusModifiedTextDark
import com.example.ui.theme.StatusModifiedTextLight
import com.example.ui.theme.StatusSuccess

private enum class ScheduleFilterMode {
    ALL,
    PRESENT,
    DAY_OFF,
    MODIFIED
}

@Composable
fun StaffScreen(
    settings: StoreSettingsEntity,
    employees: List<EmployeeEntity>,
    presetShifts: List<PresetShiftEntity>,
    onSaveEmployee: (EmployeeEntity) -> Unit,
    onDeleteEmployee: (EmployeeEntity) -> Unit,
    onUpdateDayShift: (EmployeeEntity, WeekDay, String, Boolean) -> Unit,
    onResetWeekToRegular: (EmployeeEntity) -> Unit,
    onApplyShiftToDays: (EmployeeEntity, Set<WeekDay>, String, Boolean) -> Unit,
    onSwapDays: (EmployeeEntity, WeekDay, WeekDay) -> Unit,
    onSavePresetShift: (PresetShiftEntity) -> Unit,
    onDeletePresetShift: (PresetShiftEntity) -> Unit,
    onPaySalary: (EmployeeEntity, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(0) } // 0 = Weekly Shifts, 1 = Payroll

    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(ScheduleFilterMode.ALL) }
    var filterDay by remember { mutableStateOf(WeekDay.today()) }
    var dayPickerOpen by remember { mutableStateOf(false) }
    var shareMenuOpen by remember { mutableStateOf(false) }

    var showEmployeeDialog by remember { mutableStateOf(false) }
    var editingEmployee by remember { mutableStateOf<EmployeeEntity?>(null) }
    var cellEditTarget by remember { mutableStateOf<Pair<EmployeeEntity, WeekDay>?>(null) }
    var quickToolsTarget by remember { mutableStateOf<EmployeeEntity?>(null) }
    var showPresetsDialog by remember { mutableStateOf(false) }
    var payrollEditTarget by remember { mutableStateOf<EmployeeEntity?>(null) }

    val filteredEmployees = remember(employees, searchQuery, filterMode, filterDay) {
        val q = searchQuery.trim().lowercase()
        employees.filter { emp ->
            val matchesQuery = if (q.isEmpty()) true else {
                emp.nameEn.lowercase().contains(q) ||
                    emp.nameAr.lowercase().contains(q) ||
                    emp.role.lowercase().contains(q)
            }
            val matchesFilter = when (filterMode) {
                ScheduleFilterMode.ALL -> true
                ScheduleFilterMode.PRESENT -> !ShiftFormatter.isOff(ShiftFormatter.getDayShift(emp, filterDay))
                ScheduleFilterMode.DAY_OFF -> ShiftFormatter.isOff(ShiftFormatter.getDayShift(emp, filterDay))
                ScheduleFilterMode.MODIFIED -> ShiftFormatter.hasAnyModifiedDay(emp)
            }
            matchesQuery && matchesFilter
        }
    }

    val weeklyStats = remember(filteredEmployees) {
        ShiftFormatter.computeWeeklyStats(filteredEmployees)
    }

    if (showEmployeeDialog) {
        EmployeeEditorDialog(
            initial = editingEmployee,
            nextOrder = employees.size + 1,
            presetShifts = presetShifts,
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
            presetShifts = presetShifts,
            onSave = { newShift, isModified ->
                onUpdateDayShift(emp, day, newShift, isModified)
                cellEditTarget = null
            },
            onCopyToDays = { days, shift, mod ->
                onApplyShiftToDays(emp, days, shift, mod)
                cellEditTarget = null
            },
            onSwapWithDay = { targetDay ->
                onSwapDays(emp, day, targetDay)
                cellEditTarget = null
            },
            onDismiss = { cellEditTarget = null }
        )
    }

    if (quickToolsTarget != null) {
        val emp = quickToolsTarget!!
        QuickShiftToolsDialog(
            employee = emp,
            presetShifts = presetShifts,
            onResetWeek = {
                onResetWeekToRegular(emp)
                quickToolsTarget = null
            },
            onApplyToDays = { days, shift, mod ->
                onApplyShiftToDays(emp, days, shift, mod)
                quickToolsTarget = null
            },
            onEditEmployee = {
                quickToolsTarget = null
                editingEmployee = emp
                showEmployeeDialog = true
            },
            onDismiss = { quickToolsTarget = null }
        )
    }

    if (showPresetsDialog) {
        ManagePresetShiftsDialog(
            presetShifts = presetShifts,
            onSavePreset = onSavePresetShift,
            onDeletePreset = onDeletePresetShift,
            onDismiss = { showPresetsDialog = false }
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
        // Top Header Actions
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

            if (activeTab == 0) {
                IconButton(
                    onClick = { showPresetsDialog = true },
                    modifier = Modifier.testTag("manage_presets_button")
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = strings.managePresetShifts)
                }

                Box {
                    IconButton(
                        onClick = { shareMenuOpen = true },
                        modifier = Modifier.testTag("share_schedule_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = strings.shareSchedule)
                    }
                    DropdownMenu(
                        expanded = shareMenuOpen,
                        onDismissRequest = { shareMenuOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.exportScheduleText) },
                            onClick = {
                                shareMenuOpen = false
                                val text = FormatUtils.buildScheduleShareText(filteredEmployees, strings, presetShifts)
                                FormatUtils.shareText(context, strings.tabShiftSchedule, text)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.exportScheduleCsv) },
                            onClick = {
                                shareMenuOpen = false
                                val csv = FormatUtils.buildScheduleCsv(filteredEmployees, strings, presetShifts)
                                FormatUtils.shareFileContent(
                                    context,
                                    "weekly_schedule.csv",
                                    "text/csv",
                                    csv,
                                    strings.exportScheduleCsv
                                )
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.exportScheduleJson) },
                            onClick = {
                                shareMenuOpen = false
                                val json = FormatUtils.buildScheduleJson(filteredEmployees, strings, presetShifts)
                                FormatUtils.shareFileContent(
                                    context,
                                    "weekly_schedule.json",
                                    "application/json",
                                    json,
                                    strings.exportScheduleJson
                                )
                            }
                        )
                    }
                }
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
            // Search & Filter Controls
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchStaffPlaceholder) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = strings.close)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("staff_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = filterMode == ScheduleFilterMode.ALL,
                    onClick = { filterMode = ScheduleFilterMode.ALL },
                    label = { Text("${strings.all} (${employees.size})") },
                    modifier = Modifier.testTag("filter_staff_all")
                )

                // Day selector chip for Present/Day Off filters
                Box {
                    OutlinedButton(
                        onClick = { dayPickerOpen = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(if (isAr) filterDay.labelAr else filterDay.labelEn, style = MaterialTheme.typography.labelMedium)
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = dayPickerOpen, onDismissRequest = { dayPickerOpen = false }) {
                        WeekDay.entries.forEach { d ->
                            DropdownMenuItem(
                                text = { Text(if (isAr) d.labelAr else d.labelEn) },
                                onClick = {
                                    filterDay = d
                                    dayPickerOpen = false
                                }
                            )
                        }
                    }
                }

                FilterChip(
                    selected = filterMode == ScheduleFilterMode.PRESENT,
                    onClick = {
                        filterMode = if (filterMode == ScheduleFilterMode.PRESENT) ScheduleFilterMode.ALL else ScheduleFilterMode.PRESENT
                    },
                    label = { Text(strings.filterPresent) },
                    modifier = Modifier.testTag("filter_staff_present")
                )
                FilterChip(
                    selected = filterMode == ScheduleFilterMode.DAY_OFF,
                    onClick = {
                        filterMode = if (filterMode == ScheduleFilterMode.DAY_OFF) ScheduleFilterMode.ALL else ScheduleFilterMode.DAY_OFF
                    },
                    label = { Text(strings.filterDayOff) },
                    modifier = Modifier.testTag("filter_staff_day_off")
                )
                FilterChip(
                    selected = filterMode == ScheduleFilterMode.MODIFIED,
                    onClick = {
                        filterMode = if (filterMode == ScheduleFilterMode.MODIFIED) ScheduleFilterMode.ALL else ScheduleFilterMode.MODIFIED
                    },
                    label = { Text(strings.filterModified) },
                    modifier = Modifier.testTag("filter_staff_modified")
                )
            }

            // Weekly Summary Strip
            WeeklySummaryStrip(stats = weeklyStats)

            if (filteredEmployees.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        strings.noMatchingStaff,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                WeeklyShiftScheduleTable(
                    employees = filteredEmployees,
                    presetShifts = presetShifts,
                    isDark = settings.isDarkTheme || isSystemInDarkTheme(),
                    onEditEmployee = {
                        editingEmployee = it
                        showEmployeeDialog = true
                    },
                    onOpenQuickTools = { quickToolsTarget = it },
                    onEditCell = { emp, day -> cellEditTarget = emp to day },
                    modifier = Modifier.weight(1f)
                )
            }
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
private fun WeeklySummaryStrip(stats: WeeklyScheduleStats) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    val isDark = isSystemInDarkTheme()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SummaryStatPill(
            label = strings.totalWorkDaysLabel,
            value = stats.totalWorkDays.toString(),
            accent = StatusSuccess
        )
        SummaryStatPill(
            label = strings.totalDaysOffLabel,
            value = stats.totalDaysOff.toString(),
            accent = if (isDark) StatusDayOffTextDark else StatusDayOffTextLight
        )
        stats.highestAttendanceDay?.let { (day, count) ->
            SummaryStatPill(
                label = strings.highestAttendanceLabel,
                value = "${if (isAr) day.shortAr else day.shortEn} ($count)",
                accent = MaterialTheme.colorScheme.primary
            )
        }
        stats.lowestAttendanceDay?.let { (day, count) ->
            SummaryStatPill(
                label = strings.lowestAttendanceLabel,
                value = "${if (isAr) day.shortAr else day.shortEn} ($count)",
                accent = MaterialTheme.colorScheme.tertiary
            )
        }
        stats.highestOffDay?.let { (day, count) ->
            SummaryStatPill(
                label = strings.highestOffLabel,
                value = "${if (isAr) day.shortAr else day.shortEn} ($count)",
                accent = if (isDark) StatusModifiedTextDark else StatusModifiedTextLight
            )
        }
        stats.lowestOffDay?.let { (day, count) ->
            SummaryStatPill(
                label = strings.lowestOffLabel,
                value = "${if (isAr) day.shortAr else day.shortEn} ($count)",
                accent = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun SummaryStatPill(label: String, value: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accent)
        }
    }
}

@Composable
private fun WeeklyShiftScheduleTable(
    employees: List<EmployeeEntity>,
    presetShifts: List<PresetShiftEntity>,
    isDark: Boolean,
    onEditEmployee: (EmployeeEntity) -> Unit,
    onOpenQuickTools: (EmployeeEntity) -> Unit,
    onEditCell: (EmployeeEntity, WeekDay) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    val nameColWidth = 172.dp
    val regColWidth = 136.dp
    val dayColWidth = 120.dp
    val countColWidth = 64.dp
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Column(
        modifier = modifier
            .fillMaxWidth()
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
                    // Name cell (tap name to edit employee, tap tune icon for Quick Schedule Tools)
                    Row(
                        modifier = Modifier
                            .width(nameColWidth)
                            .height(54.dp)
                            .border(0.5.dp, borderColor)
                            .clickable { onEditEmployee(emp) }
                            .padding(start = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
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
                        IconButton(
                            onClick = { onOpenQuickTools(emp) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Default.Tune,
                                contentDescription = strings.quickShiftTools,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Regular shift cell
                    TableCell(
                        text = ShiftFormatter.localizeShift(emp.regularShift, isAr, presetShifts),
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
                                text = ShiftFormatter.localizeShift(rawShift, isAr, presetShifts),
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
