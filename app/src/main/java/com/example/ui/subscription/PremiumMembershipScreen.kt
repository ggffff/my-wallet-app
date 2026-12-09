package com.example.ui.subscription

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActivationCodeRecord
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
fun PremiumMembershipScreen(
    subscriptionState: SubscriptionSnapshotState,
    redemptionState: RedemptionUiState,
    verifiedEmail: String,
    userId: String,
    isAdmin: Boolean,
    adminIssuedCodes: List<ActivationCodeRecord>,
    adminActionMessage: String?,
    onRedeemCode: (String) -> Unit,
    onResetRedemptionFeedback: () -> Unit,
    onIssueAdminCode: (String) -> Unit,
    onOpenSubscriptionStatus: () -> Unit,
    onRequireGoogleSignIn: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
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
    val isYearlyPremium = isActive && sub?.resolvedPlanType == SubscriptionPlanType.PREMIUM_YEARLY
    val isFreeTrialActive = isActive && sub?.resolvedPlanType == SubscriptionPlanType.FREE_TRIAL

    var activationCodeInput by remember { mutableStateOf("") }
    var showWhatsAppPreviewDialog by remember { mutableStateOf(false) }
    var adminExpanded by remember { mutableStateOf(false) }
    var adminTargetEmail by remember { mutableStateOf("") }

    LaunchedEffect(redemptionState) {
        if (redemptionState is RedemptionUiState.Success) {
            activationCodeInput = ""
        }
    }

    val openWhatsAppSubscription: () -> Unit = {
        if (SubscriptionConfig.isWhatsAppConfigured()) {
            try {
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    SubscriptionConfig.buildWhatsAppUri(verifiedEmail, userId)
                )
                context.startActivity(intent)
            } catch (_: Exception) {
                showWhatsAppPreviewDialog = true
            }
        } else {
            showWhatsAppPreviewDialog = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("premium_membership_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. HERO GOLD & NAVY MEMBERSHIP HEADER
            item(key = "premium_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            if (isDark) SubscriptionPalette.HeroNavyCardBrush
                            else androidx.compose.ui.graphics.Brush.linearGradient(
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
                                        text = if (isBangla) "মাই ওয়ালেট প্রিমিয়াম" else "My Wallet Premium",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 21.sp
                                        ),
                                        color = textPrimary
                                    )
                                    Text(
                                        text = if (isBangla) "৭ দিনের ফ্রি ট্রায়াল ও ১ বছরের প্রিমিয়াম"
                                        else "7-Day Free Trial & 1-Year Annual Access",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isDark) SubscriptionPalette.NeonCyan else SubscriptionPalette.RoyalBlue
                                    )
                                }
                            }
                        }

                        // Live Status Summary Pill + Navigation to Subscription Status Screen
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val (statusText, statusColor) = when {
                                subscriptionState.isGuest ->
                                    (if (isBangla) "গেস্ট মোড" else "SIGN IN REQUIRED") to SubscriptionPalette.GoldPrimary
                                isYearlyPremium ->
                                    (if (isBangla) "১-বছরের প্রিমিয়াম সক্রিয়" else "1-YEAR PREMIUM ACTIVE") to SubscriptionPalette.EmeraldActive
                                isFreeTrialActive ->
                                    (if (isBangla) "৭ দিনের ফ্রি ট্রায়াল চলছে" else "7-DAY FREE TRIAL ACTIVE") to SubscriptionPalette.NeonCyan
                                else ->
                                    (if (isBangla) "মেয়াদ শেষ" else "SUBSCRIPTION EXPIRED") to SubscriptionPalette.ExpiredRed
                            }

                            StatusPillBadge(text = statusText, accentColor = statusColor, isDark = isDark)

                            Surface(
                                onClick = onOpenSubscriptionStatus,
                                shape = RoundedCornerShape(50),
                                color = if (isDark) SubscriptionPalette.ElevatedNavy else Color(0xFFDBEAFE),
                                border = BorderStroke(
                                    1.dp,
                                    if (isDark) SubscriptionPalette.NeonCyan.copy(alpha = 0.5f) else SubscriptionPalette.RoyalBlue.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.testTag("open_subscription_status_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = if (isDark) SubscriptionPalette.GoldLight else SubscriptionPalette.RoyalBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isBangla) "স্ট্যাটাস দেখুন" else "Live Status",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isDark) SubscriptionPalette.GoldLight else SubscriptionPalette.RoyalBlue
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = if (isDark) SubscriptionPalette.GoldLight else SubscriptionPalette.RoyalBlue,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }

                        if (!subscriptionState.isGuest && sub != null) {
                            LiveCountdownGrid(countdown = countdown, isDark = isDark, isBangla = isBangla)
                            Text(
                                text = (if (isBangla) "মেয়াদ শেষের সঠিক সময়: " else "Exact Expiration: ") +
                                    SubscriptionTimeUtils.formatExactDateTime(sub.expiresAtMillis),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B)
                            )
                        } else if (subscriptionState.isGuest) {
                            Surface(
                                onClick = onRequireGoogleSignIn,
                                shape = RoundedCornerShape(14.dp),
                                color = SubscriptionPalette.RoyalBlue,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("premium_signin_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isBangla) "৭ দিনের ফ্রি ট্রায়ালের জন্য Google লগইন করুন"
                                        else "Sign in with Google for 7-Day Free Trial",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = PureWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. SINGLE 1-YEAR PREMIUM PLAN CARD (৳49 ONLY — NO MONTHLY / 3-MONTH PLANS)
            item(key = "yearly_plan_card") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, SubscriptionPalette.GoldPrimary.copy(alpha = 0.75f), RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SubscriptionPalette.GoldPrimary.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, SubscriptionPalette.GoldPrimary.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = if (isBangla) "একমাত্র বার্ষিক প্ল্যান • ৩৬৫ দিন" else "EXCLUSIVE ANNUAL PLAN • 365 DAYS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp
                                    ),
                                    color = if (isDark) SubscriptionPalette.GoldLight else SubscriptionPalette.GoldDeep,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = SubscriptionPalette.GoldPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBangla) "১-বছরের প্রিমিয়াম মেম্বারশিপ" else "1-Year Premium Membership",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = textPrimary
                                )
                                Text(
                                    text = if (isBangla) "মাসিক বা ৩ মাসের কোনো প্ল্যান নেই • একবারেই ১ বছর"
                                    else "Full 1-year access • No monthly or 3-month plans",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textSecondary
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "৳49",
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = 34.sp
                                    ),
                                    color = if (isDark) SubscriptionPalette.GoldLight else SubscriptionPalette.GoldDeep
                                )
                                Text(
                                    text = if (isBangla) "মাত্র / ১ বছর" else "ONLY / YEAR",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isDark) SubscriptionPalette.NeonCyan else SubscriptionPalette.RoyalBlue
                                )
                            }
                        }

                        val features = if (isBangla) {
                            listOf(
                                "৭ দিনের ফ্রি ট্রায়াল অথবা ১-বছরের প্রিমিয়ামে সম্পূর্ণ আনলিমিটেড হিসাব",
                                "Gmail-এ সব অ্যাকাউন্ট, লেনদেন, লক্ষ্য, বিল, দেনা ও রুটিন স্থায়ীভাবে সেভ",
                                "ফ্রি অ্যাকাউন্টে সীমিত এন্ট্রি (২ অ্যাকাউন্ট, ১০ লেনদেন); গেস্টে কোনো ডেটা সেভ হয় না",
                                "লগআউট ও অ্যাপ রিইনস্টলের পরও Gmail-এ প্রিমিয়াম সুরক্ষিত"
                            )
                        } else {
                            listOf(
                                "Unlimited calculations during 7-Day Free Trial or 1-Year Premium (৳49 ONLY)",
                                "All Accounts, Transactions, Goals, Bills, Debts & Routines saved in your Gmail",
                                "Free Gmail keeps data saved with limited entries; Guest mode clears on exit",
                                "Synced to your verified Gmail across logout & app reinstall"
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            features.forEach { feat ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = SubscriptionPalette.EmeraldActive,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = feat,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. WHATSAPP MANUAL SUBSCRIPTION CARD
            item(key = "whatsapp_subscribe_card") {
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(SubscriptionPalette.WhatsAppGreen.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = "WhatsApp",
                                    tint = SubscriptionPalette.WhatsAppGreen,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isBangla) "হোয়াটসঅ্যাপে প্রিমিয়াম সাবস্ক্রিপশন" else "WhatsApp Manual Subscription",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = textPrimary
                                )
                                Text(
                                    text = if (isBangla) "মাত্র ৳৪৯ পেমেন্ট করে ইউনিক কোড সংগ্রহ করুন"
                                    else "Pay ৳49 ONLY via WhatsApp & get your unique code",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textSecondary
                                )
                            }
                        }

                        val steps = if (isBangla) {
                            listOf(
                                "১. নিচের WhatsApp বাটনে ট্যাপ করে আপনার ভেরিফাইড Gmail পাঠান।",
                                "২. নির্দেশনা অনুযায়ী ৳৪৯ পেমেন্ট সম্পন্ন করুন।",
                                "৩. আপনার Gmail-এর সাথে লক করা ওয়ান-টাইম কোডটি নিচে লিখে অ্যাক্টিভেট করুন।"
                            )
                        } else {
                            listOf(
                                "1. Tap Subscribe via WhatsApp to send your verified Gmail.",
                                "2. Complete your ৳49 payment via WhatsApp support.",
                                "3. Enter your unique Gmail-locked one-time code below."
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(elevatedBg)
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                steps.forEach { step ->
                                    Text(
                                        text = step,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = textPrimary
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = openWhatsAppSubscription,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SubscriptionPalette.WhatsAppGreen,
                                contentColor = PureWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .bounceClick()
                                .testTag("whatsapp_subscribe_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isBangla) "WhatsApp-এ সাবস্ক্রাইব করুন (৳৪৯)" else "Subscribe via WhatsApp (৳49 ONLY)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // 4. ONE-TIME GMAIL-LOCKED ACTIVATION CODE REDEMPTION CARD
            item(key = "activation_code_card") {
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(SubscriptionPalette.ElectricBlue.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = "Activation Code",
                                    tint = if (isDark) SubscriptionPalette.NeonCyan else SubscriptionPalette.RoyalBlue,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBangla) "অ্যাক্টিভেশন কোড ব্যবহার করুন" else "Activate 1-Year Code",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = textPrimary
                                )
                                Text(
                                    text = if (isBangla) "সার্ভার-সাইড Firebase যাচাইকরণ • ১ বার ব্যবহারযোগ্য"
                                    else "Server-validated • One-time use • Gmail-locked",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textSecondary
                                )
                            }
                        }

                        // Gmail Lock Banner
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(elevatedBg)
                                .border(
                                    1.dp,
                                    if (isDark) SubscriptionPalette.NeonCyan.copy(alpha = 0.3f) else Color(0xFFBFDBFE),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (isDark) SubscriptionPalette.GoldLight else SubscriptionPalette.RoyalBlue,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (verifiedEmail.isNotBlank()) {
                                    (if (isBangla) "লকড Gmail: " else "Locked to Gmail: ") + verifiedEmail
                                } else {
                                    if (isBangla) "অ্যাক্টিভেট করতে Google দিয়ে সাইন ইন করুন"
                                    else "Sign in with a verified Gmail account to activate"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedTextField(
                            value = activationCodeInput,
                            onValueChange = { next ->
                                activationCodeInput = next.uppercase(java.util.Locale.US)
                                if (redemptionState !is RedemptionUiState.Idle) {
                                    onResetRedemptionFeedback()
                                }
                            },
                            label = {
                                Text(if (isBangla) "একবারের অ্যাক্টিভেশন কোড" else "One-Time Activation Code")
                            },
                            placeholder = { Text("MW-YR26-XXXX-XXXX") },
                            singleLine = true,
                            enabled = !subscriptionState.isGuest && redemptionState !is RedemptionUiState.Loading,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    if (activationCodeInput.isNotBlank()) {
                                        onRedeemCode(activationCodeInput)
                                    }
                                }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = if (isDark) SubscriptionPalette.NeonCyan else SubscriptionPalette.RoyalBlue,
                                unfocusedBorderColor = borderStroke
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("activation_code_input")
                        )

                        AnimatedVisibility(visible = redemptionState is RedemptionUiState.Error) {
                            val err = (redemptionState as? RedemptionUiState.Error)?.message.orEmpty()
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SubscriptionPalette.ExpiredRed.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, SubscriptionPalette.ExpiredRed.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = SubscriptionPalette.ExpiredRed,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = redemptionState is RedemptionUiState.Success) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SubscriptionPalette.EmeraldActive.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, SubscriptionPalette.EmeraldActive.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = SubscriptionPalette.EmeraldActive,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isBangla) "অভিনন্দন! আপনার ১ বছরের প্রিমিয়াম সফলভাবে সক্রিয় হয়েছে।"
                                        else "Success! 1-Year Premium Membership activated on your account.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = SubscriptionPalette.EmeraldActive
                                    )
                                }
                            }
                        }

                        val isLoading = redemptionState is RedemptionUiState.Loading
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                if (subscriptionState.isGuest) {
                                    onRequireGoogleSignIn()
                                } else {
                                    onRedeemCode(activationCodeInput)
                                }
                            },
                            enabled = !isLoading && (subscriptionState.isGuest || activationCodeInput.isNotBlank()),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDark) SubscriptionPalette.GoldPrimary else SubscriptionPalette.RoyalBlue,
                                contentColor = if (isDark) Color(0xFF1F1202) else PureWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("activate_code_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = if (isDark) Color(0xFF1F1202) else PureWhite
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (isBangla) "যাচাই হচ্ছে..." else "Validating with Server...",
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (subscriptionState.isGuest) {
                                        if (isBangla) "প্রথমে Google লগইন করুন" else "Sign in with Google First"
                                    } else {
                                        if (isBangla) "প্রিমিয়াম অ্যাক্টিভেট করুন" else "Activate 1-Year Premium"
                                    },
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = null,
                                tint = textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isBangla) "লগআউট, লগইন ও অ্যাপ রিইনস্টলেও মেয়াদ অপরিবর্তিত থাকে"
                                else "Persists across logout, login & app reinstall",
                                style = MaterialTheme.typography.labelSmall,
                                color = textSecondary
                            )
                        }
                    }
                }
            }

            // 5. OWNER-ONLY ADMIN ACTIVATION CODE ISSUER (strictly hidden for normal users)
            if (isAdmin) {
                item(key = "admin_code_issuer") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, SubscriptionPalette.GoldPrimary.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { adminExpanded = !adminExpanded },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = SubscriptionPalette.GoldPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Owner Code Issuer",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = textPrimary
                                        )
                                        Text(
                                            text = "Generate 1-time Gmail-locked 1-Year codes",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = textSecondary
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (adminExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Toggle Issuer",
                                    tint = textSecondary
                                )
                            }

                            AnimatedVisibility(visible = adminExpanded) {
                                Column(
                                    modifier = Modifier.padding(top = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = adminTargetEmail,
                                        onValueChange = { adminTargetEmail = it },
                                        label = { Text("Customer Verified Gmail") },
                                        placeholder = { Text("customer@gmail.com") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Button(
                                        onClick = { onIssueAdminCode(adminTargetEmail) },
                                        enabled = adminTargetEmail.contains("@"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SubscriptionPalette.RoyalBlue,
                                            contentColor = PureWhite
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Text("Generate 1-Year Activation Code", fontWeight = FontWeight.Bold)
                                    }

                                    if (!adminActionMessage.isNullOrBlank()) {
                                        Text(
                                            text = adminActionMessage,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = SubscriptionPalette.NeonCyan
                                        )
                                    }

                                    if (adminIssuedCodes.isNotEmpty()) {
                                        Text(
                                            text = "Issued Codes (${adminIssuedCodes.size})",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = textPrimary
                                        )
                                        adminIssuedCodes.take(5).forEach { rec ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(elevatedBg)
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = rec.code,
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = if (rec.used) textSecondary else SubscriptionPalette.GoldLight
                                                    )
                                                    Text(
                                                        text = "${rec.allowedEmail} • ${if (rec.used) "Used" else "Unused"}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = textSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                        cm.setPrimaryClip(ClipData.newPlainText("Activation Code", rec.code))
                                                        Toast.makeText(context, "Copied ${rec.code}", Toast.LENGTH_SHORT).show()
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.ContentCopy,
                                                        contentDescription = "Copy Code",
                                                        tint = textPrimary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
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

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showWhatsAppPreviewDialog) {
        val message = remember(verifiedEmail, userId) {
            SubscriptionConfig.buildWhatsAppSubscriptionMessage(verifiedEmail, userId)
        }
        AlertDialog(
            onDismissRequest = { showWhatsAppPreviewDialog = false },
            title = {
                Text(
                    text = if (isBangla) "WhatsApp সাবস্ক্রিপশন" else "WhatsApp Subscription Request",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (!SubscriptionConfig.isWhatsAppConfigured()) {
                            "Set your active WhatsApp number in SubscriptionConfig.WHATSAPP_NUMBER to launch WhatsApp directly. You can copy your request details below:"
                        } else {
                            "Send your subscription request message to WhatsApp ${SubscriptionConfig.WHATSAPP_NUMBER} (01688749740):"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = elevatedBg,
                        border = BorderStroke(1.dp, borderStroke)
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("My Wallet Premium Request", message))
                        Toast.makeText(context, "Request message copied", Toast.LENGTH_SHORT).show()
                        showWhatsAppPreviewDialog = false
                    }
                ) {
                    Text("Copy Message")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showWhatsAppPreviewDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}
