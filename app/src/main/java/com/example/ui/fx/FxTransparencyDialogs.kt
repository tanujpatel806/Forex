package com.example.ui.fx

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.currency.CurrencyFormatter
import com.example.ui.theme.FxAmber
import com.example.ui.theme.FxBorder
import com.example.ui.theme.FxCyan
import com.example.ui.theme.FxEmerald
import com.example.ui.theme.FxEmeraldBright
import com.example.ui.theme.FxOnAccent
import com.example.ui.theme.FxRose
import com.example.ui.theme.FxSurface
import com.example.ui.theme.FxSurfaceElevated
import com.example.ui.theme.FxTextMuted
import com.example.ui.theme.FxTextPrimary
import com.example.ui.theme.FxTextSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily

const val FBIL_OFFICIAL_URL = "https://www.fbil.org.in"
const val RBI_OFFICIAL_URL = "https://www.rbi.org.in"

fun openOfficialExternalLink(context: Context, url: String, onError: (String) -> Unit) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        context.startActivity(intent)
    }.onFailure {
        onError("Could not open browser for $url")
    }
}

@Composable
fun DataSourcesDialog(
    lastUpdatedText: String,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FxSurface,
        icon = {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = FxCyan,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Data Sources & Disclaimer",
                style = MaterialTheme.typography.titleLarge,
                color = FxTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Clear Regulatory Disclaimer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(FxAmber.copy(alpha = 0.12f))
                        .border(1.dp, FxAmber.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "INDICATIVE RATES ONLY",
                        style = MaterialTheme.typography.labelSmall,
                        color = FxAmber
                    )
                    Text(
                        text = "Exchange rates shown are indicative mid-market reference rates for informational purposes only. This app is not affiliated with, endorsed by, or verified by the Reserve Bank of India (RBI) or FBIL.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FxTextSecondary
                    )
                }

                // Active Providers
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "LIVE DATA PROVIDERS",
                        style = MaterialTheme.typography.labelSmall,
                        color = FxTextMuted
                    )
                    SourceBullet(
                        title = "Open ER-API",
                        subtitle = "Spot rates for 160+ currencies • Updated $lastUpdatedText"
                    )
                    SourceBullet(
                        title = "Frankfurter (ECB)",
                        subtitle = "Historical 7D, 30D & 90D reference series"
                    )
                }

                HorizontalDivider(color = FxBorder)

                // Official INR Benchmark Reference Links
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "VERIFY OFFICIAL INR RATES",
                        style = MaterialTheme.typography.labelSmall,
                        color = FxEmeraldBright
                    )
                    Text(
                        text = "Since July 2018, FBIL publishes official daily INR reference rates on behalf of India's financial market.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FxTextMuted
                    )

                    OfficialLinkButton(
                        label = "FBIL Official Reference Rates",
                        urlLabel = "fbil.org.in",
                        accent = FxEmeraldBright,
                        onClick = { openOfficialExternalLink(context, FBIL_OFFICIAL_URL, onToast) },
                        modifier = Modifier.testTag("open_fbil_link_button")
                    )

                    OfficialLinkButton(
                        label = "Reserve Bank of India (RBI)",
                        urlLabel = "rbi.org.in",
                        accent = FxCyan,
                        onClick = { openOfficialExternalLink(context, RBI_OFFICIAL_URL, onToast) },
                        modifier = Modifier.testTag("open_rbi_link_button")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = FxEmerald, contentColor = FxOnAccent),
                modifier = Modifier.testTag("data_sources_close_button")
            ) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun SourceBullet(title: String, subtitle: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Public,
            contentDescription = null,
            tint = FxEmeraldBright,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(15.dp)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = FxTextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = FxTextMuted
            )
        }
    }
}

@Composable
private fun OfficialLinkButton(
    label: String,
    urlLabel: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(FxSurfaceElevated)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = FxTextPrimary
                )
                Text(
                    text = urlLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = accent
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = "Open $label",
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun CustomRateOverrideDialog(
    fromCode: String,
    toCode: String,
    liveRate: Double?,
    currentCustomRate: Double?,
    onApply: (Double) -> Unit,
    onResetToLive: () -> Unit,
    onDismiss: () -> Unit
) {
    var inputText by remember {
        mutableStateOf(
            when {
                currentCustomRate != null -> CurrencyFormatter.formatInputClean(currentCustomRate)
                liveRate != null -> CurrencyFormatter.formatInputClean(liveRate)
                else -> ""
            }
        )
    }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FxSurface,
        icon = {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = null,
                tint = FxCyan,
                modifier = Modifier.size(26.dp)
            )
        },
        title = {
            Text(
                text = "Custom Rate ($fromCode → $toCode)",
                style = MaterialTheme.typography.titleLarge,
                color = FxTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter an official FBIL/RBI reference rate or your bank's quoted rate to calculate exact conversions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FxTextMuted
                )

                if (liveRate != null) {
                    Text(
                        text = "Live mid-market: 1 $fromCode = ${CurrencyFormatter.formatRate(liveRate)} $toCode",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = FxEmeraldBright
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) {
                            inputText = cleaned
                            showError = false
                        }
                    },
                    prefix = {
                        Text(
                            text = "1 $fromCode = ",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            color = FxTextMuted
                        )
                    },
                    suffix = {
                        Text(
                            text = toCode,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = FxCyan
                        )
                    },
                    isError = showError,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FxCyan,
                        unfocusedBorderColor = FxBorder,
                        focusedTextColor = FxTextPrimary,
                        unfocusedTextColor = FxTextPrimary,
                        focusedContainerColor = FxSurfaceElevated,
                        unfocusedContainerColor = FxSurfaceElevated
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_rate_input")
                )

                if (showError) {
                    Text(
                        text = "Enter a valid positive exchange rate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FxRose
                    )
                }

                if (currentCustomRate != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    TextButton(
                        onClick = {
                            onResetToLive()
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_live_rate_button")
                    ) {
                        Text(
                            text = "Reset to Live Mid-Market Rate",
                            color = FxRose,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = inputText.toDoubleOrNull()
                    if (parsed == null || parsed <= 0.0 || !parsed.isFinite()) {
                        showError = true
                    } else {
                        onApply(parsed)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = FxCyan, contentColor = FxOnAccent),
                modifier = Modifier.testTag("apply_custom_rate_button")
            ) {
                Text("Use Rate", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = FxTextMuted)
            }
        }
    )
}
