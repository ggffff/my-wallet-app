package com.example.ui.subscription

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CountdownParts
import com.example.data.model.SubscriptionSnapshotState
import com.example.data.model.SubscriptionTimeUtils
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.PureWhite
import com.example.util.AppLanguage
import com.example.util.LimitedFeatureType
import com.example.util.LocalAppLanguage
import com.example.util.SubscriptionConfig
import kotlinx.coroutines.delay
import java.util.Locale

object SubscriptionPalette {
    val DeepNavy = Color(0xFF060D1E)
    val CardNavy = Color(0xFF0F1E3D)
    val ElevatedNavy = Color(0xFF15284F)
    val ElectricBlue = Color(0xFF0070F3)
    val RoyalBlue = Color(0xFF2563EB)
    val NeonCyan = Color(0xFF38BDF8)
    val BrightCyan = Color(0xFF00E5FF)
    val GoldLight = Color(0xFFFDE047)
    val GoldPrimary = Color(0xFFF59E0B)
    val GoldDeep = Color(0xFFD97706)
    val EmeraldActive = Color(0xFF10B981)
    val WhatsAppGreen = Color(0xFF16A34A)
    val ExpiredRed = Color(0xFFEF4444)

    val GoldGradient = Brush.horizontalGradient(
        listOf(Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFD97706))
    )

    val CyanBlueGradient = Brush.horizontalGradient(
        listOf(Color(0xFF0052FE), Color(0xFF0284C7), Color(0xFF00E5FF))
    )

    val GoldCyanBorderBrush = Brush.linearGradient(
        listOf(
            Color(0xFFFDE047).copy(alpha = 0.85f),
            Color(0xFF38BDF8).copy(alpha = 0.65f),
            Color(0xFFF59E0B).copy(alpha = 0.85f)
        )
    )

    val HeroNavyCardBrush = Brush.linearGradient(
        listOf(
            Color(0xFF0D1D3E),
            Color(0xFF09142E),
            Color(0xFF122652)
        )
    )
}

@Composable
fun rememberLiveCountdown(
    subscriptionState: SubscriptionSnapshotState
): CountdownParts {
    var deviceTick by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(subscriptionState.subscription?.expiresAtMillis, subscriptionState.serverClockOffsetMillis) {
        while (true) {
            deviceTick = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val expiresAt = subscriptionState.subscription?.expiresAtMillis ?: 0L
    val trustedNow = subscriptionState.trustedCurrentTimeMillis(deviceTick)
    return SubscriptionTimeUtils.calculateCountdown(expiresAt, trustedNow)
}

@Composable
fun LiveCountdownGrid(
    countdown: CountdownParts,
    isDark: Boolean,
    isBangla: Boolean,
    modifier: Modifier = Modifier
) {
    val tileBg = if (isDark) SubscriptionPalette.ElevatedNavy else Color(0xFFF0F6FF)
    val tileBorder = if (countdown.isExpired) {
        SubscriptionPalette.ExpiredRed.copy(alpha = 0.55f)
    } else if (isDark) {
        SubscriptionPalette.NeonCyan.copy(alpha = 0.45f)
    } else {
        Color(0xFF93C5FD)
    }
    val valueColor = when {
        countdown.isExpired -> SubscriptionPalette.ExpiredRed
        isDark -> SubscriptionPalette.GoldLight
        else -> SubscriptionPalette.RoyalBlue
    }
    val labelColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)

    val items = listOf(
        String.format(Locale.US, "%02d", countdown.days) to (if (isBangla) "দিন" else "DAYS"),
        String.format(Locale.US, "%02d", countdown.hours) to (if (isBangla) "ঘণ্টা" else "HOURS"),
        String.format(Locale.US, "%02d", countdown.minutes) to (if (isBangla) "মিনিট" else "MIN"),
        String.format(Locale.US, "%02d", countdown.seconds) to (if (isBangla) "সেকেন্ড" else "SEC")
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (num, label) ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tileBg)
                    .border(1.2.dp, tileBorder, RoundedCornerShape(16.dp))
                    .padding(vertical = 12.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = num,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 24.sp
                        ),
                        color = valueColor,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp
                        ),
                        color = labelColor,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun PremiumCrownBadge(
    sizeDp: Int = 52
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(SubscriptionPalette.GoldGradient)
            .border(2.dp, SubscriptionPalette.GoldLight.copy(alpha = 0.9f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.WorkspacePremium,
            contentDescription = "Premium Crown",
            tint = Color(0xFF451A03),
            modifier = Modifier.size((sizeDp * 0.56f).dp)
        )
    }
}

@Composable
fun StatusPillBadge(
    text: String,
    accentColor: Color,
    isDark: Boolean
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = accentColor.copy(alpha = if (isDark) 0.18f else 0.12f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = if (isDark) accentColor else accentColor.copy(alpha = 0.95f)
            )
        }
    }
}

@Composable
fun FreeLimitReachedDialog(
    feature: LimitedFeatureType,
    isGuest: Boolean,
    onDismiss: () -> Unit,
    onPrimaryAction: () -> Unit
) {
    val isDark = LocalAppTheme.current.isDark
    val isBangla = LocalAppLanguage.current == AppLanguage.BANGLADESH

    val featureNameEn = when (feature) {
        LimitedFeatureType.ACCOUNTS -> "Accounts"
        LimitedFeatureType.TRANSACTIONS -> "Transactions"
        LimitedFeatureType.GOALS -> "Savings Goals"
        LimitedFeatureType.BILLS -> "Bills"
        LimitedFeatureType.DEBTS -> "Debts & Loans"
        LimitedFeatureType.HABITS -> "Routines & Habits"
    }
    val featureNameBn = when (feature) {
        LimitedFeatureType.ACCOUNTS -> "অ্যাকাউন্ট"
        LimitedFeatureType.TRANSACTIONS -> "লেনদেন"
        LimitedFeatureType.GOALS -> "সঞ্চয় লক্ষ্য"
        LimitedFeatureType.BILLS -> "বিল"
        LimitedFeatureType.DEBTS -> "দেনা-পাওনা"
        LimitedFeatureType.HABITS -> "রুটিন ও অভ্যাস"
    }

    val title = if (isBangla) {
        if (isGuest) "গেস্ট সীমা পূর্ণ হয়েছে (${feature.limit}/${feature.limit})"
        else "ফ্রি অ্যাকাউন্ট সীমা পূর্ণ (${feature.limit}/${feature.limit})"
    } else {
        if (isGuest) "Guest Session Limit Reached (${feature.limit}/${feature.limit})"
        else "Free Account Limit Reached (${feature.limit}/${feature.limit})"
    }

    val message = if (isBangla) {
        if (isGuest) {
            "গেস্ট মোডে সর্বোচ্চ ${feature.limit}টি $featureNameBn অস্থায়ীভাবে যোগ করা যায় এবং অ্যাপ থেকে বের হলে সব মুছে যায়। সব হিসাব স্থায়ীভাবে সেভ রাখতে ও ৭ দিনের ফ্রি ট্রায়ালে আনলিমিটেড ব্যবহার করতে Gmail দিয়ে লগইন করুন।"
        } else {
            "আপনার Gmail অ্যাকাউন্টে আগের সব $featureNameBn সুরক্ষিতভাবে সেভ করা আছে। কিন্তু ফ্রি ভার্সনে সর্বোচ্চ ${feature.limit}টি $featureNameBn যোগ করা যায়। আনলিমিটেড হিসাবের জন্য ১-বছরের প্রিমিয়াম (${SubscriptionConfig.YEARLY_PRICE_DISPLAY}) নিন।"
        }
    } else {
        if (isGuest) {
            "Guest sessions do not save data after you exit the app and allow up to ${feature.limit} temporary $featureNameEn. Sign in with Gmail to permanently save your records and unlock unlimited entries with a 7-Day Free Trial."
        } else {
            "Your existing $featureNameEn stay safely saved in your Gmail account, while free accounts allow up to ${feature.limit} $featureNameEn. Upgrade to 1-Year Premium (${SubscriptionConfig.YEARLY_PRICE_DISPLAY}) for unlimited tracking."
        }
    }

    val ctaLabel = if (isBangla) {
        if (isGuest) "Gmail দিয়ে লগইন করুন" else "প্রিমিয়াম নিন (${SubscriptionConfig.YEARLY_PRICE_DISPLAY})"
    } else {
        if (isGuest) "Sign in with Gmail" else "Upgrade (${SubscriptionConfig.YEARLY_PRICE_DISPLAY})"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) SubscriptionPalette.CardNavy else PureWhite,
        titleContentColor = if (isDark) PureWhite else Color(0xFF080F20),
        textContentColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isGuest) SubscriptionPalette.RoyalBlue.copy(alpha = 0.16f)
                        else SubscriptionPalette.GoldPrimary.copy(alpha = 0.18f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isGuest) Icons.Default.Lock else Icons.Default.WorkspacePremium,
                    contentDescription = null,
                    tint = if (isGuest) {
                        if (isDark) SubscriptionPalette.NeonCyan else SubscriptionPalette.RoyalBlue
                    } else {
                        SubscriptionPalette.GoldPrimary
                    },
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = onPrimaryAction,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isGuest) SubscriptionPalette.RoyalBlue else SubscriptionPalette.GoldPrimary,
                    contentColor = if (isGuest) PureWhite else Color(0xFF1F1202)
                ),
                modifier = Modifier.testTag("upgrade_limit_primary_button")
            ) {
                Text(
                    text = ctaLabel,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("upgrade_limit_dismiss_button")
            ) {
                Text(
                    text = if (isBangla) "বন্ধ করুন" else "Close",
                    color = if (isDark) SubscriptionPalette.NeonCyan else SubscriptionPalette.RoyalBlue,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        modifier = Modifier.testTag("free_limit_reached_dialog")
    )
}
