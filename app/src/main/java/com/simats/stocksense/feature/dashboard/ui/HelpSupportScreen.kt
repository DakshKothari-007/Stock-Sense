package com.simats.stocksense.feature.dashboard.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simats.stocksense.BuildConfig
import com.simats.stocksense.R
import com.simats.stocksense.core.components.BoldButton
import com.simats.stocksense.core.components.BoldCard
import com.simats.stocksense.core.components.BoldTopBar
import com.simats.stocksense.core.theme.CardWhite
import com.simats.stocksense.core.theme.CreamBackground
import com.simats.stocksense.core.theme.InkDark
import com.simats.stocksense.core.theme.MainBlue
import com.simats.stocksense.core.theme.MutedInk
import com.simats.stocksense.core.theme.SoftLavender
import com.simats.stocksense.core.util.ResponsiveContainer
import com.simats.stocksense.core.util.rememberWindowSizeInfo

private data class FaqEntry(
    @StringRes val questionRes: Int,
    @StringRes val answerRes: Int
)

private val FAQ_ITEMS = listOf(
    FaqEntry(R.string.faq_q_add_product, R.string.faq_a_add_product),
    FaqEntry(R.string.faq_q_record_sale, R.string.faq_a_record_sale),
    FaqEntry(R.string.faq_q_import_csv, R.string.faq_a_import_csv),
    FaqEntry(R.string.faq_q_export_products, R.string.faq_a_export_products),
    FaqEntry(R.string.faq_q_insights_meaning, R.string.faq_a_insights_meaning),
    FaqEntry(R.string.faq_q_accept_recommendation, R.string.faq_a_accept_recommendation),
    FaqEntry(R.string.faq_q_bundle_billing, R.string.faq_a_bundle_billing),
    FaqEntry(R.string.faq_q_change_avatar, R.string.faq_a_change_avatar),
    FaqEntry(R.string.faq_q_reset_password, R.string.faq_a_reset_password),
    FaqEntry(R.string.faq_q_delete_account, R.string.faq_a_delete_account),
    FaqEntry(R.string.faq_q_shop_location, R.string.faq_a_shop_location)
)

private val PastelDarkInk = Color(0xFF0B1230)

@Composable
fun HelpSupportScreen(
    onBackClick: () -> Unit = {},
    onAskDukaanMitraClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val windowInfo = rememberWindowSizeInfo()
    val supportEmail = BuildConfig.SUPPORT_EMAIL.trim()
    var expandedIndex by remember { mutableStateOf<Int?>(null) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = CreamBackground
    ) {
        ResponsiveContainer(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            maxWidth = 640.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = windowInfo.horizontalPadding)
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                BoldTopBar(
                    title = stringResource(R.string.help_support_title),
                    subtitle = stringResource(R.string.help_support_subtitle),
                    onBackClick = onBackClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    // 1. Ask Dukaan Mitra Card (pastel background -> dark ink in both themes)
                    item(key = "ask_dukaan_mitra") {
                        BoldCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onAskDukaanMitraClick),
                            backgroundColor = SoftLavender,
                            borderColor = InkDark,
                            borderWidth = 2.dp,
                            shadowOffset = 4.dp,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = PastelDarkInk,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.help_ask_dukaan_mitra_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PastelDarkInk
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.help_ask_dukaan_mitra_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PastelDarkInk.copy(alpha = 0.85f),
                                    lineHeight = 18.sp
                                )
                                BoldButton(
                                    text = stringResource(R.string.help_ask_dukaan_mitra_cta),
                                    onClick = onAskDukaanMitraClick,
                                    isPrimary = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // 2. FAQ Section Header
                    item(key = "faq_header") {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.help_faq_section_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = MainBlue,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                    }

                    // Expandable FAQ Cards
                    itemsIndexed(FAQ_ITEMS, key = { _, item -> item.questionRes }) { index, item ->
                        val isExpanded = expandedIndex == index
                        BoldCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedIndex = if (isExpanded) null else index
                                },
                            backgroundColor = CardWhite,
                            borderColor = InkDark,
                            borderWidth = 2.dp,
                            shadowOffset = 3.dp,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(item.questionRes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InkDark,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = InkDark
                                    )
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        HorizontalDivider(
                                            color = InkDark.copy(alpha = 0.15f),
                                            thickness = 1.dp
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = stringResource(item.answerRes),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedInk,
                                            lineHeight = 19.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Contact Support (hidden when SUPPORT_EMAIL is empty)
                    if (supportEmail.isNotEmpty()) {
                        item(key = "contact_support") {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.help_contact_section_title),
                                style = MaterialTheme.typography.labelSmall,
                                color = MainBlue,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                BoldButton(
                                    onClick = {
                                        launchSupportEmail(
                                            context = context,
                                            supportEmail = supportEmail,
                                            subject = null,
                                            body = null
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    isPrimary = false
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Email,
                                        contentDescription = null,
                                        tint = InkDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.help_email_support),
                                        fontWeight = FontWeight.Bold,
                                        color = InkDark
                                    )
                                }

                                val reportSubject = stringResource(R.string.help_report_subject)
                                BoldButton(
                                    onClick = {
                                        val body = buildString {
                                            appendLine("App version: ${BuildConfig.VERSION_NAME}")
                                            appendLine("Android version: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                                            appendLine("Device model: ${Build.MANUFACTURER} ${Build.MODEL}")
                                        }
                                        launchSupportEmail(
                                            context = context,
                                            supportEmail = supportEmail,
                                            subject = reportSubject,
                                            body = body
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    isPrimary = false
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BugReport,
                                        contentDescription = null,
                                        tint = InkDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.help_report_problem),
                                        fontWeight = FontWeight.Bold,
                                        color = InkDark
                                    )
                                }
                            }
                        }
                    }

                    // 4. App Version Footer
                    item(key = "app_version") {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.help_app_version_format, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

private fun launchSupportEmail(
    context: Context,
    supportEmail: String,
    subject: String?,
    body: String?
) {
    val uriBuilder = StringBuilder("mailto:${Uri.encode(supportEmail)}")
    val queryParts = mutableListOf<String>()
    if (!subject.isNullOrBlank()) {
        queryParts.add("subject=${Uri.encode(subject)}")
    }
    if (!body.isNullOrBlank()) {
        queryParts.add("body=${Uri.encode(body)}")
    }
    if (queryParts.isNotEmpty()) {
        uriBuilder.append("?").append(queryParts.joinToString("&"))
    }

    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse(uriBuilder.toString()))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, context.getString(R.string.help_no_mail_app), Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        Toast.makeText(context, context.getString(R.string.help_no_mail_app), Toast.LENGTH_SHORT).show()
    }
}
