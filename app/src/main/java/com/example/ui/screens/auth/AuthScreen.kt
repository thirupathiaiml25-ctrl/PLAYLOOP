package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CampusBackground
import com.example.ui.theme.CampusBorder
import com.example.ui.theme.CampusInk
import com.example.ui.theme.CampusPrimary
import com.example.ui.theme.CampusPrimaryDark
import com.example.ui.theme.CampusPrimaryLight
import com.example.ui.theme.CampusPrimaryTint
import com.example.ui.theme.CampusSurfaceLavender
import com.example.ui.theme.CampusTextMuted
import com.example.ui.theme.PlayGreen
import com.example.ui.theme.PlayNavy
import com.example.ui.theme.PlayNavyDark
import com.example.ui.viewmodel.AuthTab
import com.example.ui.viewmodel.PlayLoopViewModel

/**
 * CampusX-resembled Auth & Login Screen for PlayLoop.
 * Features:
 * - Fluid decorative wave background (CampusX signature)
 * - "Welcome Back!" & "Play. Match. Grow Together." branding
 * - Dual-input credentials (Username/Email & Password)
 * - Brevo Email OTP fast-login toggle
 * - Fast login options (Google Sign-In and Brevo Email OTP)
 * - Seamless Player vs Facility Owner role selection for Sign Up
 */
@Composable
fun AuthScreen(
    viewModel: PlayLoopViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val authTab by viewModel.authTab.collectAsState()
    val email by viewModel.authEmail.collectAsState()
    val username by viewModel.authUsername.collectAsState()
    val suggestedUsernames by viewModel.suggestedUsernames.collectAsState()
    val password by viewModel.authPassword.collectAsState()
    val confirmPassword by viewModel.authConfirmPassword.collectAsState()
    val displayName by viewModel.authDisplayName.collectAsState()
    val role by viewModel.authRole.collectAsState()
    val isPasswordVisible by viewModel.isPasswordVisible.collectAsState()
    val authError by viewModel.authError.collectAsState()
    val isLoading by viewModel.isAuthLoading.collectAsState()
    val showResetDialog by viewModel.showResetPasswordDialog.collectAsState()

    // Brevo OTP States
    val isOtpMode by viewModel.isOtpLoginMode.collectAsState()
    val enteredOtp by viewModel.enteredOtp.collectAsState()
    val isOtpSent by viewModel.isOtpSent.collectAsState()
    val otpSuccessMessage by viewModel.otpSuccessMessage.collectAsState()
    val otpCountdown by viewModel.otpCountdown.collectAsState()
    val isUsernameAvailable by viewModel.isUsernameAvailable.collectAsState()

    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CampusBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        // CampusX Signature Decorative Wave Background
        CampusXWaveBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .testTag("auth_screen"),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(28.dp))

            // 1. CampusX Header Copy
            Text(
                text = if (authTab == AuthTab.SIGN_IN) "Welcome Back!" else "Get Started!",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = CampusPrimary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = if (authTab == AuthTab.SIGN_IN) "Play. Match. " else "Create Account. ",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = CampusInk,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Together.",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = CampusPrimary,
                    letterSpacing = (-0.5).sp
                )
            }

            Text(
                text = if (authTab == AuthTab.SIGN_IN)
                    "Login to continue your PlayLoop sports journey"
                else
                    "Join the grassroots community & book grounds instantly",
                fontSize = 13.sp,
                color = CampusTextMuted,
                modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
            )

            // 2. Centered Logo Badge & Tagline (CampusX style)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        modifier = Modifier.size(62.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = CampusPrimaryTint,
                        shadowElevation = 2.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.SportsScore,
                                contentDescription = "PlayLoop Logo",
                                tint = CampusPrimary,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Connect • Match • Play",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CampusPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Tab Switcher (Login vs Sign Up)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CampusSurfaceLavender)
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (authTab == AuthTab.SIGN_IN) Color.White else Color.Transparent)
                        .clickable { viewModel.setAuthTab(AuthTab.SIGN_IN) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Login",
                        fontWeight = if (authTab == AuthTab.SIGN_IN) FontWeight.Bold else FontWeight.Medium,
                        color = if (authTab == AuthTab.SIGN_IN) CampusPrimary else CampusTextMuted,
                        fontSize = 14.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (authTab == AuthTab.SIGN_UP) Color.White else Color.Transparent)
                        .clickable { viewModel.setAuthTab(AuthTab.SIGN_UP) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sign Up",
                        fontWeight = if (authTab == AuthTab.SIGN_UP) FontWeight.Bold else FontWeight.Medium,
                        color = if (authTab == AuthTab.SIGN_UP) CampusPrimary else CampusTextMuted,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Form Container
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, CampusBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    AnimatedContent(
                        targetState = authTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "AuthTabTransition"
                    ) { activeTab ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (activeTab == AuthTab.SIGN_UP) {
                                // Role Selection: Player vs Facility Owner
                                Text(
                                    text = "CHOOSE ACCOUNT TYPE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CampusTextMuted,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val isPlayer = role == "PLAYER"
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { viewModel.updateAuthRole("PLAYER") }
                                            .testTag("role_player_card"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isPlayer) CampusPrimaryTint else CampusBackground,
                                        border = BorderStroke(1.5.dp, if (isPlayer) CampusPrimary else CampusBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Filled.Person,
                                                contentDescription = null,
                                                tint = if (isPlayer) CampusPrimary else CampusTextMuted,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column {
                                                Text(
                                                    text = "Player",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = if (isPlayer) CampusPrimary else CampusInk
                                                )
                                                Text(
                                                    text = "Book & play",
                                                    fontSize = 10.sp,
                                                    color = CampusTextMuted
                                                )
                                            }
                                        }
                                    }

                                    val isOwner = role == "OWNER"
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { viewModel.updateAuthRole("OWNER") }
                                            .testTag("role_owner_card"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isOwner) CampusPrimaryTint else CampusBackground,
                                        border = BorderStroke(1.5.dp, if (isOwner) CampusPrimary else CampusBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Filled.Storefront,
                                                contentDescription = null,
                                                tint = if (isOwner) CampusPrimary else CampusTextMuted,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column {
                                                Text(
                                                    text = "Turf Owner",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = if (isOwner) CampusPrimary else CampusInk
                                                )
                                                Text(
                                                    text = "Manage arena",
                                                    fontSize = 10.sp,
                                                    color = CampusTextMuted
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Full Name
                                CampusInputField(
                                    value = displayName,
                                    onValueChange = { viewModel.updateAuthDisplayName(it) },
                                    label = "Full Name",
                                    placeholder = "Alex Chen",
                                    leadingIcon = Icons.Filled.Person,
                                    testTag = "input_display_name"
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Unique Username
                                CampusInputField(
                                    value = username,
                                    onValueChange = { viewModel.updateAuthUsername(it) },
                                    label = "Username",
                                    placeholder = "alex_striker",
                                    leadingIcon = Icons.Filled.AlternateEmail,
                                    testTag = "input_username"
                                )

                                if (username.length >= 3 && isUsernameAvailable != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isUsernameAvailable == true) "✓ @$username is available" else "✕ @$username is already taken",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isUsernameAvailable == true) Color(0xFF047857) else Color(0xFFEF4444)
                                    )
                                }

                                // Suggested Usernames
                                if (suggestedUsernames.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        suggestedUsernames.take(3).forEach { suggestion ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = CampusPrimaryTint,
                                                modifier = Modifier.clickable { viewModel.selectSuggestedUsername(suggestion) }
                                            ) {
                                                Text(
                                                    text = "@$suggestion",
                                                    color = CampusPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            // Email / Identity Field
                            CampusInputField(
                                value = email,
                                onValueChange = { viewModel.updateAuthEmail(it) },
                                label = if (activeTab == AuthTab.SIGN_IN) "Username or Email" else "Email Address",
                                placeholder = if (activeTab == AuthTab.SIGN_IN) "username or you@example.com" else "you@example.com",
                                leadingIcon = Icons.Filled.Email,
                                keyboardType = KeyboardType.Email,
                                testTag = "input_email"
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            if (activeTab == AuthTab.SIGN_UP || !isOtpMode) {
                                // Password Field
                                CampusInputField(
                                    value = password,
                                    onValueChange = { viewModel.updateAuthPassword(it) },
                                    label = "Password",
                                    placeholder = "Minimum 6 characters",
                                    leadingIcon = Icons.Filled.Lock,
                                    isPassword = true,
                                    isPasswordVisible = isPasswordVisible,
                                    onTogglePasswordVisibility = { viewModel.togglePasswordVisibility() },
                                    keyboardType = KeyboardType.Password,
                                    testTag = "input_password"
                                )

                                if (activeTab == AuthTab.SIGN_IN) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Forgot password?",
                                        color = CampusPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .align(Alignment.End)
                                            .clickable { viewModel.setShowResetPasswordDialog(true) }
                                            .padding(vertical = 2.dp)
                                            .testTag("btn_forgot_password")
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    // Confirm Password
                                    CampusInputField(
                                        value = confirmPassword,
                                        onValueChange = { viewModel.updateAuthConfirmPassword(it) },
                                        label = "Confirm Password",
                                        placeholder = "Re-enter password",
                                        leadingIcon = Icons.Filled.Lock,
                                        isPassword = true,
                                        isPasswordVisible = isPasswordVisible,
                                        onTogglePasswordVisibility = { viewModel.togglePasswordVisibility() },
                                        keyboardType = KeyboardType.Password,
                                        testTag = "input_confirm_password"
                                    )
                                    if (confirmPassword.isNotEmpty() && password != confirmPassword) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Passwords do not match yet",
                                            color = Color(0xFFEF4444),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = (authTab == AuthTab.SIGN_UP && isOtpSent) || (authTab == AuthTab.SIGN_IN && isOtpMode && isOtpSent)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                color = CampusSurfaceLavender,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CampusBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.MarkEmailRead, contentDescription = null, tint = CampusPrimary, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Enter 6-Digit Email Code",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = CampusInk
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                if (authTab == AuthTab.SIGN_UP) viewModel.sendSignupVerificationOtp()
                                                else viewModel.sendBrevoLoginOtp()
                                            },
                                            enabled = otpCountdown <= 0 && !isLoading
                                        ) {
                                            Text(
                                                text = if (otpCountdown > 0) "Resend (${otpCountdown}s)" else "Resend Code",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (otpCountdown > 0) CampusTextMuted else CampusPrimary
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = enteredOtp,
                                        onValueChange = { if (it.length <= 6) viewModel.updateEnteredOtp(it) },
                                        placeholder = { Text("123456", color = CampusTextMuted) },
                                        modifier = Modifier.fillMaxWidth().testTag("input_otp"),
                                        shape = RoundedCornerShape(12.dp),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CampusPrimary,
                                            unfocusedBorderColor = CampusBorder,
                                            focusedTextColor = CampusInk,
                                            unfocusedTextColor = CampusInk,
                                            focusedContainerColor = Color.White,
                                            unfocusedContainerColor = Color.White
                                        )
                                    )
                                    if (otpSuccessMessage != null) {
                                        Text(
                                            text = otpSuccessMessage ?: "",
                                            color = Color(0xFF047857),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Error Banner
                    AnimatedVisibility(visible = authError != null) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                color = Color(0xFFFEE2E2),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = authError ?: "",
                                    color = Color(0xFF991B1B),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Primary Action Button
                    Button(
                        onClick = {
                            if (authTab == AuthTab.SIGN_UP) {
                                if (!isOtpSent) viewModel.sendSignupVerificationOtp()
                                else viewModel.signUp()
                            } else if (isOtpMode) {
                                if (!isOtpSent) viewModel.sendBrevoLoginOtp()
                                else viewModel.verifyBrevoOtpAndLogin()
                            } else {
                                viewModel.signIn()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_auth_submit"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CampusPrimary,
                            contentColor = Color.White
                        ),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Please wait...", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        } else {
                            val btnText = when {
                                authTab == AuthTab.SIGN_UP && !isOtpSent -> "Send Verification Code"
                                authTab == AuthTab.SIGN_UP && isOtpSent -> "Verify Email & Create Account"
                                isOtpMode && !isOtpSent -> "Send Login Code"
                                isOtpMode && isOtpSent -> "Verify & Login"
                                else -> "Log In"
                            }
                            Text(
                                text = btnText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (authTab == AuthTab.SIGN_IN) {
                Spacer(modifier = Modifier.height(18.dp))

                // Divider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = CampusBorder)
                    Text(
                        text = "OR",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CampusTextMuted
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = CampusBorder)
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Fast Email OTP / Password Switch Button
                CampusSocialButton(
                    label = if (isOtpMode) "Log in with Username & Password" else "Log in with Fast Email OTP",
                    letter = if (isOtpMode) "🔑" else "✉",
                    accentColor = CampusPrimary,
                    onClick = { viewModel.toggleOtpLoginMode(!isOtpMode) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 7. Footer: Sign Up / Login Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (authTab == AuthTab.SIGN_IN) "Don't have an account? " else "Already have an account? ",
                    fontSize = 13.sp,
                    color = CampusTextMuted
                )
                Text(
                    text = if (authTab == AuthTab.SIGN_IN) "Sign Up" else "Log In",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = CampusPrimary,
                    modifier = Modifier
                        .clickable {
                            viewModel.setAuthTab(
                                if (authTab == AuthTab.SIGN_IN) AuthTab.SIGN_UP else AuthTab.SIGN_IN
                            )
                        }
                        .padding(4.dp)
                )
            }
        }
    }

    // Reset Password Dialog
    if (showResetDialog) {
        var resetEmail by remember { mutableStateOf(email) }
        var resetNewPassword by remember { mutableStateOf("") }
        var resetShowPass by remember { mutableStateOf(false) }
        var resetLocalError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { viewModel.setShowResetPasswordDialog(false) },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            !resetEmail.trim().contains("@") -> resetLocalError = "Enter your registered email address."
                            resetNewPassword.length < 6 -> resetLocalError = "Password must be at least 6 characters."
                            else -> viewModel.resetPassword(resetEmail, resetNewPassword)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CampusPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Update Password", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setShowResetPasswordDialog(false) }) {
                    Text("Cancel", color = CampusTextMuted)
                }
            },
            title = { Text("Reset Password", fontWeight = FontWeight.Bold, color = CampusInk) },
            text = {
                Column {
                    Text(
                        "Enter your registered account email and choose a new password.",
                        fontSize = 13.sp,
                        color = CampusTextMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it; resetLocalError = null },
                        label = { Text("Email Address") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = resetNewPassword,
                        onValueChange = { resetNewPassword = it; resetLocalError = null },
                        label = { Text("New Password (min 6 chars)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = if (resetShowPass) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { resetShowPass = !resetShowPass }) {
                                Icon(
                                    imageVector = if (resetShowPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle password"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (resetLocalError != null || authError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = resetLocalError ?: authError ?: "",
                            color = Color(0xFFEF4444),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(18.dp)
        )
    }
}

/**
 * Reusable CampusX Input Field
 */
@Composable
fun CampusInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    isPasswordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    testTag: String = ""
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = CampusInk
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = CampusTextMuted, fontSize = 13.sp) },
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = CampusPrimary,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = if (isPassword && onTogglePasswordVisibility != null) {
                {
                    IconButton(onClick = onTogglePasswordVisibility) {
                        Icon(
                            imageVector = if (isPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (isPasswordVisible) "Hide password" else "Show password",
                            tint = CampusTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else null,
            visualTransformation = if (isPassword && !isPasswordVisible) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CampusPrimary,
                unfocusedBorderColor = CampusBorder,
                focusedTextColor = CampusInk,
                unfocusedTextColor = CampusInk,
                focusedContainerColor = CampusBackground,
                unfocusedContainerColor = CampusBackground
            )
        )
    }
}

/**
 * CampusX Social Button Component
 */
@Composable
fun CampusSocialButton(
    label: String,
    letter: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(46.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CampusBorder),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = letter,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                modifier = Modifier.padding(end = 6.dp)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = CampusInk
            )
        }
    }
}

/**
 * CampusX Decorative Top-Right Wave Background
 */
@Composable
fun CampusXWaveBackground() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Outer soft lavender wave
        val wavePath1 = Path().apply {
            moveTo(width * 0.35f, 0f)
            quadraticTo(
                width * 0.65f, height * 0.18f,
                width, height * 0.18f
            )
            lineTo(width, 0f)
            close()
        }
        drawPath(wavePath1, color = Color(0xFFF5F3FF), alpha = 0.9f)

        // Inner slightly deeper lavender wave
        val wavePath2 = Path().apply {
            moveTo(width * 0.55f, 0f)
            quadraticTo(
                width * 0.82f, height * 0.11f,
                width, height * 0.11f
            )
            lineTo(width, 0f)
            close()
        }
        drawPath(wavePath2, color = Color(0xFFEDE9FE), alpha = 0.75f)
    }
}
