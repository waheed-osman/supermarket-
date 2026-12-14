package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.StoreSettingsEntity
import com.example.i18n.FormatUtils
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.DashboardKpis

@Composable
fun DashboardScreen(
    settings: StoreSettingsEntity,
    kpis: DashboardKpis,
    customers: List<CustomerEntity>,
    onNavigateTab: (AppTab) -> Unit,
    onCollectCustomerCredit: (Long, Double) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    val storeName = if (isAr) settings.storeNameAr else settings.storeNameEn
    val branchName = if (isAr) settings.branchNameAr else settings.branchNameEn
    val tagline = if (isAr) settings.taglineAr else settings.taglineEn

    var collectTarget by remember { mutableStateOf<CustomerEntity?>(null) }

    if (collectTarget != null) {
        CollectCreditDialog(
            customer = collectTarget!!,
            settings = settings,
            onConfirm = { amount ->
                onCollectCustomerCredit(collectTarget!!.id, amount)
                collectTarget = null
            },
            onDismiss = { collectTarget = null }
        )
    }

    val creditCustomers = remember(customers) {
        customers.filter { it.creditBalance > 0.0 }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_store_banner),
                        contentDescription = storeName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE60B3B36),
                                        Color(0x990F766E),
                                        Color(0x330F766E)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = storeName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = branchName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFCCFBF1)
                            )
                        }
                        if (tagline.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Black.copy(alpha = 0.28f)
                            ) {
                                Text(
                                    text = tagline,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Text(strings.quickActions, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { onNavigateTab(AppTab.POS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_pos_btn")
                ) {
                    Icon(Icons.Default.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.navPos, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = { onNavigateTab(AppTab.INVENTORY) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_inv_btn")
                ) {
                    Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.navInventory, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = { onNavigateTab(AppTab.STAFF) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_staff_btn")
                ) {
                    Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.navStaff, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // KPI Grid (2 columns per row)
        item {
            Text(strings.dashboardOverview, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = strings.totalSales,
                        value = FormatUtils.money(kpis.netSales, settings, isAr),
                        icon = Icons.Default.ReceiptLong,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateTab(AppTab.FINANCE) }
                    )
                    KpiCard(
                        title = strings.netProfit,
                        value = FormatUtils.money(kpis.netProfit, settings, isAr),
                        icon = Icons.Default.TrendingUp,
                        accent = if (kpis.netProfit >= 0) StatusSuccess else StatusDanger,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateTab(AppTab.FINANCE) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = strings.inventoryCostValue,
                        value = FormatUtils.money(kpis.inventoryCostValue, settings, isAr),
                        icon = Icons.Default.Inventory2,
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateTab(AppTab.INVENTORY) }
                    )
                    KpiCard(
                        title = strings.inventoryRetailValue,
                        value = FormatUtils.money(kpis.inventoryRetailValue, settings, isAr),
                        icon = Icons.Default.AccountBalanceWallet,
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateTab(AppTab.INVENTORY) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = strings.lowStockAlerts,
                        value = "${kpis.lowStockProducts.size}",
                        icon = Icons.Default.WarningAmber,
                        accent = if (kpis.lowStockProducts.isNotEmpty()) StatusWarning else StatusSuccess,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateTab(AppTab.INVENTORY) }
                    )
                    KpiCard(
                        title = strings.nearExpiryAlerts,
                        value = "${kpis.nearExpiryProducts.size}",
                        icon = Icons.Default.Schedule,
                        accent = if (kpis.nearExpiryProducts.isNotEmpty()) StatusDanger else StatusSuccess,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateTab(AppTab.INVENTORY) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = strings.presentStaffToday,
                        value = "${kpis.presentStaffToday} / ${kpis.totalStaff}",
                        icon = Icons.Default.Badge,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateTab(AppTab.STAFF) }
                    )
                    KpiCard(
                        title = strings.activeDeliveries,
                        value = "${kpis.activeDeliveryCount}",
                        icon = Icons.Default.LocalShipping,
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateTab(AppTab.DELIVERY) }
                    )
                }
            }
        }

        // Customer Credit Balances (On Account / الآجل)
        if (creditCustomers.isNotEmpty()) {
            item {
                Text(strings.customerCreditBalances, style = MaterialTheme.typography.titleMedium)
            }
            items(creditCustomers, key = { "cust_${it.id}" }) { cust ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cust.name, fontWeight = FontWeight.SemiBold)
                            Text(cust.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            FormatUtils.money(cust.creditBalance, settings, isAr),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        OutlinedButton(onClick = { collectTarget = cust }) {
                            Text(strings.collectPayment)
                        }
                    }
                }
            }
        }

        // Alerts Center
        item {
            Text(strings.alertsCenter, style = MaterialTheme.typography.titleMedium)
        }

        if (kpis.lowStockProducts.isEmpty() && kpis.nearExpiryProducts.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = strings.noAlertsMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(kpis.lowStockProducts, key = { "low_${it.id}" }) { p ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isAr) p.nameAr else p.nameEn, fontWeight = FontWeight.SemiBold)
                            Text(strings.lowStockBadge, style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                        }
                        Text(
                            "${strings.stockRemaining}: ${FormatUtils.qty(p.stockQty, p.unitType, isAr)}",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            items(kpis.nearExpiryProducts, key = { "exp_${it.id}" }) { p ->
                val days = FormatUtils.daysUntil(p.expiryDateMillis) ?: 0
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isAr) p.nameAr else p.nameEn, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (days <= 0) strings.expired else String.format(strings.expiresInDays, days),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Text(
                            FormatUtils.qty(p.stockQty, p.unitType, isAr),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CollectCreditDialog(
    customer: CustomerEntity,
    settings: StoreSettingsEntity,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    var amountText by remember { mutableStateOf(customer.creditBalance.toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp)) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("${strings.collectPayment} — ${customer.name}", style = MaterialTheme.typography.titleLarge)
                Text(
                    FormatUtils.money(customer.creditBalance, settings, isAr),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(strings.expenseAmount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(strings.cancel) }
                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            if (amt > 0.0) onConfirm(amt)
                        }
                    ) {
                        Text(strings.confirm)
                    }
                }
            }
        }
    }
}
