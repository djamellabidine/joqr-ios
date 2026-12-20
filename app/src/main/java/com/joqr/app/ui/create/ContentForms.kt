// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.ui.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Subject
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.joqr.app.domain.model.QrContent
import com.joqr.app.domain.model.WifiEncryption
import com.joqr.app.domain.model.isValidLatitude
import com.joqr.app.domain.model.isValidLongitude
import com.joqr.app.ui.components.AnimatedHint
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContentForm(content: QrContent, onChange: (QrContent) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (content) {
            is QrContent.Url -> {
                val trimmed = content.url.trim()
                val needsScheme = trimmed.isNotEmpty() &&
                    !trimmed.startsWith("http://", ignoreCase = true) &&
                    !trimmed.startsWith("https://", ignoreCase = true)
                StudioTextField(
                    value = content.url,
                    onValueChange = { onChange(content.copy(url = it)) },
                    label = "Website URL",
                    placeholder = "https://example.com",
                    leadingIcon = Icons.Rounded.Language,
                    keyboardType = KeyboardType.Uri
                )
                if (needsScheme) {
                    AssistChip(
                        onClick = { onChange(content.copy(url = "https://$trimmed")) },
                        label = { Text("Add https:// prefix") }
                    )
                }
            }
            is QrContent.Text -> StudioTextField(
                value = content.text,
                onValueChange = { onChange(content.copy(text = it)) },
                label = "Text or message",
                leadingIcon = Icons.Rounded.TextFields,
                singleLine = false,
                minLines = 4
            )
            is QrContent.Wifi -> {
                var showPassword by remember { mutableStateOf(false) }
                StudioTextField(
                    value = content.ssid,
                    onValueChange = { onChange(content.copy(ssid = it)) },
                    label = "Network name (SSID)",
                    leadingIcon = Icons.Rounded.Wifi
                )
                if (content.encryption != WifiEncryption.NONE) {
                    OutlinedTextField(
                        value = content.password,
                        onValueChange = { onChange(content.copy(password = it)) },
                        label = { Text("Password") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text("Encryption", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    WifiEncryption.entries.forEach { enc ->
                        FilterChip(
                            selected = content.encryption == enc,
                            onClick = { onChange(content.copy(encryption = enc)) },
                            label = { Text(enc.label) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Hidden network", modifier = Modifier.weight(1f))
                    Switch(checked = content.hidden, onCheckedChange = { onChange(content.copy(hidden = it)) })
                }
            }
            is QrContent.VCard -> {
                StudioTextField(content.name, { onChange(content.copy(name = it)) }, "Full name", leadingIcon = Icons.Rounded.Person)
                StudioTextField(content.organization, { onChange(content.copy(organization = it)) }, "Company", leadingIcon = Icons.Rounded.Business)
                StudioTextField(content.title, { onChange(content.copy(title = it)) }, "Job title", leadingIcon = Icons.Rounded.Badge)
                StudioTextField(content.phone, { onChange(content.copy(phone = it)) }, "Phone", leadingIcon = Icons.Rounded.Phone, keyboardType = KeyboardType.Phone)
                StudioTextField(content.email, { onChange(content.copy(email = it)) }, "Email", leadingIcon = Icons.Rounded.Email, keyboardType = KeyboardType.Email)
                StudioTextField(content.website, { onChange(content.copy(website = it)) }, "Website", leadingIcon = Icons.Rounded.Language, keyboardType = KeyboardType.Uri)
                StudioTextField(content.note, { onChange(content.copy(note = it)) }, "Note", leadingIcon = Icons.Rounded.Notes, singleLine = false, minLines = 2)
            }
            is QrContent.Email -> {
                StudioTextField(content.address, { onChange(content.copy(address = it)) }, "Recipient", leadingIcon = Icons.Rounded.Email, keyboardType = KeyboardType.Email)
                StudioTextField(content.subject, { onChange(content.copy(subject = it)) }, "Subject", leadingIcon = Icons.Rounded.Subject)
                StudioTextField(content.body, { onChange(content.copy(body = it)) }, "Message", leadingIcon = Icons.Rounded.Message, singleLine = false, minLines = 3)
            }
            is QrContent.Phone -> StudioTextField(
                value = content.number,
                onValueChange = { onChange(content.copy(number = it)) },
                label = "Phone number",
                leadingIcon = Icons.Rounded.Phone,
                keyboardType = KeyboardType.Phone
            )
            is QrContent.Sms -> {
                StudioTextField(content.number, { onChange(content.copy(number = it)) }, "Phone number", leadingIcon = Icons.Rounded.Phone, keyboardType = KeyboardType.Phone)
                StudioTextField(content.message, { onChange(content.copy(message = it)) }, "Message", leadingIcon = Icons.Rounded.Message, singleLine = false, minLines = 3)
            }
            is QrContent.Geo -> {
                var latText by remember { mutableStateOf(content.latitude.toString()) }
                var lonText by remember { mutableStateOf(content.longitude.toString()) }

                LaunchedEffect(content.latitude) {
                    if (latText.toDoubleOrNull() != content.latitude && latText != "-" && latText != "." && latText.isNotEmpty()) {
                        latText = content.latitude.toString()
                    }
                }
                LaunchedEffect(content.longitude) {
                    if (lonText.toDoubleOrNull() != content.longitude && lonText != "-" && lonText != "." && lonText.isNotEmpty()) {
                        lonText = content.longitude.toString()
                    }
                }

                val parsedLat = latText.toDoubleOrNull()
                val parsedLon = lonText.toDoubleOrNull()
                val latInvalid = latText.isNotBlank() && (parsedLat == null || !parsedLat.isValidLatitude())
                val lonInvalid = lonText.isNotBlank() && (parsedLon == null || !parsedLon.isValidLongitude())

                StudioTextField(
                    value = latText,
                    onValueChange = { input ->
                        latText = input
                        input.toDoubleOrNull()?.let { onChange(content.copy(latitude = it)) }
                    },
                    label = "Latitude (-90 to 90)",
                    leadingIcon = Icons.Rounded.LocationOn,
                    isError = latInvalid
                )
                AnimatedHint(latInvalid, "Enter a valid latitude between -90 and 90")

                StudioTextField(
                    value = lonText,
                    onValueChange = { input ->
                        lonText = input
                        input.toDoubleOrNull()?.let { onChange(content.copy(longitude = it)) }
                    },
                    label = "Longitude (-180 to 180)",
                    leadingIcon = Icons.Rounded.LocationOn,
                    isError = lonInvalid
                )
                AnimatedHint(lonInvalid, "Enter a valid longitude between -180 and 180")

                StudioTextField(
                    value = content.label,
                    onValueChange = { onChange(content.copy(label = it)) },
                    label = "Label (optional)",
                    leadingIcon = Icons.Rounded.Badge
                )
            }
            is QrContent.Event -> {
                StudioTextField(content.title, { onChange(content.copy(title = it)) }, "Event title", leadingIcon = Icons.Rounded.CalendarMonth)
                StudioTextField(content.startUtc, { onChange(content.copy(startUtc = it)) }, "Start (UTC) e.g. 20261225T090000Z", leadingIcon = Icons.Rounded.CalendarMonth)
                StudioTextField(content.endUtc, { onChange(content.copy(endUtc = it)) }, "End (UTC) e.g. 20261225T100000Z", leadingIcon = Icons.Rounded.CalendarMonth)
                AssistChip(
                    onClick = {
                        val fmt = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)
                        val now = Instant.now()
                        onChange(content.copy(startUtc = fmt.format(now), endUtc = fmt.format(now.plusSeconds(3600))))
                    },
                    label = { Text("Fill current UTC (+1h)") }
                )
                StudioTextField(content.location, { onChange(content.copy(location = it)) }, "Location", leadingIcon = Icons.Rounded.LocationOn)
                StudioTextField(content.description, { onChange(content.copy(description = it)) }, "Description", leadingIcon = Icons.Rounded.Notes, singleLine = false, minLines = 2)
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun StudioTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isError: Boolean = false
) {
    val bgLum = MaterialTheme.colorScheme.background
    val isLight = (0.299f * bgLum.red + 0.587f * bgLum.green + 0.114f * bgLum.blue) >= 0.35f
    val fieldBg = if (isLight) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = leadingIcon?.let { icon -> { Icon(icon, contentDescription = null) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = singleLine,
        minLines = minLines,
        isError = isError,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = fieldBg,
            unfocusedContainerColor = fieldBg,
            disabledContainerColor = fieldBg,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isLight) 0.18f else 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
