package com.example.ui.settings

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.SubscriptionPlanType
import com.example.data.model.SubscriptionSnapshotState
import com.example.data.model.UserProfile
import com.example.ui.auth.PhoneAuthDialogMode
import com.example.ui.auth.PhoneOtpAuthDialog
import com.example.ui.dialogs.CountryLanguageDialog
import com.example.ui.dialogs.CurrencyDialog
import com.example.ui.subscription.SubscriptionPalette
import com.example.ui.subscription.rememberLiveCountdown
import com.example.ui.theme.AppTheme
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.PremiumBlue
import com.example.ui.theme.PremiumPink
import com.example.ui.theme.PureWhite
import com.example.util.AppCurrency
import com.example.util.AppLanguage
import com.example.util.LocalAppCurrency
import com.example.util.StringKeys
import com.example.util.SubscriptionConfig
import com.example.util.appString
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private val PresetAvatarKeys = listOf("avatar_1", "avatar_2", "avatar_3", "avatar_4")
private val PresetAvatarColors = listOf(PremiumBlue, PremiumPink, IncomeGreen, Color(0xFFA855F7))

@Composable
fun SettingsScreen(
    userProfile: UserProfile?,
    currentDarkTheme: Boolean = true,
    currentTheme: AppTheme = AppTheme.CYBER_NEON,
    currentLanguage: AppLanguage,
    currentCurrency: AppCurrency = LocalAppCurrency.current,
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onSelectTheme: (AppTheme) -> Unit = {},
    onToggleLanguage: (AppLanguage) -> Unit,
    onSelectCurrency: (AppCurrency) -> Unit = {},
    onSaveProfile: (String, String) -> Unit,
    onSignOut: () -> Unit,
    onOpenGoals: () -> Unit = {},
    onOpenBills: () -> Unit = {},
    onOpenDebts: () -> Unit = {},
    onOpenHabits: () -> Unit = {},
    onLinkPhoneNumber: (String) -> Unit = {},
    subscriptionState: SubscriptionSnapshotState? = null,
    onOpenPremiumMembership: () -> Unit = {},
    onOpenSubscriptionStatus: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val activeTheme = LocalAppTheme.current
    val isBangla = currentLanguage == AppLanguage.BANGLADESH

    val currentFirebaseUser = remember { Firebase.auth.currentUser }

    var displayName by remember(userProfile) {
        mutableStateOf(userProfile?.displayName?.ifBlank { currentFirebaseUser?.displayName ?: "User" } ?: "User")
    }

    var selectedAvatar by remember(userProfile) {
        mutableStateOf(userProfile?.photoUrl?.ifBlank { "avatar_1" } ?: "avatar_1")
    }

    var showCountryDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showPhoneLinkDialog by remember { mutableStateOf(false) }

    var linkedPhoneState by remember(userProfile) {
        mutableStateOf(userProfile?.phoneNumber?.ifBlank { currentFirebaseUser?.phoneNumber.orEmpty() } ?: currentFirebaseUser?.phoneNumber.orEmpty())
    }

    val saveImageFromUri: (Uri) -> Unit = { uri ->
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val profileDir = File(context.filesDir, "profiles")
                if (!profileDir.exists()) profileDir.mkdirs()
                val photoFile = File(profileDir, "user_avatar_${System.currentTimeMillis()}.jpg")

                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { boundsStream ->
                    BitmapFactory.decodeStream(boundsStream, null, boundsOptions)
                }

                val maxDim = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
                var sampleSize = 1
                if (maxDim > 512) {
                    while (maxDim / (sampleSize * 2) >= 512) {
                        sampleSize *= 2
                    }
                }

                val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                }

                if (decoded != null) {
                    val largestEdge = maxOf(decoded.width, decoded.height)
                    val finalBitmap = if (largestEdge > 512) {
                        val scale = 512f / largestEdge.toFloat()
                        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                        Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
                    } else {
                        decoded
                    }
                    try {
                        photoFile.outputStream().use { output ->
                            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 85, output)
                        }
                    } finally {
                        if (finalBitmap !== decoded) {
                            finalBitmap.recycle()
                        }
                        decoded.recycle()
                    }
                } else {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        photoFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                }

                profileDir.listFiles { file ->
                    file.name.startsWith("user_avatar_") && file.name != photoFile.name
                }?.forEach { oldFile ->
                    runCatching { oldFile.delete() }
                }

                val localUriString = Uri.fromFile(photoFile).toString()
                withContext(Dispatchers.Main) {
                    selectedAvatar = localUriString
                    onSaveProfile(displayName, localUriString)
                }
            } catch (e: Exception) {
                Log.e("SettingsScreen", "Failed to save profile picture", e)
            }
        }
    }

    val getContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            saveImageFromUri(uri)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            saveImageFromUri(uri)
        }
    }

    val launchUniversalImagePicker: () -> Unit = {
        try {
            getContentLauncher.launch("image/*")
        } catch (_: Exception) {
            try {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            } catch (ex: Exception) {
                Log.e("SettingsScreen", "Cannot open photo picker", ex)
            }
        }
    }

    val isCustomPhoto = selectedAvatar.startsWith("file:") ||
        selectedAvatar.startsWith("content:") ||
        selectedAvatar.startsWith("http:") ||
        selectedAvatar.startsWith("https:") ||
        selectedAvatar.contains("/")

    val presetAvatars = PresetAvatarKeys
    val avatarColors = PresetAvatarColors

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Header
        item(key = "settings_header") {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(
                    text = if (isBangla) "প্রোফাইল ও সেটিংস" else "Profile & Settings",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (isBangla) {
                        "প্রোফাইল ছবি, ডার্ক/লাইট মোড এবং আর্থিক টুলস কাস্টমাইজ করুন"
                    } else {
                        "Personalize profile photo, dark/light appearance & financial utilities"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 0. Premium Membership & Subscription Status Summary Card
        if (subscriptionState != null) {
            item(key = "settings_subscription_card") {
                val countdown = rememberLiveCountdown(subscriptionState)
                val sub = subscriptionState.subscription
                val isActive = !subscriptionState.isGuest && !countdown.isExpired && sub != null
                val isYearly = sub?.resolvedPlanType == SubscriptionPlanType.PREMIUM_YEARLY && isActive
                val statusHeadline = when {
                    subscriptionState.isGuest -> if (isBangla) "৭-দিন ফ্রি ট্রায়াল ও প্রিমিয়াম" else "7-Day Trial & Yearly Premium"
                    isYearly -> if (isBangla) "১ বছরের প্রিমিয়াম সক্রিয়" else "1-Year Premium Active"
                    isActive -> if (isBangla) "৭-দিনের ফ্রি ট্রায়াল চলছে" else "7-Day Free Trial Active"
                    else -> if (isBangla) "সাবস্ক্রিপশন মেয়াদ শেষ" else "Subscription Expired"
                }
                val countdownLine = when {
                    subscriptionState.isGuest -> if (isBangla) "১ বছর: ${SubscriptionConfig.YEARLY_PRICE_DISPLAY}" else "1-Year Plan • ${SubscriptionConfig.YEARLY_PRICE_DISPLAY}"
                    isActive -> String.format(
                        Locale.US,
                        "%dd %02dh %02dm %02ds left",
                        countdown.days,
                        countdown.hours,
                        countdown.minutes,
                        countdown.seconds
                    )
                    else -> if (isBangla) "বার্ষিক প্রিমিয়াম: ${SubscriptionConfig.YEARLY_PRICE_DISPLAY}" else "Upgrade for ${SubscriptionConfig.YEARLY_PRICE_DISPLAY}"
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .border(
                            width = 1.3.dp,
                            brush = SubscriptionPalette.GoldCyanBorderBrush,
                            shape = RoundedCornerShape(22.dp)
                        ),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (activeTheme.isDark) SubscriptionPalette.CardNavy else PureWhite
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SubscriptionPalette.GoldGradient),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WorkspacePremium,
                                        contentDescription = "Premium Membership",
                                        tint = Color(0xFF060D1E),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = statusHeadline,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (activeTheme.isDark) PureWhite else Color(0xFF080F20)
                                    )
                                    Text(
                                        text = countdownLine,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isActive) SubscriptionPalette.NeonCyan else SubscriptionPalette.GoldPrimary
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SubscriptionPalette.GoldPrimary.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, SubscriptionPalette.GoldPrimary.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = SubscriptionConfig.YEARLY_PRICE_DISPLAY,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (activeTheme.isDark) SubscriptionPalette.GoldLight else SubscriptionPalette.GoldDeep,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onOpenPremiumMembership,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SubscriptionPalette.ElectricBlue,
                                    contentColor = PureWhite
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_premium_membership_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WorkspacePremium,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isBangla) "মেম্বারশিপ" else "Membership",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }

                            OutlinedButton(
                                onClick = onOpenSubscriptionStatus,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, SubscriptionPalette.NeonCyan.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = if (activeTheme.isDark) SubscriptionPalette.NeonCyan else SubscriptionPalette.RoyalBlue
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_subscription_status_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isBangla) "স্ট্যাটাস" else "Live Status",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // 1. Profile Photo & Credentials Card
        // ==========================================
        item(key = "settings_profile_card") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isBangla) "আপনার প্রোফাইল" else "Your Profile",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isCustomPhoto) "Custom Photo" else "Default Avatar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .clip(CircleShape)
                            .clickable { launchUniversalImagePicker() },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(3.dp, activeTheme.primaryColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCustomPhoto) {
                                val avatarRequest = remember(selectedAvatar, context) {
                                    ImageRequest.Builder(context)
                                        .data(selectedAvatar)
                                        .size(256)
                                        .crossfade(false)
                                        .build()
                                }
                                AsyncImage(
                                    model = avatarRequest,
                                    contentDescription = "User Profile Picture",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                val idx = presetAvatars.indexOf(selectedAvatar).coerceAtLeast(0)
                                val bgColor = avatarColors.getOrElse(idx) { PremiumBlue }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(bgColor.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = displayName.take(1).uppercase().ifBlank { "U" },
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                        color = bgColor
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(activeTheme.primaryColor)
                                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddAPhoto,
                                contentDescription = "Change Profile Photo",
                                tint = PureWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Preset Avatar Picker
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        presetAvatars.forEachIndexed { idx, key ->
                            val color = avatarColors[idx]
                            val isSelected = selectedAvatar == key
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(color.copy(alpha = 0.22f))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) color else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedAvatar = key },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = displayName.take(1).uppercase().ifBlank { "U" },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = color
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text(if (isBangla) "প্রদর্শন নাম" else "Display Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    if (!currentFirebaseUser?.email.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = currentFirebaseUser?.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Recovery Phone Link row
                    if (currentFirebaseUser != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .clickable { showPhoneLinkDialog = true }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Phone,
                                    contentDescription = "Recovery Phone",
                                    tint = activeTheme.primaryColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = appString(StringKeys.LINK_PHONE),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = linkedPhoneState.ifBlank { appString(StringKeys.NOT_LINKED) },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (linkedPhoneState.isNotBlank()) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = null,
                                tint = activeTheme.primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Button(
                        onClick = { onSaveProfile(displayName.trim().ifBlank { "User" }, selectedAvatar) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = activeTheme.primaryColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_profile_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBangla) "প্রোফাইল সংরক্ষণ করুন" else "Save Profile",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // ==========================================
        // 2. Theme Appearance (Dark Mode & Lite Mode + Presets)
        // ==========================================
        item(key = "settings_appearance_card") {
            val isLightSelected = !currentDarkTheme
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isBangla) "অ্যাপ থিম ও ডিসপ্লে" else "Appearance & Theme",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Dark Mode Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0A142D))
                            .border(
                                width = if (currentDarkTheme) 2.dp else 1.dp,
                                color = if (currentDarkTheme) activeTheme.primaryColor else Color(0xFF1E3A8A),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onToggleDarkTheme(true) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1E293B)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DarkMode,
                                    contentDescription = "Dark Mode",
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = if (isBangla) "ডার্ক মোড" else "Dark Mode",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite
                                )
                                Text(
                                    text = "Midnight Navy (#060D1E) • Deep blue & cyan glow",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }

                        if (currentDarkTheme) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(activeTheme.primaryColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Active Dark Mode",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Theme Swatches for dark presets
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(AppTheme.entries) { _, themeOption ->
                            val selected = currentTheme == themeOption
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = themeOption.previewBg,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) themeOption.primaryColor else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.clickable { onSelectTheme(themeOption) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(themeOption.primaryColor)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = themeOption.displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (themeOption.isDark) PureWhite else Color(0xFF0F172A)
                                    )
                                }
                            }
                        }
                    }

                    // Lite Mode Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFF4F7FF))
                            .border(
                                width = if (isLightSelected) 2.dp else 1.dp,
                                color = if (isLightSelected) activeTheme.primaryColor else Color(0xFFCBD5E1),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onToggleDarkTheme(false) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE2E8F0)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LightMode,
                                    contentDescription = "Lite Mode",
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = if (isBangla) "লাইট মোড" else "Lite Mode",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = "Soft White (#F4F7FF) • Pure white & soft blue cards",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF475569)
                                )
                            }
                        }

                        if (isLightSelected) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(activeTheme.primaryColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Active Light Mode",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // 3. Language & Currency Section
        // ==========================================
        item(key = "settings_lang_currency_card") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(activeTheme.primaryColor.copy(alpha = if (activeTheme.isDark) 0.12f else 0.08f))
                            .border(1.dp, activeTheme.primaryColor.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                            .clickable { showCountryDialog = true }
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = currentLanguage.flagEmoji, fontSize = 28.sp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = currentLanguage.countryName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (activeTheme.isDark) PureWhite else Color(0xFF080F20)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "(${currentLanguage.label})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = activeTheme.primaryColor
                                        )
                                    }
                                    Text(
                                        text = "${appString(StringKeys.LANGUAGE)} • ${currentLanguage.currencyCode} (${currentLanguage.currencySymbol})",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = if (activeTheme.isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(activeTheme.primaryColor)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Change >",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(IncomeGreen.copy(alpha = if (activeTheme.isDark) 0.12f else 0.08f))
                            .border(1.dp, IncomeGreen.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                            .clickable { showCurrencyDialog = true }
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = currentCurrency.flagEmoji, fontSize = 28.sp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${currentCurrency.symbol} ${currentCurrency.code}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (activeTheme.isDark) PureWhite else Color(0xFF080F20)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "(${currentCurrency.displayName})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = IncomeGreen
                                        )
                                    }
                                    Text(
                                        text = if (isBangla) {
                                            "মূল মুদ্রা • ব্যালেন্স ও লেনদেনের মুদ্রা"
                                        } else {
                                            "Primary App Currency • Balances & transactions"
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = if (activeTheme.isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(IncomeGreen)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Change >",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // 4. Financial Utilities Section
        // ==========================================
        item(key = "settings_utilities_card") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = if (isBangla) "আর্থিক টুলস" else "Financial Utilities",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenGoals() }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(activeTheme.primaryColor.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Savings, contentDescription = null, tint = activeTheme.primaryColor, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Savings Goals", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text("Track purchase targets & funds", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenBills() }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(activeTheme.secondaryColor.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = activeTheme.secondaryColor, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Upcoming Bills & Dues", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text("Bill due alerts and payment logs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenDebts() }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(IncomeGreen.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Handshake, contentDescription = null, tint = IncomeGreen, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(appString(StringKeys.DEBTS), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text(appString(StringKeys.DEBTS_SUBTITLE), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenHabits() }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Color(0xFF0070F3).copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.EventRepeat, contentDescription = null, tint = Color(0xFF0070F3), modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(appString(StringKeys.HABITS), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text(appString(StringKeys.HABITS_SUBTITLE), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // ==========================================
        // 5. Sign Out / Sign In Button
        // ==========================================
        item(key = "settings_signout_card") {
            Spacer(modifier = Modifier.height(10.dp))
            val isSignedIn = currentFirebaseUser != null
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSignedIn) ExpenseRed.copy(alpha = 0.15f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        contentColor = if (isSignedIn) ExpenseRed else MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = if (isSignedIn) Icons.AutoMirrored.Filled.Logout else Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSignedIn) {
                            appString(StringKeys.SIGN_OUT)
                        } else if (isBangla) {
                            "গুগল অ্যাকাউন্ট দিয়ে লগইন করুন"
                        } else {
                            "Sign in with Google Account"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showCountryDialog) {
        CountryLanguageDialog(
            currentLanguage = currentLanguage,
            onDismiss = { showCountryDialog = false },
            onSelectLanguage = { newLang ->
                onToggleLanguage(newLang)
                showCountryDialog = false
            }
        )
    }

    if (showCurrencyDialog) {
        CurrencyDialog(
            currentCurrency = currentCurrency,
            onDismiss = { showCurrencyDialog = false },
            onSelectCurrency = { selected ->
                onSelectCurrency(selected)
                showCurrencyDialog = false
            }
        )
    }

    if (showPhoneLinkDialog) {
        PhoneOtpAuthDialog(
            mode = PhoneAuthDialogMode.LINK_ACCOUNT,
            onDismiss = { showPhoneLinkDialog = false },
            onSuccess = { verifiedPhone ->
                showPhoneLinkDialog = false
                linkedPhoneState = verifiedPhone
                onLinkPhoneNumber(verifiedPhone)
            }
        )
    }
}
