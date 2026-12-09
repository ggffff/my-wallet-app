package com.example.ui.subscription

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SubscriptionPlanType
import com.example.data.model.SubscriptionSnapshotState
import com.example.data.model.SubscriptionTimeUtils
import com.example.ui.motion.bounceClick
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.PureWhite
import com.example.util.AppLanguage
import com.example.util.LocalAppLanguage
import com.example.util.SubscriptionConfig

@Composable
fun SubscriptionStatusScreen(
    subscriptionState: SubscriptionSnapshotState,
    verifiedEmail: String,
    userId: String,
    isRefreshing: Boolean,
    onRefreshFromServer: () -> Unit,
    onOpenPremiumMembership: () -> Unit,
    onRequireGoogleSignIn: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalAppTheme.current.isDark
    val language = LocalAppLanguage.current
    val isBangla = language == AppLanguage.BANGLADESH

    val cardBg = if (isDark) SubscriptionPalette.CardNavy else PureWhite
    val elevatedBg = if (isDark) SubscriptionPalette.ElevatedNavy else Color(0xFFF0F6FF)
    val textPrimary = if (isDark) PureWhite else Color(0xFF080F20)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val borderStroke = if (isDark) Color(0xFF1E3566) else Color(0xFFCBD5E1)

    val countdown = rememberLiveCountdown(subscriptionState)
    val sub = subscriptionState.subscription
    val isActive = !subscriptionState.isGuest && !countdown.isExpired && sub != null
    val isYearlyPremium = sub?.resolvedPlanType == SubscriptionPlanType.PREMIUM_YEARLY && isActive
    val isFreeTrial = sub?.resolvedPlanType == SubscriptionPlanType.FREE_TRIAL

    val progress = if (sub != null) {
        SubscriptionTimeUtils.calculateRemainingProgress(
            startedAtMillis = sub.startedAtMillis,
            expiresAtMillis = sub.expiresAtMillis,
            currentTimeMillis = subscriptionState.trustedCurrentTimeMillis()
        )
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("subscription_status_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. STATUS HERO CARD
            item(key = "status_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            if (isDark) SubscriptionPalette.HeroNavyCardBrush
                            else Brush.linearGradient(
                                listOf(Color(0xFFFFFFFF), Color(0xFFF0F9FF), Color(0xFFFFFBEB))
                            )
                        )
                        .border(1.5.dp, SubscriptionPalette.GoldCyanBorderBrush, RoundedCornerShape(26.dp))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                PremiumCrownBadge(sizeDp = 50)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = when {
                                            subscriptionState.isGuest ->
                                                if (isBangla) "অ্যাকাউন্ট লগইন প্রয়োজন" else "Sign In Required"
                                            isYearlyPremium ->
                                                if (isBangla) "১-বছরের প্রিমিয়াম মেম্বার" else "1-Year Premium"
                                            isFreeTrial && isActive ->
                                                if (isBangla) "৭ দিনের ফ্রি ট্রায়াল" else "7-Day Free Trial"
                                            else ->
                                                if (isBangla) "মেয়াদোত্তীর্ণ প্ল্যান" else "Plan Expired"
                                        },
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 21.sp
                                        ),
                                        color = textPrimary
                                    )
                                    Text(
                                        text = if (isYearlyPremium) {
                                            if (isBangla) "৳৪৯ বার্ষিক প্রিমিয়াম সক্রিয়" else "৳49 Annual Pass Active"
                                        } else if (isActive) {
                                            if (isBangla) "বিনামূল্যে ট্রায়াল চলছে" else "Complimentary Trial Period"
                                        } else if (subscriptionState.isGuest) {
                                            if (isBangla) "ট্রায়াল ও প্রিমিয়াম সিঙ্ক করতে Google লগইন করুন"
                                            else "Sign in with Google to sync trial & premium"
                                        } else {
                                            if (isBangla) "১-বছরের প্রিমিয়ামে আপগ্রেড করুন (৳৪৯)"
                                            else "Upgrade to 1-Year Premium for ৳49 ONLY"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isDark) SubscriptionPalette.NeonCyan else SubscriptionPalette.RoyalBlue
                                    )
                                }
                            }
                        }

                        val (pillLabel, pillColor) = when {
                            subscriptionState.isGuest ->
                                (if (isBangla) "গেস্ট মোড" else "GUEST MODE") to SubscriptionPalette.GoldPrimary
                            isYearlyPremium ->
                                (if (isBangla) "প্রিমিয়াম সক্রিয়" else "ACTIVE • PREMIUM") to SubscriptionPalette.EmeraldActive
                            isActive ->
                                (if (isBangla) "ফ্রি ট্রায়াল সক্রিয়" else "ACTIVE • TRIAL") to SubscriptionPalette.NeonCyan
                            else ->
                                (if (isBangla) "মেয়াদ শেষ" else "EXPIRED") to SubscriptionPalette.ExpiredRed
                        }
                        StatusPillBadge(text = pillLabel, accentColor = pillColor, isDark = isDark)

                        // Gmail Account Lock Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDark) SubscriptionPalette.ElevatedNavy else Color(0xFFE0F2FE))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (isDark) SubscriptionPalette.GoldLight else SubscriptionPalette.RoyalBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (verifiedEmail.isNotBlank()) {
                                    (if (isBangla) "ভেরিফাইড Gmail: " else "Verified Gmail: ") + verifiedEmail
                                } else {
                                    if (isBangla) "কোনো Gmail সংযুক্ত নেই" else "No verified Gmail linked"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2. LIVE COUNTDOWN TIMER CARD (Days, Hours, Minutes, Seconds)
            if (!subscriptionState.isGuest) {
                item(key = "live_countdown_card") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, borderStroke, RoundedCornerShape(22.dp)),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isBangla) "লাইভ কাউন্টডাউন" else "Live Time Remaining",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = textPrimary
                                )
                                Text(
                                    text = if (countdown.isExpired) {
                                        if (isBangla) "০ সেকেন্ড বাকি" else "Ended"
                                    } else {
                                        if (isBangla) "লাইভ আপডেট" else "Live • 1s Tick"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (countdown.isExpired) SubscriptionPalette.ExpiredRed else SubscriptionPalette.EmeraldActive
                                )
                            }

                            if (subscriptionState.isLoading && sub == null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 18.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = if (isDark) SubscriptionPalette.NeonCyan else SubscriptionPalette.RoyalBlue
                                    )
                                }
                            } else {
                                LiveCountdownGrid(
                                    countdown = countdown,
                                    isDark = isDark,
                                    isBangla = isBangla,
                                    modifier = Modifier.testTag("live_countdown_grid")
                                )

                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = when {
                                        countdown.isExpired -> SubscriptionPalette.ExpiredRed
                                        isYearlyPremium -> SubscriptionPalette.GoldPrimary
                                        else -> SubscriptionPalette.NeonCyan
                                    },
                                    trackColor = elevatedBg
                                )

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = elevatedBg,
                                    border = BorderStroke(1.dp, borderStroke),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (isBangla) "সাবস্ক্রিপশন মেয়াদ শেষের সঠিক তারিখ ও সময়"
                                            else "Exact Subscription Expiration Date & Time",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isDark) SubscriptionPalette.NeonCyan else SubscriptionPalette.RoyalBlue
                                        )
                                        Text(
                                            text = SubscriptionTimeUtils.formatExactDateTime(sub?.expiresAtMillis ?: 0L),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = textPrimary,
                                            modifier = Modifier.testTag("exact_expiration_text")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. SERVER SYNC & SUBSCRIPTION DETAILS CARD
                item(key = "subscription_details_card") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, borderStroke, RoundedCornerShape(22.dp)),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isBangla) "সাবস্ক্রিপশন বিবরণ" else "Subscription Details",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = textPrimary
                            )

                            StatusDetailRow(
                                icon = Icons.Default.WorkspacePremium,
                                label = if (isBangla) "বর্তমান প্ল্যান" else "Current Plan",
                                value = if (sub?.resolvedPlanType == SubscriptionPlanType.PREMIUM_YEARLY) {
                                    if (isBangla) "১-বছরের প্রিমিয়াম (৳৪৯)" else "1-Year Premium (৳49 ONLY)"
                                } else {
                                    if (isBangla) "৭ দিনের ফ্রি ট্রায়াল" else "7-Day Free Trial"
                                },
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                iconTint = SubscriptionPalette.GoldPrimary
                            )

                            HorizontalDivider(color = borderStroke.copy(alpha = 0.5f))

                            StatusDetailRow(
                                icon = Icons.Default.CalendarMonth,
                                label = if (isBangla) "শুরুর তারিখ ও সময়" else "Started / Activated On",
                                value = SubscriptionTimeUtils.formatExactDateTime(sub?.startedAtMillis ?: 0L),
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                iconTint = if (isDark) SubscriptionPalette.NeonCyan else SubscriptionPalette.RoyalBlue
                            )

                            if (!sub?.activationCode.isNullOrBlank()) {
                                HorizontalDivider(color = borderStroke.copy(alpha = 0.5f))
                                StatusDetailRow(
                                    icon = Icons.Default.Key,
                                    label = if (isBangla) "ব্যবহৃত অ্যাক্টিভেশন কোড" else "Activation Code",
                                    value = sub?.activationCode.orEmpty(),
                                    textPrimary = textPrimary,
                                    textSecondary = textSecondary,
                                    iconTint = SubscriptionPalette.EmeraldActive
                                )
                            }

                            HorizontalDivider(color = borderStroke.copy(alpha = 0.5f))

                            StatusDetailRow(
                                icon = Icons.Default.Security,
                                label = if (isBangla) "নিরাপত্তা ও স্থায়িত্ব" else "Cloud Persistence",
                                value = if (isBangla) "Firebase সার্ভারে সুরক্ষিত • লগইন ও রিইনস্টলে মেয়াদ পরিবর্তন হয় না"
                                else "Server-verified • Survives logout, login & reinstall",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                iconTint = SubscriptionPalette.EmeraldActive
                            )

                            OutlinedButton(
                                onClick = onRefreshFromServer,
                                enabled = !isRefreshing,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isDark) SubscriptionPalette.NeonCyan.copy(alpha = 0.5f) else SubscriptionPalette.RoyalBlue
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("refresh_subscription_button")
                            ) {
                                if (isRefreshing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (isBangla) "সার্ভার সিঙ্ক হচ্ছে..." else "Syncing with Firebase...")
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isBangla) "সার্ভার থেকে স্ট্যাটাস রিফ্রেশ করুন" else "Verify & Refresh from Server",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. ACTION BUTTONS CARD
            item(key = "status_actions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (subscriptionState.isGuest) {
                                onRequireGoogleSignIn()
                            } else {
                                onOpenPremiumMembership()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDark) SubscriptionPalette.GoldPrimary else SubscriptionPalette.RoyalBlue,
                            contentColor = if (isDark) Color(0xFF1F1202) else PureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .bounceClick()
                            .testTag("go_to_premium_membership_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                subscriptionState.isGuest ->
                                    if (isBangla) "Google দিয়ে সাইন ইন করুন" else "Sign in with Google"
                                isYearlyPremium ->
                                    if (isBangla) "প্রিমিয়াম মেম্বারশিপ ও কোড" else "Manage Premium & Codes"
                                else ->
                                    if (isBangla) "১-বছরের প্রিমিয়াম নিন (৳৪৯)" else "Upgrade to 1-Year Premium (৳49 ONLY)"
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (SubscriptionConfig.isWhatsAppConfigured()) {
                                try {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            SubscriptionConfig.buildWhatsAppUri(verifiedEmail, userId)
                                        )
                                    )
                                } catch (_: Exception) {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(
                                        ClipData.newPlainText(
                                            "WhatsApp Request",
                                            SubscriptionConfig.buildWhatsAppSubscriptionMessage(verifiedEmail, userId)
                                        )
                                    )
                                    Toast.makeText(context, "Request message copied", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                onOpenPremiumMembership()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, SubscriptionPalette.WhatsAppGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("status_whatsapp_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = null,
                            tint = SubscriptionPalette.WhatsAppGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBangla) "WhatsApp সাপোর্টে যোগাযোগ করুন" else "WhatsApp Support & Subscription",
                            color = SubscriptionPalette.WhatsAppGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBangla) "লগইন করলে ট্রায়াল বা সাবস্ক্রিপশনের মেয়াদ কখনো রিসেট হয় না"
                            else "Expiration never resets during login",
                            style = MaterialTheme.typography.labelSmall,
                            color = textSecondary
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StatusDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    textPrimary: Color,
    textSecondary: Color,
    iconTint: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = textPrimary
            )
        }
    }
}
