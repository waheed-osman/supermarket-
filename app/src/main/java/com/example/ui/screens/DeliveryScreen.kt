package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.dao.SaleOrderWithItems
import com.example.data.local.entity.StoreSettingsEntity
import com.example.i18n.FormatUtils
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.CourierCustodySummary

@Composable
fun DeliveryScreen(
    settings: StoreSettingsEntity,
    orders: List<SaleOrderWithItems>,
    courierSummaries: List<CourierCustodySummary>,
    onUpdateDeliveryStatus: (Long, String) -> Unit,
    onSettleCourierCustody: (Long) -> Unit,
    onViewReceipt: (SaleOrderWithItems) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    var section by remember { mutableStateOf(0) } // 0 = Active, 1 = Completed, 2 = Custody

    val deliveryOrders = remember(orders) {
        orders.filter { it.order.orderType == "DELIVERY" }
    }
    val activeOrders = remember(deliveryOrders) {
        deliveryOrders.filter {
            it.order.deliveryStatus == "PREPARING" || it.order.deliveryStatus == "OUT_FOR_DELIVERY"
        }
    }
    val completedOrders = remember(deliveryOrders) {
        deliveryOrders.filter {
            it.order.deliveryStatus == "DELIVERED_COLLECTED" || it.order.deliveryStatus == "CANCELLED"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = section == 0,
                onClick = { section = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 3)
            ) { Text("${strings.activeDeliveries} (${activeOrders.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            SegmentedButton(
                selected = section == 1,
                onClick = { section = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 3)
            ) { Text(strings.completedDeliveries, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            SegmentedButton(
                selected = section == 2,
                onClick = { section = 2 },
                shape = SegmentedButtonDefaults.itemShape(2, 3)
            ) { Text(strings.courierCustody, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }

        if (section == 2) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(courierSummaries, key = { it.courier.id }) { summary ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.DeliveryDining, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isAr) summary.courier.nameAr else summary.courier.nameEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "${strings.activeDeliveries}: ${summary.activeOutCount}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(strings.unsettledCash, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        FormatUtils.money(summary.unsettledCash, settings, isAr),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (summary.unsettledCash > 0) StatusWarning else StatusSuccess
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(strings.settledCash, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        FormatUtils.money(summary.settledCash, settings, isAr),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            if (summary.unsettledCash > 0.0) {
                                Button(
                                    onClick = { onSettleCourierCustody(summary.courier.id) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.settleShiftCash)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val list = if (section == 0) activeOrders else completedOrders
            if (list.isEmpty()) {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Text(
                        text = strings.noDeliveryOrders,
                        modifier = Modifier.padding(20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(list, key = { it.order.id }) { item ->
                        val order = item.order
                        val statusLabel = when (order.deliveryStatus) {
                            "PREPARING" -> strings.statusPreparing
                            "OUT_FOR_DELIVERY" -> strings.statusOutForDelivery
                            "DELIVERED_COLLECTED" -> strings.statusDeliveredCollected
                            else -> strings.statusCancelled
                        }
                        val statusBg = when (order.deliveryStatus) {
                            "PREPARING" -> MaterialTheme.colorScheme.secondaryContainer
                            "OUT_FOR_DELIVERY" -> MaterialTheme.colorScheme.tertiaryContainer
                            "DELIVERED_COLLECTED" -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.errorContainer
                        }

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${order.invoiceNumber} • ${order.customerName.ifBlank { "-" }}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(shape = RoundedCornerShape(8.dp), color = statusBg) {
                                        Text(
                                            statusLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (order.deliveryAddress.isNotBlank()) {
                                    Text("${order.customerPhone} • ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "${strings.assignCourier}: ${order.courierName.ifBlank { strings.noCourierSelected }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        FormatUtils.money(order.grandTotal, settings, isAr),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(onClick = { onViewReceipt(item) }) {
                                        Icon(Icons.Default.Receipt, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.receiptTitle)
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    if (order.deliveryStatus == "PREPARING") {
                                        OutlinedButton(onClick = { onUpdateDeliveryStatus(order.id, "CANCELLED") }) {
                                            Text(strings.cancelOrder)
                                        }
                                        Button(onClick = { onUpdateDeliveryStatus(order.id, "OUT_FOR_DELIVERY") }) {
                                            Text(strings.moveToOutForDelivery)
                                        }
                                    } else if (order.deliveryStatus == "OUT_FOR_DELIVERY") {
                                        OutlinedButton(onClick = { onUpdateDeliveryStatus(order.id, "CANCELLED") }) {
                                            Text(strings.cancelOrder)
                                        }
                                        Button(onClick = { onUpdateDeliveryStatus(order.id, "DELIVERED_COLLECTED") }) {
                                            Text(strings.markDeliveredCollected)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
