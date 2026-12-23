package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.audio.SoundEngine
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.data.model.BlazeMood
import com.example.data.model.SoundPack
import com.example.ui.components.BlazeMascot
import com.example.ui.components.BlazeSpeechRow
import com.example.ui.components.ProgressPillBar
import com.example.ui.components.StickerButton
import com.example.ui.components.StickerButtonStyle
import com.example.ui.components.StickerCard
import com.example.ui.components.StreakGoalRing
import com.example.ui.components.TopPillBadge
import com.example.ui.state.OnboardingDraft
import com.example.ui.theme.LocalLasticPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class OnboardingStep {
    WELCOME,
    QUESTIONS,
    GOAL,
    ACCOUNT
}

@Composable
fun PreAuthOnboardingFlow(
    draft: OnboardingDraft,
    onDraftChange: (OnboardingDraft) -> Unit,
    onCreateLocalAccount: suspend (String, String, OnboardingDraft) -> Result<String>,
    onSignInLocalAccount: suspend (String, String) -> Result<String>,
    onContinueAsGuest: suspend (OnboardingDraft) -> Result<String>,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var step by remember { mutableStateOf(OnboardingStep.WELCOME) }
    var questionIndex by remember { mutableIntStateOf(0) }
    var isSignInMode by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var isAuthLoading by remember { mutableStateOf(false) }
    var showGuestConfirmDialog by remember { mutableStateOf(false) }

    val pal = LocalLasticPalette.current

    if (showGuestConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!isAuthLoading) showGuestConfirmDialog = false },
            containerColor = pal.softSurface,
            title = {
                Text(
                    "Continue as Guest?",
                    style = MaterialTheme.typography.headlineMedium,
                    color = pal.heading
                )
            },
            text = {
                Text(
                    "Confirm you are 18 or older to enter Guest mode. Your streak, urges, and XP are saved on this device, and you can upgrade to a username or link Google anytime in Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.secondary
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isAuthLoading,
                    onClick = {
                        showGuestConfirmDialog = false
                        authError = null
                        isAuthLoading = true
                        val confirmedDraft = draft.copy(adultConfirmed = true)
                        onDraftChange(confirmedDraft)
                        scope.launch {
                            val res = onContinueAsGuest(confirmedDraft)
                            isAuthLoading = false
                            if (res.isSuccess) {
                                onAuthSuccess()
                            } else {
                                authError = res.exceptionOrNull()?.localizedMessage ?: "Could not enter Guest mode"
                            }
                        }
                    },
                    modifier = Modifier.testTag("guest_confirm_enter")
                ) {
                    Text("I'm 18+ • Enter Guest", color = pal.accent)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isAuthLoading,
                    onClick = { showGuestConfirmDialog = false }
                ) {
                    Text("Cancel", color = pal.secondary)
                }
            }
        )
    }
    // Silent sign-in check on startup for returning Google users
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = pal.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .padding(horizontal = 22.dp, vertical = 16.dp)
            ) {
                when (step) {
                    OnboardingStep.WELCOME -> {
                        Spacer(Modifier.weight(1f))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            BlazeMascot(
                                mood = BlazeMood.HAPPY,
                                size = 148.dp,
                                tilted = true
                            )
                            Spacer(Modifier.height(22.dp))
                            Text(
                                text = "Quit for good.\nFree.",
                                style = MaterialTheme.typography.displayLarge,
                                color = pal.heading,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Delays, lag, and a companion that stays on your side.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = pal.secondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(14.dp))
                            StickerCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("welcome_honest_warning"),
                                backgroundColor = pal.noteBg,
                                borderColor = pal.accent,
                                shelfColor = pal.border,
                                tiltDegrees = -1.2f
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Warning,
                                        contentDescription = "Important warning",
                                        tint = pal.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Real talk before you start",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = pal.heading
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "This app will NOT work if you yourself don't want to quit. Lastic builds friction and STOP alerts — your willpower still makes the final call.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = pal.heading
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        StickerButton(
                            text = "Get started",
                            onClick = {
                                isSignInMode = false
                                authError = null
                                step = OnboardingStep.QUESTIONS
                                questionIndex = 0
                            },
                            style = StickerButtonStyle.PRIMARY_BLACK,
                            testTag = "welcome_get_started"
                        )
                        Spacer(Modifier.height(12.dp))
                        StickerButton(
                            text = "I already have an account",
                            onClick = {
                                isSignInMode = true
                                authError = null
                                onDraftChange(draft.copy(adultConfirmed = false))
                                step = OnboardingStep.ACCOUNT
                            },
                            style = StickerButtonStyle.SECONDARY_WHITE,
                            testTag = "welcome_existing_account"
                        )
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = {
                                authError = null
                                showGuestConfirmDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("welcome_guest_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PersonOutline,
                                contentDescription = "Continue as Guest",
                                tint = pal.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Continue as Guest",
                                style = MaterialTheme.typography.titleMedium,
                                color = pal.heading
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    OnboardingStep.QUESTIONS -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (questionIndex > 0) questionIndex -= 1
                                    else step = OnboardingStep.WELCOME
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = pal.heading)
                            }
                            Spacer(Modifier.width(8.dp))
                            ProgressPillBar(
                                progress = (questionIndex + 1) / 3f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(18.dp))

                        val scroll = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(scroll)
                        ) {
                            when (questionIndex) {
                                0 -> {
                                    BlazeSpeechRow(
                                        mood = BlazeMood.CURIOUS,
                                        message = "How long has this been a problem?"
                                    )
                                    Spacer(Modifier.height(20.dp))
                                    val options = listOf("Under 6 months", "1 to 2 years", "3+ years", "Since forever")
                                    options.forEach { opt ->
                                        StickerCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp),
                                            selected = draft.problemDuration == opt,
                                            onClick = { onDraftChange(draft.copy(problemDuration = opt)) }
                                        ) {
                                            Text(opt, style = MaterialTheme.typography.titleMedium, color = pal.heading)
                                        }
                                    }
                                }

                                1 -> {
                                    BlazeSpeechRow(
                                        mood = BlazeMood.CURIOUS,
                                        message = "When do urges hit? (Pick all that fit)"
                                    )
                                    Spacer(Modifier.height(20.dp))
                                    val options = listOf("Late night", "Bored", "Stressed", "Lonely", "After scrolling")
                                    options.forEach { opt ->
                                        val isSelected = draft.urgeTriggers.contains(opt)
                                        StickerCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp),
                                            selected = isSelected,
                                            onClick = {
                                                val next = if (isSelected) draft.urgeTriggers - opt else draft.urgeTriggers + opt
                                                onDraftChange(draft.copy(urgeTriggers = next.ifEmpty { setOf(opt) }))
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(opt, style = MaterialTheme.typography.titleMedium, color = pal.heading)
                                                if (isSelected) {
                                                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = pal.heading)
                                                }
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    BlazeSpeechRow(
                                        mood = BlazeMood.HAPPY,
                                        message = "What do you want back?"
                                    )
                                    Spacer(Modifier.height(20.dp))
                                    val options = listOf("Focus", "Confidence", "Relationships", "Time", "Energy")
                                    options.forEach { opt ->
                                        val isSelected = draft.goalsWanted.contains(opt)
                                        StickerCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp),
                                            selected = isSelected,
                                            onClick = {
                                                val next = if (isSelected) draft.goalsWanted - opt else draft.goalsWanted + opt
                                                onDraftChange(draft.copy(goalsWanted = next.ifEmpty { setOf(opt) }))
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(opt, style = MaterialTheme.typography.titleMedium, color = pal.heading)
                                                if (isSelected) {
                                                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = pal.heading)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        StickerButton(
                            text = "Continue",
                            onClick = {
                                if (questionIndex < 2) questionIndex += 1
                                else step = OnboardingStep.GOAL
                            },
                            testTag = "questions_continue"
                        )
                    }

                    OnboardingStep.GOAL -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                step = OnboardingStep.QUESTIONS
                                questionIndex = 2
                            }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = pal.heading)
                            }
                            Spacer(Modifier.width(8.dp))
                            ProgressPillBar(progress = 0.85f, modifier = Modifier.weight(1f))
                        }

                        val scroll = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(scroll),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(Modifier.height(8.dp))
                            BlazeSpeechRow(
                                mood = BlazeMood.CURIOUS,
                                message = "How long are we going for?"
                            )
                            Spacer(Modifier.height(14.dp))
                            StreakGoalRing(
                                progress = 0.08f,
                                centerValue = draft.goalDays.toString(),
                                centerLabel = "DAYS",
                                ringSize = 132.dp,
                                strokeWidth = 12.dp
                            )
                            Spacer(Modifier.height(14.dp))

                            val goalOptions = listOf(
                                Triple(30L, "1 month", "bare minimum"),
                                Triple(60L, "2 months", "now you're trying"),
                                Triple(90L, "3 months", "now we're talking"),
                                Triple(180L, "6 months", "respect"),
                                Triple(365L, "1 year", "legend")
                            )
                            goalOptions.forEach { (days, title, sub) ->
                                StickerCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .testTag("goal_option_$days"),
                                    selected = draft.goalDays == days,
                                    onClick = { onDraftChange(draft.copy(goalDays = days)) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(title, style = MaterialTheme.typography.titleMedium, color = pal.heading)
                                        Text(sub, style = MaterialTheme.typography.bodyMedium, color = pal.muted)
                                    }
                                }
                            }

                            AnimatedVisibility(visible = draft.goalDays == 30L) {
                                StickerCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .testTag("goal_1_month_note"),
                                    backgroundColor = pal.noteBg,
                                    borderColor = pal.accent,
                                    shelfColor = pal.border,
                                    tiltDegrees = -1.8f
                                ) {
                                    Text(
                                        text = "Just one month? That's all you think you've got? Fine. Prove us wrong.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = pal.heading
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }

                        val buttonLabel = when (draft.goalDays) {
                            30L -> "OK, I'll do 1 month"
                            60L -> "OK, I'll do 2 months"
                            90L -> "OK, I'll do 3 months"
                            180L -> "OK, I'll do 6 months"
                            else -> "OK, I'll do 1 year"
                        }
                        StickerButton(
                            text = buttonLabel,
                            onClick = { step = OnboardingStep.ACCOUNT },
                            testTag = "goal_confirm_button"
                        )
                    }

                    OnboardingStep.ACCOUNT -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                authError = null
                                step = if (isSignInMode) OnboardingStep.WELCOME else OnboardingStep.GOAL
                            }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = pal.heading)
                            }
                            Spacer(Modifier.width(8.dp))
                            ProgressPillBar(progress = 1f, modifier = Modifier.weight(1f))
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StickerButton(
                                text = "Create Account",
                                onClick = {
                                    isSignInMode = false
                                    authError = null
                                },
                                style = if (!isSignInMode) StickerButtonStyle.PRIMARY_BLACK else StickerButtonStyle.SECONDARY_WHITE,
                                height = 44.dp,
                                modifier = Modifier.weight(1f).testTag("account_tab_create")
                            )
                            StickerButton(
                                text = "Log In",
                                onClick = {
                                    isSignInMode = true
                                    authError = null
                                },
                                style = if (isSignInMode) StickerButtonStyle.PRIMARY_BLACK else StickerButtonStyle.SECONDARY_WHITE,
                                height = 44.dp,
                                modifier = Modifier.weight(1f).testTag("account_tab_login")
                            )
                        }

                        val scroll = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(scroll)
                        ) {
                            Spacer(Modifier.height(12.dp))
                            BlazeSpeechRow(
                                mood = if (isSignInMode) BlazeMood.CURIOUS else BlazeMood.HAPPY,
                                message = if (isSignInMode) {
                                    "Welcome back! Log in with your username & password or Google."
                                } else {
                                    "Start with just a username & password — no Google account needed. You can link Google anytime in Settings."
                                }
                            )
                            Spacer(Modifier.height(14.dp))

                            Text(
                                text = "USERNAME",
                                style = MaterialTheme.typography.labelMedium,
                                color = pal.secondary
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = draft.username,
                                onValueChange = { raw ->
                                    val filtered = raw.filter { it.isLetterOrDigit() || it == '_' }.take(20)
                                    onDraftChange(draft.copy(username = filtered))
                                },
                                placeholder = { Text("e.g. steady_bug (3-20 chars)") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = pal.heading,
                                    unfocusedBorderColor = pal.border,
                                    focusedContainerColor = pal.softSurface,
                                    unfocusedContainerColor = pal.softSurface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("account_username_input")
                            )

                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "PASSWORD",
                                style = MaterialTheme.typography.labelMedium,
                                color = pal.secondary
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = draft.password,
                                onValueChange = { onDraftChange(draft.copy(password = it.take(64))) },
                                placeholder = { Text(if (isSignInMode) "Enter password" else "At least 6 characters") },
                                singleLine = true,
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                            tint = pal.secondary
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = pal.heading,
                                    unfocusedBorderColor = pal.border,
                                    focusedContainerColor = pal.softSurface,
                                    unfocusedContainerColor = pal.softSurface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("account_password_input")
                            )

                            if (!isSignInMode) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "NICKNAME (OPTIONAL — DEFAULTS TO USERNAME)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = pal.secondary
                                )
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = draft.nickname,
                                    onValueChange = { onDraftChange(draft.copy(nickname = it.take(24))) },
                                    placeholder = { Text("What should your companion call you?") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = pal.heading,
                                        unfocusedBorderColor = pal.border,
                                        focusedContainerColor = pal.softSurface,
                                        unfocusedContainerColor = pal.softSurface
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("account_nickname_input")
                                )

                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onDraftChange(draft.copy(adultConfirmed = !draft.adultConfirmed))
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = draft.adultConfirmed,
                                        onCheckedChange = { onDraftChange(draft.copy(adultConfirmed = it)) },
                                        colors = CheckboxDefaults.colors(checkedColor = pal.primary),
                                        modifier = Modifier.testTag("account_adult_checkbox")
                                    )
                                    Text(
                                        text = "I'm 18 or older (required)",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = pal.heading
                                    )
                                }

                                Spacer(Modifier.height(6.dp))
                                StickerCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    backgroundColor = pal.softFill
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Lock the app with a PIN", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                                            Text("Optional 4-digit privacy lock", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
                                        }
                                        Switch(
                                            checked = draft.pinEnabled,
                                            onCheckedChange = { onDraftChange(draft.copy(pinEnabled = it)) },
                                            colors = SwitchDefaults.colors(checkedTrackColor = pal.primary)
                                        )
                                    }
                                    if (draft.pinEnabled) {
                                        Spacer(Modifier.height(10.dp))
                                        OutlinedTextField(
                                            value = draft.pinCode,
                                            onValueChange = { raw ->
                                                val digits = raw.filter { it.isDigit() }.take(4)
                                                onDraftChange(draft.copy(pinCode = digits))
                                            },
                                            placeholder = { Text("Enter 4-digit PIN") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                StickerCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    backgroundColor = pal.accentSoft,
                                    borderColor = pal.accent
                                ) {
                                    Text("Honest Warning & Honesty Engine", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "No blocker can stop you if you don't truly want to quit yourself. Use Lastic as backup for your own decision — and if you lie after passing a blocked window, your companion will call it out.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = pal.heading
                                    )
                                }
                            }

                            if (authError != null) {
                                Spacer(Modifier.height(10.dp))
                                StickerCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    backgroundColor = pal.accentSoft,
                                    borderColor = pal.accent
                                ) {
                                    Text(
                                        text = authError ?: "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = pal.heading
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }

                        if (isAuthLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = pal.accent)
                            }
                        } else {
                            if (isSignInMode) {
                                StickerButton(
                                    text = "Log in with Username",
                                    onClick = {
                                        if (draft.username.trim().length < 3 || draft.password.isEmpty()) {
                                            authError = "Enter your username and password."
                                            return@StickerButton
                                        }
                                        authError = null
                                        isAuthLoading = true
                                        scope.launch {
                                            val res = onSignInLocalAccount(draft.username, draft.password)
                                            isAuthLoading = false
                                            if (res.isSuccess) {
                                                onAuthSuccess()
                                            } else {
                                                authError = res.exceptionOrNull()?.localizedMessage ?: "Login failed"
                                            }
                                        }
                                    },
                                    style = StickerButtonStyle.PRIMARY_BLACK,
                                    testTag = "account_local_signin"
                                )
                            } else {
                                StickerButton(
                                    text = "Create Account (No Google Needed)",
                                    onClick = {
                                        if (!draft.adultConfirmed) {
                                            authError = "You must confirm you are 18 or older to continue."
                                            return@StickerButton
                                        }
                                        if (draft.pinEnabled && draft.pinCode.length != 4) {
                                            authError = "Enter a 4-digit PIN or turn off PIN lock."
                                            return@StickerButton
                                        }
                                        authError = null
                                        isAuthLoading = true
                                        scope.launch {
                                            val res = onCreateLocalAccount(draft.username, draft.password, draft)
                                            isAuthLoading = false
                                            if (res.isSuccess) {
                                                onAuthSuccess()
                                            } else {
                                                authError = res.exceptionOrNull()?.localizedMessage ?: "Could not create account"
                                            }
                                        }
                                    },
                                    style = StickerButtonStyle.PRIMARY_BLACK,
                                    testTag = "account_local_signup"
                                )
                            }

                            Spacer(Modifier.height(8.dp))
                            StickerButton(
                                text = "Or Continue with Google",
                                onClick = {
                                    if (!isSignInMode && !draft.adultConfirmed) {
                                        authError = "You must confirm you are 18 or older to continue."
                                        return@StickerButton
                                    }
                                    if (!isSignInMode && draft.pinEnabled && draft.pinCode.length != 4) {
                                        authError = "Enter a 4-digit PIN or turn off PIN lock."
                                        return@StickerButton
                                    }
                                    authError = null
                                    isAuthLoading = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isAuthLoading = false
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isAuthLoading = false
                                            authError = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isAuthLoading = false
                                        }
                                    )
                                },
                                style = StickerButtonStyle.SECONDARY_WHITE,
                                height = 50.dp,
                                testTag = "account_google_signin"
                            )
                            Spacer(Modifier.height(8.dp))
                            StickerButton(
                                text = "Continue as Guest",
                                leadingIcon = Icons.Filled.PersonOutline,
                                onClick = {
                                    if (!isSignInMode && !draft.adultConfirmed) {
                                        authError = "You must confirm you are 18 or older to continue."
                                        return@StickerButton
                                    }
                                    if (!isSignInMode && draft.pinEnabled && draft.pinCode.length != 4) {
                                        authError = "Enter a 4-digit PIN or turn off PIN lock."
                                        return@StickerButton
                                    }
                                    if (isSignInMode && !draft.adultConfirmed) {
                                        showGuestConfirmDialog = true
                                        return@StickerButton
                                    }
                                    authError = null
                                    isAuthLoading = true
                                    scope.launch {
                                        val res = onContinueAsGuest(draft)
                                        isAuthLoading = false
                                        if (res.isSuccess) {
                                            onAuthSuccess()
                                        } else {
                                            authError = res.exceptionOrNull()?.localizedMessage ?: "Could not enter Guest mode"
                                        }
                                    }
                                },
                                style = StickerButtonStyle.SECONDARY_WHITE,
                                height = 48.dp,
                                testTag = "account_guest_signin"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FreeVsProScreen(
    isStandaloneTab: Boolean,
    currentProActive: Boolean,
    currentPlan: String,
    soundEngine: SoundEngine? = null,
    onSelectPlan: (plan: String, proActive: Boolean) -> Unit,
    onRestorePurchase: () -> Unit,
    onStayFree: () -> Unit
) {
    val pal = LocalLasticPalette.current
    var selectedPlan by remember { mutableStateOf(if (currentPlan == "monthly") "monthly" else "yearly") }
    var statusNote by remember { mutableStateOf<String?>(null) }

    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!isStandaloneTab) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = onStayFree) {
                    Icon(Icons.Filled.Close, contentDescription = "Stay free", tint = pal.heading)
                }
            }
        }
        BlazeSpeechRow(
            mood = if (currentProActive) BlazeMood.PROUD else BlazeMood.HAPPY,
            message = if (currentProActive) {
                "Lastic Pro is unlocked! Try the signature sound packs and brain-reset games."
            } else {
                "Everything that blocks porn & tracks streaks stays 100% free forever."
            }
        )
        Spacer(Modifier.height(16.dp))

        StickerCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = pal.softFill
        ) {
            TopPillBadge(text = "FREE FOREVER", backgroundColor = pal.background)
            Spacer(Modifier.height(8.dp))
            listOf(
                "Incognito browser blocker + screen overlay shield",
                "Delay gate (10-60s) & 12 FPS Lag mode",
                "20s video warning popups",
                "Streak ring, Urge Mode, workouts & Honesty Engine",
                "Quests, ranks, badges & accountability buddy"
            ).forEach { feat ->
                Row(
                    modifier = Modifier.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = pal.heading, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(feat, style = MaterialTheme.typography.bodyMedium, color = pal.heading)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        StickerCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = pal.softSurface,
            borderColor = pal.accent
        ) {
            TopPillBadge(text = "LASTIC PRO (WORTH EVERY CENT)", backgroundColor = pal.accentSoft, borderColor = pal.accent)
            Spacer(Modifier.height(8.dp))
            listOf(
                "4 Signature Sound Packs: Taiko Drums, Crystal Synth, 8-Bit Spark, Thunder Focus",
                "Strict Anti-Bypass Math Guard after Delay Gate countdown",
                "2 Exclusive Urge Games: Memory Lastic Match & Speed Math Sprint",
                "Bigger clean shows, recipes & calming loops allowlist",
                "Unlimited 30+ day history, hourly trigger map & stealth mode"
            ).forEach { feat ->
                Row(
                    modifier = Modifier.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = pal.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(feat, style = MaterialTheme.typography.bodyMedium, color = pal.heading)
                }
            }

            if (soundEngine != null) {
                Spacer(Modifier.height(10.dp))
                Text("PREVIEW PRO SOUND PACKS (TAP TO HEAR)", style = MaterialTheme.typography.labelSmall, color = pal.secondary)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoundPack.entries.filter { it.proOnly }.forEach { pack ->
                        StickerButton(
                            text = pack.title,
                            onClick = { soundEngine.previewSoundPack(pack) },
                            style = StickerButtonStyle.SECONDARY_WHITE,
                            height = 42.dp,
                            leadingIcon = Icons.AutoMirrored.Filled.VolumeUp,
                            modifier = Modifier.width(152.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        StickerCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = pal.softFill
        ) {
            Text("How Lastic Pro Works", style = MaterialTheme.typography.titleMedium, color = pal.heading)
            Spacer(Modifier.height(4.dp))
            Text(
                "1. Tap Try Pro Free for 7 days — unlocks Pro sound packs, Strict Math Guard, Memory/Math urge games, and full stats immediately.\n" +
                    "2. Syncs across your Google account & Desktop Extension.\n" +
                    "3. Cancel or switch back to Free anytime in one tap. Google Play Billing handles real charges on release builds.",
                style = MaterialTheme.typography.bodyMedium,
                color = pal.secondary
            )
        }

        Spacer(Modifier.height(14.dp))

        StickerCard(
            modifier = Modifier.fillMaxWidth(),
            selected = selectedPlan == "yearly",
            onClick = { selectedPlan = "yearly" }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Yearly", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                        Spacer(Modifier.width(8.dp))
                        TopPillBadge(text = "BEST VALUE", backgroundColor = pal.accent, textColor = pal.onAccent, borderColor = pal.accent)
                    }
                    Text("7 days free first (~8¢/day)", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
                }
                Text("$29.99/yr", style = MaterialTheme.typography.titleLarge, color = pal.heading)
            }
        }

        Spacer(Modifier.height(8.dp))

        StickerCard(
            modifier = Modifier.fillMaxWidth(),
            selected = selectedPlan == "monthly",
            onClick = { selectedPlan = "monthly" }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Monthly", style = MaterialTheme.typography.titleMedium, color = pal.heading)
                    Text("Cancel anytime", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
                }
                Text("$4.99/mo", style = MaterialTheme.typography.titleLarge, color = pal.heading)
            }
        }

        if (statusNote != null) {
            Spacer(Modifier.height(8.dp))
            Text(statusNote ?: "", style = MaterialTheme.typography.bodyMedium, color = pal.accent)
        }

        Spacer(Modifier.height(16.dp))

        StickerButton(
            text = if (currentProActive) "Pro Active ($currentPlan)" else "Try Pro free for 7 days",
            onClick = {
                soundEngine?.playMilestoneFanfare()
                onSelectPlan(selectedPlan, true)
                statusNote = "Pro unlocked! All 5 sound packs, Strict Math Guard, Pro urge games, and full insights are now active."
            },
            style = if (currentProActive) StickerButtonStyle.EMBER_ORANGE else StickerButtonStyle.PRIMARY_BLACK,
            testTag = "pro_start_trial"
        )

        if (currentProActive && isStandaloneTab) {
            Spacer(Modifier.height(10.dp))
            StickerButton(
                text = "Switch back to Free",
                onClick = {
                    onSelectPlan("free", false)
                    statusNote = "Switched back to Free. Core blocker & streaks remain active."
                },
                style = StickerButtonStyle.SECONDARY_WHITE,
                testTag = "pro_switch_free"
            )
        }

        if (!isStandaloneTab) {
            Spacer(Modifier.height(10.dp))
            StickerButton(
                text = "No thanks, stay free",
                onClick = onStayFree,
                style = StickerButtonStyle.SECONDARY_WHITE,
                testTag = "pro_stay_free"
            )
        }

        Spacer(Modifier.height(6.dp))
        TextButton(onClick = {
            onRestorePurchase()
            statusNote = "Restore check complete."
        }) {
            Text("Restore purchase", style = MaterialTheme.typography.labelLarge, color = pal.secondary)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun PinLockGateScreen(
    cooldownUntilMs: Long,
    onVerifyPin: suspend (String) -> Boolean
) {
    val pal = LocalLasticPalette.current
    val scope = rememberCoroutineScope()
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(cooldownUntilMs) {
        while (cooldownUntilMs > System.currentTimeMillis()) {
            nowMs = System.currentTimeMillis()
            delay(500L)
        }
        nowMs = System.currentTimeMillis()
    }

    val cooldownRemaining = ((cooldownUntilMs - nowMs) / 1000L).coerceAtLeast(0L)

    Surface(modifier = Modifier.fillMaxSize(), color = pal.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = pal.heading, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text("Enter your 4-digit PIN", style = MaterialTheme.typography.headlineMedium, color = pal.heading)
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = pinInput,
                onValueChange = { raw ->
                    val d = raw.filter { it.isDigit() }.take(4)
                    pinInput = d
                    if (d.length == 4 && cooldownRemaining == 0L) {
                        scope.launch {
                            val ok = onVerifyPin(d)
                            if (!ok) {
                                pinInput = ""
                                errorMsg = "Incorrect PIN. 5 wrong tries triggers a 30s cooldown."
                            }
                        }
                    }
                },
                placeholder = { Text("••••") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.width(180.dp)
            )

            if (cooldownRemaining > 0L) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Too many attempts. Wait ${cooldownRemaining}s.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = pal.accent
                )
            } else if (errorMsg != null) {
                Spacer(Modifier.height(12.dp))
                Text(errorMsg ?: "", style = MaterialTheme.typography.bodyMedium, color = pal.secondary, textAlign = TextAlign.Center)
            }
        }
    }
}
