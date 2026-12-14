package com.example.ui.components

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.dao.SaleOrderWithItems
import com.example.data.local.entity.StoreSettingsEntity
import com.example.i18n.FormatUtils
import com.example.i18n.LocalAppStrings

@Composable
fun ReceiptDialog(
    orderWithItems: SaleOrderWithItems,
    settings: StoreSettingsEntity,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isAr = strings.isArabic
    val order = orderWithItems.order
    val storeName = if (isAr) settings.storeNameAr else settings.storeNameEn
    val branch = if (isAr) settings.branchNameAr else settings.branchNameEn
    val tagline = if (isAr) settings.taglineAr else settings.taglineEn
    val footer = if (isAr) settings.receiptFooterAr else settings.receiptFooterEn

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.receiptTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = strings.close)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = storeName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = branch,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (tagline.isNotBlank()) {
                        Text(
                            text = tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${strings.invoiceNo} ${order.invoiceNumber}", fontWeight = FontWeight.SemiBold)
                        Text(FormatUtils.dateTime(order.createdAt, isAr), style = MaterialTheme.typography.bodySmall)
                    }
                    if (order.customerName.isNotBlank()) {
                        Text("${strings.customerName}: ${order.customerName}", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (order.customerPhone.isNotBlank()) {
                        Text("${strings.customerPhone}: ${order.customerPhone}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (order.deliveryAddress.isNotBlank()) {
                        Text("${strings.deliveryAddress}: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (order.courierName.isNotBlank()) {
                        Text("${strings.assignCourier}: ${order.courierName}", style = MaterialTheme.typography.bodySmall)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                    orderWithItems.items.forEach { item ->
                        val itemName = if (isAr) item.productNameAr else item.productNameEn
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(itemName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "${FormatUtils.qty(item.quantity, item.unitType, isAr)} × ${FormatUtils.money(item.unitPrice, settings, isAr)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                FormatUtils.money(item.lineTotal, settings, isAr),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                    ReceiptSummaryRow(strings.subtotal, FormatUtils.money(order.subtotal, settings, isAr))
                    if (order.discountAmount > 0.0) {
                        ReceiptSummaryRow(strings.discount, "-${FormatUtils.money(order.discountAmount, settings, isAr)}")
                    }
                    if (order.deliveryFee > 0.0) {
                        ReceiptSummaryRow(strings.deliveryFee, FormatUtils.money(order.deliveryFee, settings, isAr))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.grandTotal, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            FormatUtils.money(order.grandTotal, settings, isAr),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (order.returnedAmount > 0.0) {
                        ReceiptSummaryRow(strings.returnedLabel, "-${FormatUtils.money(order.returnedAmount, settings, isAr)}")
                    }
                    val payLabel = when (order.paymentMethod) {
                        "CREDIT" -> strings.payCredit
                        "WALLET" -> strings.payWallet
                        else -> strings.payCash
                    }
                    ReceiptSummaryRow(strings.paymentMethod, payLabel)

                    if (footer.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = footer,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val text = FormatUtils.buildReceiptText(orderWithItems, settings, strings)
                            FormatUtils.shareText(context, "${strings.receiptTitle} ${order.invoiceNumber}", text)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_receipt_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.shareReceipt)
                    }
                    Button(
                        onClick = {
                            val text = FormatUtils.buildReceiptText(orderWithItems, settings, strings)
                            printReceiptText(context, "${strings.receiptTitle} ${order.invoiceNumber}", text, isAr)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("print_receipt_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.printReceipt)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

private fun printReceiptText(context: Context, jobName: String, text: String, isArabic: Boolean) {
    val webView = WebView(context)
    val dir = if (isArabic) "rtl" else "ltr"
    val escaped = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\n", "<br/>")
    val html = """
        <!DOCTYPE html>
        <html dir="$dir">
        <body style="font-family: monospace; font-size: 13px; padding: 16px;">
        $escaped
        </body>
        </html>
    """.trimIndent()
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            val adapter = webView.createPrintDocumentAdapter(jobName)
            printManager?.print(jobName, adapter, PrintAttributes.Builder().build())
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}
