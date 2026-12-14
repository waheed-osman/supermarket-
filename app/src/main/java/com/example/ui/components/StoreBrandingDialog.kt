package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.entity.StoreSettingsEntity
import com.example.i18n.LocalAppStrings

@Composable
fun StoreBrandingDialog(
    settings: StoreSettingsEntity,
    onSave: (StoreSettingsEntity) -> Unit,
    onToggleLanguage: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var storeEn by remember(settings) { mutableStateOf(settings.storeNameEn) }
    var storeAr by remember(settings) { mutableStateOf(settings.storeNameAr) }
    var branchEn by remember(settings) { mutableStateOf(settings.branchNameEn) }
    var branchAr by remember(settings) { mutableStateOf(settings.branchNameAr) }
    var taglineEn by remember(settings) { mutableStateOf(settings.taglineEn) }
    var taglineAr by remember(settings) { mutableStateOf(settings.taglineAr) }
    var currencyEn by remember(settings) { mutableStateOf(settings.currencyEn) }
    var currencyAr by remember(settings) { mutableStateOf(settings.currencyAr) }
    var deliveryFee by remember(settings) { mutableStateOf(settings.defaultDeliveryFee.toString()) }
    var footerEn by remember(settings) { mutableStateOf(settings.receiptFooterEn) }
    var footerAr by remember(settings) { mutableStateOf(settings.receiptFooterAr) }
    var isDark by remember(settings) { mutableStateOf(settings.isDarkTheme) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.editStoreBranding,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onToggleLanguage,
                        modifier = Modifier.testTag("dialog_language_toggle")
                    ) {
                        Text(strings.languageToggleLabel)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.darkMode, style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = isDark,
                        onCheckedChange = { isDark = it },
                        modifier = Modifier.testTag("dark_theme_switch")
                    )
                }

                OutlinedTextField(
                    value = storeEn,
                    onValueChange = { storeEn = it },
                    label = { Text(strings.storeNameEn) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = storeAr,
                    onValueChange = { storeAr = it },
                    label = { Text(strings.storeNameAr) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = branchEn,
                    onValueChange = { branchEn = it },
                    label = { Text(strings.branchNameEn) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = branchAr,
                    onValueChange = { branchAr = it },
                    label = { Text(strings.branchNameAr) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = taglineEn,
                    onValueChange = { taglineEn = it },
                    label = { Text(strings.taglineEn) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = taglineAr,
                    onValueChange = { taglineAr = it },
                    label = { Text(strings.taglineAr) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currencyEn,
                        onValueChange = { currencyEn = it },
                        label = { Text(strings.currencyEn) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = currencyAr,
                        onValueChange = { currencyAr = it },
                        label = { Text(strings.currencyAr) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = deliveryFee,
                    onValueChange = { deliveryFee = it },
                    label = { Text(strings.defaultDeliveryFeeLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = footerEn,
                    onValueChange = { footerEn = it },
                    label = { Text(strings.receiptFooterEn) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = footerAr,
                    onValueChange = { footerAr = it },
                    label = { Text(strings.receiptFooterAr) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.cancel)
                    }
                    Button(
                        onClick = {
                            onSave(
                                settings.copy(
                                    storeNameEn = storeEn.ifBlank { settings.storeNameEn },
                                    storeNameAr = storeAr.ifBlank { settings.storeNameAr },
                                    branchNameEn = branchEn.ifBlank { settings.branchNameEn },
                                    branchNameAr = branchAr.ifBlank { settings.branchNameAr },
                                    taglineEn = taglineEn,
                                    taglineAr = taglineAr,
                                    currencyEn = currencyEn.ifBlank { "AED" },
                                    currencyAr = currencyAr.ifBlank { "د.إ" },
                                    defaultDeliveryFee = deliveryFee.toDoubleOrNull() ?: settings.defaultDeliveryFee,
                                    receiptFooterEn = footerEn,
                                    receiptFooterAr = footerAr,
                                    isDarkTheme = isDark
                                )
                            )
                            onDismiss()
                        },
                        modifier = Modifier.testTag("save_branding_button")
                    ) {
                        Text(strings.save)
                    }
                }
            }
        }
    }
}
