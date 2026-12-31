package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Scoreboard
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.local.AppStrings
import com.example.data.local.LocalAppPreferences
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.evaluatePasswordStrength
import com.example.data.remote.isEmailVerificationRequired
import com.example.data.remote.isValidEmailAddress
import com.example.data.remote.normalizeAuthEmail
import com.example.data.remote.onGoogleSignInClicked
import com.example.data.remote.registerWithEmailAccount
import com.example.data.remote.reloadAuthenticatedUser
import com.example.data.remote.resendEmailVerification
import com.example.data.remote.sendPasswordResetLink
import com.example.data.remote.signInWithEmailAccount
import com.example.data.remote.signOutUser
import com.example.ui.components.AuthDivider
import com.example.ui.components.AuthStatusBanner
import com.example.ui.components.GoogleContinueButton
import com.example.ui.components.PasswordStrengthBar
import com.example.ui.components.SgAuthTextField
import com.example.ui.components.TermsAndConditionsDialog
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgBgMain
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgCard
import com.example.ui.theme.SgLiveRed
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue
import com.example.ui.theme.SgSuccessGreen
import com.example.ui.theme.SgTextMain
import com.example.ui.theme.SgTextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class AuthViewMode {
    LOGIN, REGISTER, FORGOT_PASSWORD, VERIFY_EMAIL
}

@Composable
fun AuthScreen(
    strings: AppStrings,
    localPrefs: LocalAppPreferences = LocalAppPreferences(),
    initialMode: AuthViewMode = AuthViewMode.LOGIN,
    pendingVerificationEmail: String = "",
    onSaveRememberMe: (Boolean, String) -> Unit = { _, _ -> },
    onAuthSuccess: () -> Unit,
    onContinueGuest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var googleLoading by remember { mutableStateOf(false) }
    var actionLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var showTermsDialog by remember { mutableStateOf(false) }

    // Login state (password is never persisted)
    var loginEmail by remember { mutableStateOf(if (localPrefs.rememberMe) localPrefs.rememberedEmail else "") }
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(localPrefs.rememberMe) }

    // Registration state
    var regFullName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }
    var regPasswordVisible by remember { mutableStateOf(false) }
    var regConfirmVisible by remember { mutableStateOf(false) }
    var acceptedTerms by remember { mutableStateOf(false) }

    // Forgot password state
    var resetEmail by remember { mutableStateOf("") }

    // Verification state
    var verifyEmailAddress by remember(pendingVerificationEmail) { mutableStateOf(pendingVerificationEmail) }
    var resendCooldown by remember { mutableIntStateOf(0) }
    var showCredentialHelp by remember { mutableStateOf(false) }

    val anyBusy = googleLoading || actionLoading

    LaunchedEffect(localPrefs.rememberMe, localPrefs.rememberedEmail) {
        if (localPrefs.rememberMe && loginEmail.isBlank() && localPrefs.rememberedEmail.isNotBlank()) {
            loginEmail = localPrefs.rememberedEmail
            rememberMe = true
        }
    }

    LaunchedEffect(Unit) {
        if (initialMode == AuthViewMode.LOGIN && Firebase.auth.currentUser == null) {
            androidx.compose.runtime.withFrameNanos { }
            delay(750L)
            attemptAutoSignIn(
                context = context,
                credentialManager = CredentialManager.create(context),
                scope = scope,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {}
            )
        }
    }

    LaunchedEffect(resendCooldown) {
        if (resendCooldown > 0) {
            delay(1000L)
            resendCooldown -= 1
        }
    }

    fun switchMode(target: AuthViewMode) {
        errorMessage = null
        successMessage = null
        showCredentialHelp = false
        mode = target
    }

    BackHandler(enabled = mode == AuthViewMode.REGISTER || mode == AuthViewMode.FORGOT_PASSWORD) {
        switchMode(AuthViewMode.LOGIN)
    }

    if (showTermsDialog) {
        TermsAndConditionsDialog(onDismiss = { showTermsDialog = false })
    }

    fun triggerGoogleSignIn() {
        errorMessage = null
        successMessage = null
        googleLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = CredentialManager.create(context),
            scope = scope,
            onAuthSuccess = {
                googleLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                googleLoading = false
                errorMessage = msg
            },
            onAuthCancelled = {
                googleLoading = false
            }
        )
    }

    fun triggerEmailLogin() {
        focusManager.clearFocus()
        errorMessage = null
        successMessage = null
        showCredentialHelp = false
        val emailTrim = normalizeAuthEmail(loginEmail)
        if (!isValidEmailAddress(emailTrim)) {
            errorMessage = "Please enter a valid email address."
            return
        }
        if (loginPassword.isEmpty()) {
            errorMessage = "Please enter your password."
            return
        }
        actionLoading = true
        scope.launch {
            val res = signInWithEmailAccount(emailTrim, loginPassword)
            actionLoading = false
            val user = res.getOrNull()
            if (user != null) {
                onSaveRememberMe(rememberMe, emailTrim)
                loginPassword = ""
                if (isEmailVerificationRequired(user)) {
                    verifyEmailAddress = user.email ?: emailTrim
                    successMessage = "Please verify your email address to continue to SG Football."
                    mode = AuthViewMode.VERIFY_EMAIL
                } else {
                    onAuthSuccess()
                }
            } else {
                val msg = res.exceptionOrNull()?.message ?: "Sign in failed."
                errorMessage = msg
                showCredentialHelp = msg.contains("Incorrect email or password", ignoreCase = true) ||
                    msg.contains("No account found", ignoreCase = true)
            }
        }
    }

    fun triggerRegister() {
        focusManager.clearFocus()
        errorMessage = null
        successMessage = null
        val nameTrim = regFullName.trim()
        val emailTrim = normalizeAuthEmail(regEmail)
        when {
            nameTrim.length < 2 -> errorMessage = "Please enter your full name."
            !isValidEmailAddress(emailTrim) -> errorMessage = "Please enter a valid email address."
            regPassword.length < 8 -> errorMessage = "Password must be at least 8 characters long."
            regPassword != regConfirmPassword -> errorMessage = "Passwords do not match."
            !acceptedTerms -> errorMessage = "Please accept the Terms and Conditions to continue."
            else -> {
                actionLoading = true
                scope.launch {
                    val res = registerWithEmailAccount(nameTrim, emailTrim, regPassword)
                    actionLoading = false
                    val regResult = res.getOrNull()
                    if (regResult != null) {
                        regPassword = ""
                        regConfirmPassword = ""
                        verifyEmailAddress = regResult.user.email ?: emailTrim
                        if (regResult.verificationSent) {
                            successMessage = "Account created! A verification link has been sent to $verifyEmailAddress. Check your inbox and Spam/Junk folder."
                            resendCooldown = 30
                        } else {
                            errorMessage = "Account created, but the verification link could not be sent: ${regResult.verificationError ?: "Please try again."}. Tap \"Resend Verification Email\" below."
                            resendCooldown = 0
                        }
                        mode = AuthViewMode.VERIFY_EMAIL
                    } else {
                        errorMessage = res.exceptionOrNull()?.message ?: "Registration failed."
                    }
                }
            }
        }
    }

    fun triggerPasswordReset() {
        focusManager.clearFocus()
        errorMessage = null
        successMessage = null
        val emailTrim = normalizeAuthEmail(resetEmail)
        if (!isValidEmailAddress(emailTrim)) {
            errorMessage = "Please enter your registered email address."
            return
        }
        actionLoading = true
        scope.launch {
            val res = sendPasswordResetLink(emailTrim)
            actionLoading = false
            if (res.isSuccess) {
                successMessage = "Password reset link sent to $emailTrim. Check your inbox and spam folder."
            } else {
                errorMessage = res.exceptionOrNull()?.message ?: "Could not send password reset email."
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF07162E), SgBgMain, Color(0xFF05080D))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 840.dp
            val scrollState = rememberScrollState()

            val authCardContent: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SgCard,
                    border = BorderStroke(1.dp, SgBorder),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                ) {
                    AnimatedContent(
                        targetState = mode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "auth_mode_transition"
                    ) { currentMode ->
                        Column(
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (currentMode) {
                                AuthViewMode.LOGIN -> {
                                    Text(
                                        text = "Welcome Back",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = SgTextMain
                                    )
                                    Text(
                                        text = "Sign in to manage tournaments, live scores, and squads.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SgTextSecondary
                                    )

                                    if (errorMessage != null) AuthStatusBanner(errorMessage!!, isError = true)
                                    if (showCredentialHelp) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    resetEmail = normalizeAuthEmail(loginEmail)
                                                    switchMode(AuthViewMode.FORGOT_PASSWORD)
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("auth_help_reset_button")
                                            ) {
                                                Text("Reset Password", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    if (loginEmail.isNotBlank()) regEmail = normalizeAuthEmail(loginEmail)
                                                    switchMode(AuthViewMode.REGISTER)
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("auth_help_register_button")
                                            ) {
                                                Text("Create Account", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                    if (successMessage != null) AuthStatusBanner(successMessage!!, isError = false)

                                    Spacer(Modifier.height(2.dp))
                                    // OPTION 1 – CONTINUE WITH GOOGLE
                                    GoogleContinueButton(
                                        text = "Continue with Google",
                                        isLoading = googleLoading,
                                        enabled = !actionLoading,
                                        onClick = ::triggerGoogleSignIn
                                    )

                                    AuthDivider("OR LOGIN WITH EMAIL", modifier = Modifier.padding(vertical = 4.dp))

                                    // OPTION 2 – LOGIN WITH EMAIL
                                    SgAuthTextField(
                                        value = loginEmail,
                                        onValueChange = { loginEmail = it },
                                        label = "Email address",
                                        placeholder = "you@example.com",
                                        leadingIcon = Icons.Rounded.Email,
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Next,
                                        testTag = "login_email_input"
                                    )
                                    SgAuthTextField(
                                        value = loginPassword,
                                        onValueChange = { loginPassword = it },
                                        label = "Password",
                                        placeholder = "Enter your password",
                                        leadingIcon = Icons.Rounded.Lock,
                                        isPassword = true,
                                        passwordVisible = loginPasswordVisible,
                                        onTogglePasswordVisibility = { loginPasswordVisible = !loginPasswordVisible },
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done,
                                        keyboardActions = KeyboardActions(onDone = { triggerEmailLogin() }),
                                        testTag = "login_password_input"
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { rememberMe = !rememberMe }
                                                .padding(end = 8.dp)
                                        ) {
                                            Checkbox(
                                                checked = rememberMe,
                                                onCheckedChange = { rememberMe = it },
                                                colors = CheckboxDefaults.colors(
                                                    checkedColor = SgPrimaryBlue,
                                                    checkmarkColor = SgBgMain,
                                                    uncheckedColor = SgTextSecondary
                                                ),
                                                modifier = Modifier.testTag("remember_me_checkbox")
                                            )
                                            Text("Remember me", style = MaterialTheme.typography.bodySmall, color = SgTextMain)
                                        }
                                        TextButton(
                                            onClick = {
                                                resetEmail = normalizeAuthEmail(loginEmail)
                                                switchMode(AuthViewMode.FORGOT_PASSWORD)
                                            },
                                            modifier = Modifier.testTag("forgot_password_button")
                                        ) {
                                            Text(
                                                "Forgot password?",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = SgSecondaryBlue
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = ::triggerEmailLogin,
                                        enabled = !anyBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SgPrimaryBlue,
                                            contentColor = Color(0xFF001423)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("login_submit_button")
                                    ) {
                                        if (actionLoading) {
                                            CircularProgressIndicator(Modifier.size(20.dp), color = Color(0xFF001423), strokeWidth = 2.4.dp)
                                        } else {
                                            Text("LOGIN", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp))
                                        }
                                    }

                                    Spacer(Modifier.height(2.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (regEmail.isBlank() && loginEmail.isNotBlank()) {
                                                    regEmail = normalizeAuthEmail(loginEmail)
                                                }
                                                switchMode(AuthViewMode.REGISTER)
                                            }
                                            .padding(vertical = 6.dp)
                                            .testTag("go_to_register_button"),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = buildAnnotatedString {
                                                withStyle(SpanStyle(color = SgTextSecondary)) {
                                                    append("Don't have an account? ")
                                                }
                                                withStyle(SpanStyle(color = SgSecondaryBlue, fontWeight = FontWeight.Bold)) {
                                                    append("Create Account")
                                                }
                                            },
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onContinueGuest,
                                        enabled = !anyBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.35f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SgTextSecondary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("guest_mode_button")
                                    ) {
                                        Text(strings.continueAsGuest, style = MaterialTheme.typography.labelLarge)
                                    }
                                }

                                AuthViewMode.REGISTER -> {
                                    val strength = remember(regPassword) { evaluatePasswordStrength(regPassword) }
                                    val confirmMismatch = regConfirmPassword.isNotEmpty() && regConfirmPassword != regPassword

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { switchMode(AuthViewMode.LOGIN) }) {
                                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to login", tint = SgTextMain)
                                        }
                                        Column {
                                            Text(
                                                "Create Account",
                                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = SgTextMain
                                            )
                                            Text(
                                                "Join SG Football in seconds",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SgTextSecondary
                                            )
                                        }
                                    }

                                    if (errorMessage != null) AuthStatusBanner(errorMessage!!, isError = true)
                                    if (successMessage != null) AuthStatusBanner(successMessage!!, isError = false)

                                    SgAuthTextField(
                                        value = regFullName,
                                        onValueChange = { regFullName = it },
                                        label = "Full name",
                                        placeholder = "e.g. Marcus Silva",
                                        leadingIcon = Icons.Rounded.Person,
                                        imeAction = ImeAction.Next,
                                        testTag = "register_name_input"
                                    )
                                    SgAuthTextField(
                                        value = regEmail,
                                        onValueChange = { regEmail = it },
                                        label = "Email address",
                                        placeholder = "you@example.com",
                                        leadingIcon = Icons.Rounded.Email,
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Next,
                                        testTag = "register_email_input"
                                    )
                                    SgAuthTextField(
                                        value = regPassword,
                                        onValueChange = { regPassword = it },
                                        label = "Password",
                                        placeholder = "At least 8 characters",
                                        leadingIcon = Icons.Rounded.Lock,
                                        isPassword = true,
                                        passwordVisible = regPasswordVisible,
                                        onTogglePasswordVisibility = { regPasswordVisible = !regPasswordVisible },
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Next,
                                        testTag = "register_password_input"
                                    )
                                    PasswordStrengthBar(evaluation = strength)
                                    SgAuthTextField(
                                        value = regConfirmPassword,
                                        onValueChange = { regConfirmPassword = it },
                                        label = "Confirm password",
                                        placeholder = "Re-enter your password",
                                        leadingIcon = Icons.Rounded.Security,
                                        isPassword = true,
                                        passwordVisible = regConfirmVisible,
                                        onTogglePasswordVisibility = { regConfirmVisible = !regConfirmVisible },
                                        errorText = if (confirmMismatch) "Passwords do not match" else null,
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done,
                                        keyboardActions = KeyboardActions(onDone = { triggerRegister() }),
                                        testTag = "register_confirm_password_input"
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = acceptedTerms,
                                            onCheckedChange = { acceptedTerms = it },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = SgPrimaryBlue,
                                                checkmarkColor = SgBgMain,
                                                uncheckedColor = SgTextSecondary
                                            ),
                                            modifier = Modifier.testTag("register_terms_checkbox")
                                        )
                                        Text(
                                            text = buildAnnotatedString {
                                                withStyle(SpanStyle(color = SgTextSecondary)) { append("I accept the ") }
                                                withStyle(
                                                    SpanStyle(
                                                        color = SgSecondaryBlue,
                                                        fontWeight = FontWeight.SemiBold,
                                                        textDecoration = TextDecoration.Underline
                                                    )
                                                ) { append("Terms and Conditions") }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable { showTermsDialog = true }
                                                .padding(vertical = 8.dp)
                                        )
                                    }

                                    Button(
                                        onClick = ::triggerRegister,
                                        enabled = !anyBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SgPrimaryBlue,
                                            contentColor = Color(0xFF001423)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("register_submit_button")
                                    ) {
                                        if (actionLoading) {
                                            CircularProgressIndicator(Modifier.size(20.dp), color = Color(0xFF001423), strokeWidth = 2.4.dp)
                                        } else {
                                            Text("CREATE ACCOUNT", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp))
                                        }
                                    }

                                    AuthDivider("OR SIGN UP WITH", modifier = Modifier.padding(vertical = 2.dp))
                                    GoogleContinueButton(
                                        text = "Continue with Google",
                                        isLoading = googleLoading,
                                        enabled = !actionLoading,
                                        onClick = ::triggerGoogleSignIn
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clickable { switchMode(AuthViewMode.LOGIN) }
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = buildAnnotatedString {
                                                withStyle(SpanStyle(color = SgTextSecondary)) { append("Already have an account? ") }
                                                withStyle(SpanStyle(color = SgSecondaryBlue, fontWeight = FontWeight.Bold)) { append("Login") }
                                            },
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }

                                AuthViewMode.FORGOT_PASSWORD -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { switchMode(AuthViewMode.LOGIN) }) {
                                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to login", tint = SgTextMain)
                                        }
                                        Column {
                                            Text(
                                                "Reset Password",
                                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = SgTextMain
                                            )
                                            Text(
                                                "We'll send a secure reset link to your email",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SgTextSecondary
                                            )
                                        }
                                    }

                                    if (errorMessage != null) AuthStatusBanner(errorMessage!!, isError = true)
                                    if (successMessage != null) AuthStatusBanner(successMessage!!, isError = false)

                                    SgAuthTextField(
                                        value = resetEmail,
                                        onValueChange = { resetEmail = it },
                                        label = "Registered email",
                                        placeholder = "you@example.com",
                                        leadingIcon = Icons.Rounded.Email,
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Done,
                                        keyboardActions = KeyboardActions(onDone = { triggerPasswordReset() }),
                                        testTag = "reset_email_input"
                                    )

                                    Button(
                                        onClick = ::triggerPasswordReset,
                                        enabled = !anyBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SgPrimaryBlue,
                                            contentColor = Color(0xFF001423)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("send_reset_link_button")
                                    ) {
                                        if (actionLoading) {
                                            CircularProgressIndicator(Modifier.size(20.dp), color = Color(0xFF001423), strokeWidth = 2.4.dp)
                                        } else {
                                            Text("SEND RESET LINK", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                                        }
                                    }

                                    TextButton(
                                        onClick = { switchMode(AuthViewMode.LOGIN) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Back to Login", color = SgSecondaryBlue)
                                    }
                                }

                                AuthViewMode.VERIFY_EMAIL -> {
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(CircleShape)
                                            .background(SgPrimaryBlue.copy(alpha = 0.16f))
                                            .align(Alignment.CenterHorizontally),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.MarkEmailRead,
                                            contentDescription = null,
                                            tint = SgPrimaryBlue,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                    Text(
                                        text = "Verify Your Email",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = SgTextMain,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = "We sent a verification link to ${verifyEmailAddress.ifBlank { Firebase.auth.currentUser?.email.orEmpty() }}. Open the link in your inbox (or Spam/Junk folder), then tap below to enter SG Football.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SgTextSecondary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    if (errorMessage != null) AuthStatusBanner(errorMessage!!, isError = true)
                                    if (successMessage != null) AuthStatusBanner(successMessage!!, isError = false)

                                    Button(
                                        onClick = {
                                            errorMessage = null
                                            actionLoading = true
                                            scope.launch {
                                                val res = reloadAuthenticatedUser()
                                                actionLoading = false
                                                val user = res.getOrNull()
                                                if (user != null && user.isEmailVerified) {
                                                    onAuthSuccess()
                                                } else if (res.isFailure) {
                                                    errorMessage = res.exceptionOrNull()?.message ?: "Could not check verification status."
                                                } else {
                                                    errorMessage = "Your email is not verified yet. Please click the link we sent to your inbox first."
                                                }
                                            }
                                        },
                                        enabled = !anyBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SgSuccessGreen,
                                            contentColor = Color(0xFF001A0C)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("verify_continue_button")
                                    ) {
                                        if (actionLoading) {
                                            CircularProgressIndicator(Modifier.size(20.dp), color = Color(0xFF001A0C), strokeWidth = 2.4.dp)
                                        } else {
                                            Text("I'VE VERIFIED — CONTINUE", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black))
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            errorMessage = null
                                            actionLoading = true
                                            scope.launch {
                                                val res = resendEmailVerification()
                                                actionLoading = false
                                                if (res.isSuccess) {
                                                    successMessage = "Verification link sent again! Check your inbox and Spam/Junk folder."
                                                    resendCooldown = 30
                                                } else {
                                                    errorMessage = res.exceptionOrNull()?.message ?: "Failed to resend link."
                                                }
                                            }
                                        },
                                        enabled = !anyBusy && resendCooldown == 0,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, SgPrimaryBlue.copy(alpha = 0.45f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SgSecondaryBlue),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text(
                                            if (resendCooldown > 0) "Resend available in ${resendCooldown}s"
                                            else "Resend Verification Email"
                                        )
                                    }

                                    TextButton(
                                        onClick = {
                                            signOutUser(CredentialManager.create(context), scope) {
                                                switchMode(AuthViewMode.LOGIN)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Use a different account", color = SgTextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 40.dp, vertical = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(48.dp, Alignment.CenterHorizontally)
                ) {
                    Column(
                        modifier = Modifier.weight(1f).widthIn(max = 460.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        BrandHeroHeader(strings = strings, compact = false)
                        Spacer(Modifier.height(24.dp))
                        FeatureHighlightCard(Icons.Rounded.Scoreboard, "Live Match Center", "Synced match clocks, pitch lineups & stats", SgPrimaryBlue)
                        Spacer(Modifier.height(10.dp))
                        FeatureHighlightCard(Icons.Rounded.EmojiEvents, "Tournament Engine", "Create leagues, cups, organizations & fixtures", SgSuccessGreen)
                        Spacer(Modifier.height(10.dp))
                        FeatureHighlightCard(Icons.Rounded.LiveTv, "Creator & Admin Suite", "Upgrade to Creator anytime with one account", SgLiveRed)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(scrollState),
                        contentAlignment = Alignment.Center
                    ) {
                        authCardContent()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    BrandHeroHeader(strings = strings, compact = true)
                    Spacer(Modifier.height(18.dp))
                    authCardContent()
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Protected by Firebase Authentication · Passwords are never stored in Firestore.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SgTextSecondary.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandHeroHeader(strings: AppStrings, compact: Boolean) {
    Column(
        horizontalAlignment = if (compact) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Image(
            painter = painterResource(id = R.drawable.sg_football_logo),
            contentDescription = "SG Football logo",
            modifier = Modifier.size(if (compact) 86.dp else 120.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "SG FOOTBALL",
            style = MaterialTheme.typography.displayMedium.copy(
                fontSize = if (compact) 30.sp else 40.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.6.sp
            ),
            color = Color.White
        )
        Text(
            text = strings.tagline,
            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
            color = SgSecondaryBlue,
            textAlign = if (compact) TextAlign.Center else TextAlign.Start
        )
    }
}

@Composable
private fun FeatureHighlightCard(icon: ImageVector, title: String, subtitle: String, tint: Color) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SgCard.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, SgBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        Brush.linearGradient(listOf(tint.copy(alpha = 0.25f), SgAccentBlue.copy(alpha = 0.15f))),
                        RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SgTextSecondary)
            }
        }
    }
}
