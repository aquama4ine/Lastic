package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.audio.SoundEngine
import com.example.data.engine.HonestyEngine
import com.example.data.model.BlazeMood
import com.example.data.model.BuddyLink
import com.example.data.model.InsultLevel
import com.example.data.model.MealLog
import com.example.data.model.SoundPack
import com.example.data.model.UserProfile
import com.example.protection.ProtectionState
import com.example.ui.components.BlazeSpeechRow
import com.example.ui.components.LasticLogoBadge
import com.example.ui.components.StickerButton
import com.example.ui.components.StickerButtonStyle
import com.example.ui.components.StickerCard
import com.example.ui.components.StreakGoalRing
import com.example.ui.components.TopPillBadge
import com.example.ui.theme.LocalLasticPalette
import com.example.ui.theme.LocalLasticStyle

@Composable
fun CaloriesScreen(
    profile: UserProfile,
    meals: List<MealLog>,
    onEnableCalories: () -> Unit,
    onLogMeal: (String, Long) -> Unit,
    onFlagEatingSupport: () -> Unit
) {
    val pal = LocalLasticPalette.current
    val scroll = rememberScrollState()
    var showMealDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var mealLabel by remember { mutableStateOf("") }
    var mealKcal by remember { mutableStateOf("") }

    if (showMealDialog) {
        AlertDialog(
            onDismissRequest = { showMealDialog = false },
            title = { Text("Log a meal (optional)", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column {
                    OutlinedTextField(
                        value = mealLabel,
                        onValueChange = { mealLabel = it.take(60) },
                        label = { Text("Meal name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = mealKcal,
                        onValueChange = { mealKcal = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Estimated kcal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val cal = mealKcal.toLongOrNull() ?: 0L
                    if (mealLabel.isNotBlank() && cal in 1L..5000L) {
                        onLogMeal(mealLabel, cal)
                        mealLabel = ""
                        mealKcal = ""
                        showMealDialog = false
                    }
                }) { Text("SAVE") }
            },
            dismissButton = {
                TextButton(onClick = { showMealDialog = false }) { Text("CANCEL") }
            }
        )
    }

    if (showSupportDialog) {
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            title = { Text("Eating Support Resources", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Text(
                    "Calories tracking has been switched off. You deserve support without numbers or pressure.\n\n• NEDA Helpline / Chat: nationaleatingdisorders.org\n• Crisis Text Line: Text HOME to 741741\n• International: findahelpline.com",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                TextButton(onClick = { showSupportDialog = false }) { Text("CLOSE") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("Calories", style = MaterialTheme.typography.headlineLarge, color = pal.heading)
        }
        Text(
            text = "Estimates only. Not a diet tool. No eating targets. No weight-loss goals.",
            style = MaterialTheme.typography.bodyMedium,
            color = pal.muted,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))

        if (!profile.caloriesEnabled) {
            StickerCard(modifier = Modifier.fillMaxWidth(), backgroundColor = pal.softFill) {
                Text("Calories view is off by default", style = MaterialTheme.typography.titleLarge, color = pal.heading)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Turn it on if you want rough MET estimates of calories burned during urge-task workouts. No weight goals or targets ever.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.secondary
                )
                Spacer(Modifier.height(14.dp))
                StickerButton(
                    text = "Enable calorie estimates",
                    onClick = onEnableCalories,
                    style = StickerButtonStyle.PRIMARY_BLACK,
                    testTag = "calories_enable_button"
                )
            }
            return
        }

        StreakGoalRing(
            progress = (profile.caloriesBurnedToday.toFloat() / 300f).coerceIn(0.05f, 1f),
            centerValue = profile.caloriesBurnedToday.toString(),
            centerLabel = "KCAL BURNED",
            ringSize = 160.dp,
            strokeWidth = 14.dp
        )

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StickerCard(modifier = Modifier.weight(1f)) {
                Text(profile.caloriesBurnedToday.toString(), style = MaterialTheme.typography.headlineMedium, color = pal.accent)
                Text("BURNED TODAY", style = MaterialTheme.typography.labelSmall, color = pal.muted)
            }
            StickerCard(modifier = Modifier.weight(1f)) {
                Text(profile.caloriesEatenToday.toString(), style = MaterialTheme.typography.headlineMedium, color = pal.heading)
                Text("EATEN (OPTIONAL)", style = MaterialTheme.typography.labelSmall, color = pal.muted)
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("ESTIMATES PER URGE TASK (${profile.weightKg.toInt()} KG)", style = MaterialTheme.typography.labelLarge, color = pal.secondary)
        }
        Spacer(Modifier.height(6.dp))

        listOf(
            "20 pushups" to HonestyEngine.estimateWorkoutCalories("pushups", profile.weightKg),
            "40 squats" to HonestyEngine.estimateWorkoutCalories("squats", profile.weightKg),
            "10 minute walk" to HonestyEngine.estimateWorkoutCalories("walk", profile.weightKg)
        ).forEach { (task, kcal) ->
            StickerCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(task, style = MaterialTheme.typography.titleMedium, color = pal.heading)
                    Text("+$kcal kcal", style = MaterialTheme.typography.titleMedium, color = pal.accent)
                }
            }
        }

        if (meals.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            meals.take(4).forEach { meal ->
                StickerCard(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), backgroundColor = pal.softFill) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(meal.label, style = MaterialTheme.typography.bodyLarge, color = pal.heading)
                        Text("${meal.calories} kcal", style = MaterialTheme.typography.bodyMedium, color = pal.secondary)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        StickerButton(
            text = "Log a meal",
            onClick = { showMealDialog = true },
            style = StickerButtonStyle.SECONDARY_WHITE,
            testTag = "calories_log_meal"
        )
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = {
            onFlagEatingSupport()
            showSupportDialog = true
        }) {
            Text(
                "Struggling with disordered eating? Turn this off & get support",
                style = MaterialTheme.typography.labelLarge,
                color = pal.muted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun BuddyScreen(
    profile: UserProfile,
    buddyLinks: List<BuddyLink>,
    onCreateInvite: () -> Unit,
    onAcceptInvite: (String) -> Unit,
    onUpdateToggles: (BuddyLink, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onDisconnect: (String) -> Unit
) {
    val pal = LocalLasticPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scroll = rememberScrollState()
    var joinCodeInput by remember { mutableStateOf("") }
    val activeLink = buddyLinks.firstOrNull { it.status == "active" }
    val pendingLink = buddyLinks.firstOrNull { it.status == "pending" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text("Your buddy", style = MaterialTheme.typography.headlineLarge, color = pal.heading)
        Spacer(Modifier.height(10.dp))
        BlazeSpeechRow(
            mood = BlazeMood.HAPPY,
            message = "Pick someone you trust. They only hear from me if you slip."
        )
        Spacer(Modifier.height(14.dp))

        if (activeLink != null) {
            val isOwner = activeLink.ownerUid == profile.userId
            val partnerName = if (isOwner) activeLink.buddyNickname else activeLink.ownerNickname

            StickerCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(partnerName.ifBlank { "Trusted Buddy" }, style = MaterialTheme.typography.titleLarge, color = pal.heading)
                        Text("Connected accountability partner", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
                    }
                    TopPillBadge(text = "ACTIVE", backgroundColor = pal.accentSoft, borderColor = pal.accent)
                }
                if (activeLink.lastEventText.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Latest update: ${activeLink.lastEventText}", style = MaterialTheme.typography.bodyMedium, color = pal.primary)
                }
            }

            Spacer(Modifier.height(12.dp))
            if (isOwner) {
                BuddyToggleRow("Text my buddy if I slip", activeLink.notifySlip) {
                    onUpdateToggles(activeLink, it, activeLink.notifyLag, activeLink.notifyMilestones, activeLink.notifyWeekly)
                }
                BuddyToggleRow("Text my buddy if lag mode stays on", activeLink.notifyLag) {
                    onUpdateToggles(activeLink, activeLink.notifySlip, it, activeLink.notifyMilestones, activeLink.notifyWeekly)
                }
                BuddyToggleRow("Tell my buddy about milestones", activeLink.notifyMilestones) {
                    onUpdateToggles(activeLink, activeLink.notifySlip, activeLink.notifyLag, it, activeLink.notifyWeekly)
                }
                BuddyToggleRow("Weekly streak summary", activeLink.notifyWeekly) {
                    onUpdateToggles(activeLink, activeLink.notifySlip, activeLink.notifyLag, activeLink.notifyMilestones, it)
                }
            }

            Spacer(Modifier.height(14.dp))
            StickerButton(
                text = "Remove buddy",
                onClick = { onDisconnect(activeLink.id) },
                style = StickerButtonStyle.SECONDARY_WHITE,
                testTag = "buddy_remove_button"
            )
        } else {
            if (pendingLink != null) {
                StickerCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = pal.accentSoft,
                    borderColor = pal.accent
                ) {
                    Text("Invite code ready", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(pendingLink.inviteCode, style = MaterialTheme.typography.headlineMedium, color = pal.heading)
                        Row {
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(pendingLink.inviteCode))
                            }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy code", tint = pal.heading)
                            }
                            IconButton(onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join me as my accountability buddy on Lastic. Use code: ${pendingLink.inviteCode} (you'll only see milestone or slip alerts, never any browsing data)."
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share buddy invite"))
                            }) {
                                Icon(Icons.Filled.Share, contentDescription = "Share invite", tint = pal.heading)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { onDisconnect(pendingLink.id) }) {
                        Text("Cancel invite", color = pal.secondary)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            StickerButton(
                text = "Invite a buddy",
                onClick = onCreateInvite,
                style = StickerButtonStyle.PRIMARY_BLACK,
                testTag = "buddy_invite_button"
            )

            Spacer(Modifier.height(14.dp))
            StickerCard(modifier = Modifier.fillMaxWidth()) {
                Text("Or accept a friend's invite code", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = joinCodeInput,
                    onValueChange = { joinCodeInput = it.uppercase().take(16) },
                    placeholder = { Text("e.g. LST4920") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                StickerButton(
                    text = "Accept buddy invite",
                    onClick = {
                        if (joinCodeInput.isNotBlank()) {
                            onAcceptInvite(joinCodeInput)
                            joinCodeInput = ""
                        }
                    },
                    style = StickerButtonStyle.SECONDARY_WHITE,
                    height = 48.dp
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "Your buddy never sees what you watched or any links. Only that a slip or milestone happened.",
            style = MaterialTheme.typography.bodyMedium,
            color = pal.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun BuddyToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val pal = LocalLasticPalette.current
    StickerCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = pal.heading, modifier = Modifier.weight(1f))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(checkedTrackColor = pal.accent, checkedThumbColor = pal.onAccent)
            )
        }
    }
}

@Composable
fun SettingsScreen(
    profile: UserProfile,
    userEmail: String,
    isGoogleLinked: Boolean = true,
    isGuestAccount: Boolean = false,
    isLinkingGoogle: Boolean = false,
    onLinkGoogleAccount: () -> Unit = {},
    onUpgradeGuestToLocalAccount: suspend (String, String) -> Result<String> = { _, _ ->
        Result.failure(IllegalStateException("Account upgrade unavailable"))
    },
    protection: ProtectionState,
    soundEngine: SoundEngine? = null,
    strictMathGuard: Boolean = false,
    onToggleStrictMathGuard: (Boolean) -> Unit = {},
    onOpenPermissionWizard: () -> Unit = {},
    onOpenShop: () -> Unit = {},
    onUpdateProfile: ((UserProfile) -> UserProfile) -> Unit,
    onSetPin: (String?) -> Unit,
    onOpenPro: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteMyData: () -> Unit
) {
    val pal = LocalLasticPalette.current
    val visualStyle = LocalLasticStyle.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showSupportModal by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showExtensionGuide by remember { mutableStateOf(false) }
    var showPrivacyModal by remember { mutableStateOf(false) }
    var showPhotoCreditsModal by remember { mutableStateOf(false) }
    var showUpgradeGuestDialog by remember { mutableStateOf(false) }
    var showGuestSignOutConfirm by remember { mutableStateOf(false) }
    var upgradeUsername by remember { mutableStateOf("") }
    var upgradePassword by remember { mutableStateOf("") }
    var upgradeError by remember { mutableStateOf<String?>(null) }
    var upgradeLoading by remember { mutableStateOf(false) }
    var pinEntry by remember { mutableStateOf("") }

    if (showUpgradeGuestDialog) {
        AlertDialog(
            onDismissRequest = { if (!upgradeLoading) showUpgradeGuestDialog = false },
            containerColor = pal.softSurface,
            title = {
                Text("Save Guest Progress", style = MaterialTheme.typography.headlineMedium, color = pal.heading)
            },
            text = {
                Column {
                    Text(
                        "Create a local username and password to keep your streak, XP, and urge logs on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.secondary
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = upgradeUsername,
                        onValueChange = { raw ->
                            upgradeUsername = raw.filter { it.isLetterOrDigit() || it == '_' }.take(20)
                            upgradeError = null
                        },
                        label = { Text("Username (3-20 chars)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upgrade_guest_username")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = upgradePassword,
                        onValueChange = {
                            upgradePassword = it.take(64)
                            upgradeError = null
                        },
                        label = { Text("Password (6+ chars)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upgrade_guest_password")
                    )
                    if (upgradeError != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = upgradeError ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = pal.accent
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !upgradeLoading,
                    onClick = {
                        upgradeLoading = true
                        upgradeError = null
                        scope.launch {
                            val res = onUpgradeGuestToLocalAccount(upgradeUsername, upgradePassword)
                            upgradeLoading = false
                            if (res.isSuccess) {
                                upgradeUsername = ""
                                upgradePassword = ""
                                showUpgradeGuestDialog = false
                            } else {
                                upgradeError = res.exceptionOrNull()?.localizedMessage ?: "Could not save account"
                            }
                        }
                    },
                    modifier = Modifier.testTag("upgrade_guest_submit")
                ) {
                    Text(if (upgradeLoading) "SAVING..." else "SAVE ACCOUNT", color = pal.accent)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !upgradeLoading,
                    onClick = { showUpgradeGuestDialog = false }
                ) {
                    Text("CANCEL", color = pal.secondary)
                }
            }
        )
    }

    if (showGuestSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showGuestSignOutConfirm = false },
            containerColor = pal.softSurface,
            title = { Text("Sign out of Guest mode?", style = MaterialTheme.typography.headlineMedium, color = pal.heading) },
            text = {
                Text(
                    "Your Guest data stays on this device until you resume Guest mode or delete it. You can also save it to a username or link Google first.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.secondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showGuestSignOutConfirm = false
                    onSignOut()
                }) { Text("SIGN OUT", color = pal.accent) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showGuestSignOutConfirm = false
                    showUpgradeGuestDialog = true
                }) { Text("SAVE ACCOUNT FIRST", color = pal.heading) }
            }
        )
    }

    if (showPrivacyModal) {
        AlertDialog(
            onDismissRequest = { showPrivacyModal = false },
            containerColor = pal.softSurface,
            title = { Text("Privacy Policy & Play Disclosures", style = MaterialTheme.typography.headlineMedium, color = pal.heading) },
            text = {
                Text(
                    "1. AccessibilityService Disclosure: Lastic inspects on-device window/view labels solely to detect private/incognito browsing sessions or blocked media and display your delay gate and STOP notifications. Lastic NEVER records, uploads, or shares browsing URLs, keystrokes, or history.\n\n" +
                        "2. Screen Overlay Shield: Used only to render the delay timer over detected distracting screens.\n\n" +
                        "3. Photos & Media: Uses Android's zero-permission Photo Picker; chosen images stay locally in private app storage.\n\n" +
                        "4. Account & Cloud Deletion: Google Sign-In backs up your streak/XP cleanly in Firebase Firestore. Tap DELETE MY DATA anytime to erase your account data.\n\n" +
                        "5. Wellness Notice: Lastic is a self-help habit tool, not medical advice or clinical treatment.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.secondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyModal = false }) { Text("CLOSE", color = pal.accent) }
            }
        )
    }

    if (showPhotoCreditsModal) {
        AlertDialog(
            onDismissRequest = { showPhotoCreditsModal = false },
            containerColor = pal.softSurface,
            title = { Text("Photo Credits & Open Licenses", style = MaterialTheme.typography.headlineMedium, color = pal.heading) },
            text = {
                Text(
                    "Lastic features original Hollow Knight-inspired companions plus the custom character artwork you provided for Miku, Teto, Waguri, Rem, and Beako.\n\n" +
                        "You can also upload your own gallery photo or build a custom companion in the Shop.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.secondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showPhotoCreditsModal = false }) { Text("CLOSE", color = pal.accent) }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete all your data?", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Text(
                    "This permanently deletes your profile, streak, urge logs, leaderboard entry, and buddy links.",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteMyData()
                }) { Text("DELETE EVERYTHING", color = pal.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("CANCEL") }
            }
        )
    }

    if (showSupportModal) {
        AlertDialog(
            onDismissRequest = { showSupportModal = false },
            title = { Text("Help & Support", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Text(
                    "Lastic is a self-help habit tool, not medical care or therapy.\n\nIf you feel overwhelmed or hopeless, reach out to real human support:\n• US/Canada: Call or text 988 (free, 24/7)\n• Crisis Text Line: Text HOME to 741741\n• Worldwide directory: findahelpline.com",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                TextButton(onClick = { showSupportModal = false }) { Text("CLOSE") }
            }
        )
    }

    if (showExtensionGuide) {
        AlertDialog(
            onDismissRequest = { showExtensionGuide = false },
            title = { Text("Desktop & Android Protection", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Text(
                    "• Android Blocker: Enable Lastic in Android Accessibility Settings + Draw Over Other Apps so incognito tabs and blocked videos trigger the delay gate and 12 FPS lag mode.\n• Desktop Extension: Install Lastic Companion (Manifest V3) on Chrome, Edge, or Firefox and sign in with the same Google account so private windows sync.",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                TextButton(onClick = { showExtensionGuide = false }) { Text("GOT IT") }
            }
        )
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Set 4-Digit App PIN", style = MaterialTheme.typography.headlineMedium) },
            text = {
                OutlinedTextField(
                    value = pinEntry,
                    onValueChange = { pinEntry = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("4-digit PIN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pinEntry.length == 4) {
                        onSetPin(pinEntry)
                        pinEntry = ""
                        showPinDialog = false
                    }
                }) { Text("SAVE PIN") }
            },
            dismissButton = {
                TextButton(onClick = {
                    onSetPin(null)
                    pinEntry = ""
                    showPinDialog = false
                }) { Text("DISABLE PIN") }
            }
        )
    }

    if (showGoalDialog) {
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text("Choose streak goal", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column {
                    listOf(30L to "1 month", 60L to "2 months", 90L to "3 months", 180L to "6 months", 365L to "1 year").forEach { (days, label) ->
                        TextButton(onClick = {
                            onUpdateProfile { it.copy(goalDays = days) }
                            showGoalDialog = false
                        }) {
                            Text("$label ($days days)", color = pal.heading)
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineLarge, color = pal.heading)
        Spacer(Modifier.height(12.dp))

        // Lastic Studio Showcase Card
        StickerCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_studio_card"),
            backgroundColor = pal.accentSoft,
            borderColor = pal.accent,
            onClick = onOpenShop
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    LasticLogoBadge(logoStyle = visualStyle.logo, size = 38.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Lastic Studio", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                        Text(
                            "Customize companion, theme & home-screen logo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = pal.secondary
                        )
                    }
                }
                Icon(Icons.Filled.Palette, contentDescription = "Open Studio", tint = pal.accent)
            }
        }

        Spacer(Modifier.height(12.dp))

        // Account card
        StickerCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Account", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                TopPillBadge(
                    text = when {
                        isGoogleLinked -> "GOOGLE LINKED"
                        isGuestAccount -> "GUEST SESSION"
                        else -> "LOCAL ACCOUNT"
                    },
                    icon = if (isGoogleLinked) Icons.Filled.Check else null,
                    backgroundColor = if (isGoogleLinked) pal.accentSoft else pal.softFill,
                    borderColor = if (isGoogleLinked) pal.accent else pal.border
                )
            }
            Spacer(Modifier.height(4.dp))
            Text("${profile.nickname} • $userEmail", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
            if (!isGoogleLinked) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (isGuestAccount) {
                        "You're using Guest mode (saved on this device only). Save your progress with a username & password or link Google anytime for cloud backup, leaderboards, and buddies."
                    } else {
                        "Link your Google account anytime to back up your streak & XP to the cloud, join global leaderboards, and connect with an accountability buddy."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.secondary
                )
                Spacer(Modifier.height(10.dp))
                StickerButton(
                    text = if (isLinkingGoogle) "Linking Google Account..." else "Link Google Account",
                    onClick = onLinkGoogleAccount,
                    enabled = !isLinkingGoogle,
                    style = StickerButtonStyle.EMBER_ORANGE,
                    height = 48.dp,
                    testTag = "settings_link_google"
                )
                if (isGuestAccount) {
                    Spacer(Modifier.height(8.dp))
                    StickerButton(
                        text = "Save as Local Account",
                        onClick = {
                            upgradeError = null
                            showUpgradeGuestDialog = true
                        },
                        style = StickerButtonStyle.SECONDARY_WHITE,
                        height = 48.dp,
                        testTag = "settings_upgrade_guest"
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StickerButton(
                    text = "My goal (${profile.goalDays}d)",
                    onClick = { showGoalDialog = true },
                    style = StickerButtonStyle.SECONDARY_WHITE,
                    height = 46.dp,
                    modifier = Modifier.weight(1f)
                )
                StickerButton(
                    text = "Sign out",
                    onClick = {
                        if (isGuestAccount) showGuestSignOutConfirm = true else onSignOut()
                    },
                    style = StickerButtonStyle.PRIMARY_BLACK,
                    height = 46.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Android Protection Engine & Delay/Lag
        StickerCard(modifier = Modifier.fillMaxWidth()) {
            Text("Incognito Blocker & Delay Gate (Free)", style = MaterialTheme.typography.titleMedium, color = pal.heading)
            Spacer(Modifier.height(4.dp))
            var sliderDelay by remember(profile.delaySeconds) { mutableFloatStateOf(profile.delaySeconds.toFloat().coerceIn(10f, 60f)) }
            Text(
                "Delay gate timer: ${sliderDelay.toInt()}s",
                style = MaterialTheme.typography.bodyMedium,
                color = pal.secondary
            )
            Slider(
                value = sliderDelay,
                onValueChange = { secs -> sliderDelay = secs.coerceIn(10f, 60f) },
                onValueChangeFinished = {
                    val finalSecs = sliderDelay.toLong().coerceIn(10L, 60L)
                    if (finalSecs != profile.delaySeconds) {
                        onUpdateProfile { it.copy(delaySeconds = finalSecs) }
                    }
                },
                valueRange = 10f..60f,
                colors = SliderDefaults.colors(thumbColor = pal.accent, activeTrackColor = pal.accent)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StickerButton(
                    text = if (protection.accessibilityEnabled) "Blocker Active" else "Enable Blocker",
                    onClick = { onOpenPermissionWizard() },
                    style = if (protection.accessibilityEnabled) StickerButtonStyle.EMBER_ORANGE else StickerButtonStyle.PRIMARY_BLACK,
                    height = 46.dp,
                    modifier = Modifier.weight(1f)
                )
                StickerButton(
                    text = if (protection.overlayGranted) "Overlay OK" else "Allow Overlay",
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    },
                    style = StickerButtonStyle.SECONDARY_WHITE,
                    height = 46.dp,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            SettingsToggle(
                label = "Strict Anti-Bypass Math Guard (Pro)",
                checked = strictMathGuard && profile.proActive,
                onCheckedChange = { want ->
                    if (!profile.proActive) onOpenPro() else onToggleStrictMathGuard(want)
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onOpenPermissionWizard) {
                    Text("Open Permission Setup", color = pal.accent)
                }
                TextButton(onClick = { showExtensionGuide = true }) {
                    Text("How Blocker Works", color = pal.secondary)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Insult Level
        StickerCard(modifier = Modifier.fillMaxWidth()) {
            Text("Honesty Engine: Insult Level", style = MaterialTheme.typography.titleMedium, color = pal.heading)
            Text("Fires ONLY when proof shows you lied. Honest slips never get insulted.", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InsultLevel.entries.forEach { lvl ->
                    val selected = profile.resolvedInsultLevel() == lvl
                    StickerButton(
                        text = lvl.label,
                        onClick = { onUpdateProfile { it.copy(insultLevel = lvl.name) } },
                        style = if (selected) StickerButtonStyle.PRIMARY_BLACK else StickerButtonStyle.SECONDARY_WHITE,
                        height = 44.dp,
                        modifier = Modifier.weight(1f).testTag("settings_insult_${lvl.name}")
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Sound Effects
        StickerCard(modifier = Modifier.fillMaxWidth()) {
            Text("Sound Effects & Haptics", style = MaterialTheme.typography.titleMedium, color = pal.heading)
            Spacer(Modifier.height(6.dp))
            var sliderVolume by remember(profile.soundVolume) { mutableFloatStateOf(profile.soundVolume.toFloat().coerceIn(0f, 1f)) }
            Text("Volume: ${(sliderVolume * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = pal.secondary)
            Slider(
                value = sliderVolume,
                onValueChange = { v ->
                    sliderVolume = v.coerceIn(0f, 1f)
                    soundEngine?.volume = sliderVolume
                },
                onValueChangeFinished = {
                    onUpdateProfile { it.copy(soundVolume = sliderVolume.toDouble()) }
                },
                colors = SliderDefaults.colors(thumbColor = pal.accent, activeTrackColor = pal.accent)
            )
            SettingsToggle("Mute all sounds", profile.soundMuted) {
                onUpdateProfile { p -> p.copy(soundMuted = it) }
            }
            SettingsToggle("Haptic feedback", profile.hapticsEnabled) {
                onUpdateProfile { p -> p.copy(hapticsEnabled = it) }
            }
            SettingsToggle("Respect phone silent mode", profile.respectSilentMode) {
                onUpdateProfile { p -> p.copy(respectSilentMode = it) }
            }
            Spacer(Modifier.height(6.dp))
            Text("Sound Pack & Live Preview", style = MaterialTheme.typography.labelMedium, color = pal.secondary)
            Spacer(Modifier.height(6.dp))
            SoundPack.entries.forEach { pack ->
                val locked = pack.proOnly && !profile.proActive
                val active = profile.soundPack == pack.key
                StickerCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    selected = active,
                    backgroundColor = if (locked) pal.softFill else pal.background,
                    onClick = {
                        if (locked) onOpenPro() else {
                            onUpdateProfile { it.copy(soundPack = pack.key) }
                            soundEngine?.previewSoundPack(pack)
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (active) {
                                    Icon(Icons.Filled.Check, contentDescription = "Active", tint = pal.accent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                } else if (locked) {
                                    Icon(Icons.Filled.Lock, contentDescription = "Pro", tint = pal.muted, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(pack.title, style = MaterialTheme.typography.titleMedium, color = pal.heading)
                            }
                            Text(pack.subtitle, style = MaterialTheme.typography.bodyMedium, color = pal.muted)
                        }
                        if (soundEngine != null) {
                            IconButton(onClick = { soundEngine.previewSoundPack(pack) }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Preview ${pack.title}",
                                    tint = pal.accent
                                )
                            }
                        }
                    }
                }
            }
            if (soundEngine != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StickerButton(
                        text = "Bonk!",
                        onClick = { soundEngine.playMemeBonk() },
                        style = StickerButtonStyle.SECONDARY_WHITE,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    )
                    StickerButton(
                        text = "Pop!",
                        onClick = { soundEngine.playMemePop() },
                        style = StickerButtonStyle.SECONDARY_WHITE,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    )
                    StickerButton(
                        text = "Sparkle",
                        onClick = { soundEngine.playVfxSparkle() },
                        style = StickerButtonStyle.SECONDARY_WHITE,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StickerButton(
                        text = "Test Gate Alert",
                        onClick = { soundEngine.playGateBlocked() },
                        style = StickerButtonStyle.SECONDARY_WHITE,
                        height = 44.dp,
                        modifier = Modifier.weight(1f)
                    )
                    StickerButton(
                        text = "Test Fanfare",
                        onClick = { soundEngine.playLevelUp() },
                        style = StickerButtonStyle.SECONDARY_WHITE,
                        height = 44.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Privacy, Notifications, Accessibility & Calories
        StickerCard(modifier = Modifier.fillMaxWidth()) {
            Text("Preferences & Privacy", style = MaterialTheme.typography.titleMedium, color = pal.heading)
            Spacer(Modifier.height(6.dp))
            SettingsToggle("Show me on Leaderboards (nickname only)", profile.leaderboardOptIn) {
                onUpdateProfile { p -> p.copy(leaderboardOptIn = it) }
            }
            SettingsToggle("Stopped-early resets streak", profile.stoppedEarlyResetsStreak) {
                onUpdateProfile { p -> p.copy(stoppedEarlyResetsStreak = it) }
            }
            SettingsToggle("Calories estimates (opt-in)", profile.caloriesEnabled) {
                onUpdateProfile { p -> p.copy(caloriesEnabled = it) }
            }
            SettingsToggle("High-contrast mode", profile.highContrast) {
                onUpdateProfile { p -> p.copy(highContrast = it) }
            }
            SettingsToggle("Reduce motion", profile.reduceMotion) {
                onUpdateProfile { p -> p.copy(reduceMotion = it) }
            }
            SettingsToggle("Riskiest-hour reminders", profile.notifyRiskHours) {
                onUpdateProfile { p -> p.copy(notifyRiskHours = it) }
            }
            SettingsToggle("Neutral lock-screen notifications", profile.neutralNotifications) {
                onUpdateProfile { p -> p.copy(neutralNotifications = it) }
            }
            SettingsToggle("Neutral stealth header ('Focus Notes')", profile.neutralAppIcon) {
                onUpdateProfile { p -> p.copy(neutralAppIcon = it) }
            }
            Spacer(Modifier.height(8.dp))
            StickerButton(
                text = if (profile.pinEnabled) "PIN Lock: Enabled (Edit)" else "Set App Lock PIN",
                onClick = { showPinDialog = true },
                style = StickerButtonStyle.SECONDARY_WHITE,
                height = 46.dp
            )
        }

        Spacer(Modifier.height(12.dp))

        StickerCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenPro) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Subscription", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                TopPillBadge(text = if (profile.proActive) "PRO (${profile.proPlan})" else "FREE")
            }
        }

        Spacer(Modifier.height(8.dp))

        StickerCard(modifier = Modifier.fillMaxWidth(), onClick = { showSupportModal = true }) {
            Text("Help & Support", style = MaterialTheme.typography.titleMedium, color = pal.heading)
            Text("Self-help disclaimer and free crisis resources", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
        }

        Spacer(Modifier.height(8.dp))

        StickerCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_privacy_disclosures"),
            onClick = { showPrivacyModal = true }
        ) {
            Text("Privacy Policy & Play Disclosures", style = MaterialTheme.typography.titleMedium, color = pal.heading)
            Text("AccessibilityService scope, local media, cloud backup & deletion rights", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
        }

        Spacer(Modifier.height(8.dp))

        StickerCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_photo_credits"),
            onClick = { showPhotoCreditsModal = true }
        ) {
            Text("Photo Credits & Artwork", style = MaterialTheme.typography.titleMedium, color = pal.heading)
            Text("Hollow Knight inspired originals & user-provided companion artwork", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
        }

        Spacer(Modifier.height(16.dp))
        TextButton(
            onClick = { showDeleteConfirm = true },
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("settings_delete_data")
        ) {
            Text("DELETE MY DATA", style = MaterialTheme.typography.labelLarge, color = pal.heading)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val pal = LocalLasticPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = pal.heading, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = pal.accent, checkedThumbColor = pal.onAccent)
        )
    }
}
