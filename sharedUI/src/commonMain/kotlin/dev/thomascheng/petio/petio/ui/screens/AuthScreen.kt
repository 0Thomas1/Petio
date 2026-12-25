package dev.thomascheng.petio.petio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.data.auth.AuthState
import dev.thomascheng.petio.petio.ui.theme.PetioTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    authState: AuthState,
    onSignIn: (email: String, pass: String) -> Unit,
    onSignUp: (email: String, pass: String) -> Unit,
    onResetPassword: (email: String) -> Unit,
    onReactivateAccount: () -> Unit,
    onContinueAsGuest: () -> Unit,
    onResendConfirmationEmail: (email: String, pass: String) -> Unit = { _, _ -> },
    onCancelConfirmation: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = PetioTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissKeyboard = {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    var isSignUpMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var showForgotPasswordSheet by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var resetSuccessMessage by remember { mutableStateOf<String?>(null) }

    // Dedicated "Waiting for Verification" Screen (Auto-detects cross-device confirmation!)
    if (authState is AuthState.NeedsEmailConfirmation) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.careBlue.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "✉️", fontSize = 42.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Check Your Email",
                style = PetioTheme.typography.largeTitle,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "We sent a confirmation link to:\n${authState.email}",
                style = PetioTheme.typography.body.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Click the link in your email on this phone or any computer. This screen will automatically detect verification and unlock your app.",
                style = PetioTheme.typography.caption.copy(fontSize = 13.sp),
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = colors.careBlue,
                    strokeWidth = 2.dp
                )
                Text(
                    text = "Listening for verification...",
                    style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
                    color = colors.careBlue,
                    modifier = Modifier.padding(start = 10.dp)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { onResendConfirmationEmail(authState.email, authState.pass) },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Resend Confirmation Email", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            TextButton(onClick = onCancelConfirmation) {
                Text("Cancel / Use another email", color = colors.textSecondary)
            }
        }
        return
    }

    // 30-Day Soft Deactivation Recovery Dialog (Apple 5.1.1v)
    if (authState is AuthState.Deactivated) {
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    text = "Reactivate Account?",
                    style = PetioTheme.typography.title,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Welcome back, ${authState.email}! Your account was previously deactivated. Would you like to reactivate and restore your pet health records?",
                    style = PetioTheme.typography.body,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = onReactivateAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.activityGreen)
                ) {
                    Text("Reactivate Account", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onContinueAsGuest) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
            containerColor = colors.surface
        )
    }

    // Forgot Password Bottom Sheet
    if (showForgotPasswordSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showForgotPasswordSheet = false
                resetSuccessMessage = null
            },
            containerColor = colors.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Text(
                    text = "Reset Password",
                    style = PetioTheme.typography.title,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Enter your email to receive a password reset link.",
                    style = PetioTheme.typography.caption,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )

                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text("Email Address") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        focusedBorderColor = colors.careBlue,
                        unfocusedBorderColor = colors.cardBorder
                    )
                )

                if (resetSuccessMessage != null) {
                    Text(
                        text = resetSuccessMessage ?: "",
                        color = colors.activityGreen,
                        style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        if (resetEmail.contains("@")) {
                            onResetPassword(resetEmail.trim())
                            resetSuccessMessage = "Reset instructions sent to $resetEmail"
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.careBlue)
                ) {
                    Text("Send Reset Link", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { dismissKeyboard() })
            }
            .imePadding()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        // Emblem
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(colors.surface)
                .border(1.dp, colors.cardBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "🐾", fontSize = 40.sp)
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Welcome to Petio",
            style = PetioTheme.typography.largeTitle,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Sync your pet health records, vet visits, and daily wellness to the cloud.",
            style = PetioTheme.typography.body.copy(fontSize = 14.sp),
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp, bottom = 24.dp)
        )

        // Segmented Control: [ Sign In ] | [ Create Account ]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (!isSignUpMode) colors.textPrimary else Color.Transparent)
                    .clickable {
                        isSignUpMode = false
                        validationError = null
                    }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Sign In",
                    style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = if (!isSignUpMode) colors.surface else colors.textSecondary
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSignUpMode) colors.textPrimary else Color.Transparent)
                    .clickable {
                        isSignUpMode = true
                        validationError = null
                    }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Create Account",
                    style = PetioTheme.typography.headline.copy(fontSize = 14.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSignUpMode) colors.surface else colors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Email Field
        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                validationError = null
            },
            label = { Text("Email Address") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                focusedBorderColor = colors.activityGreen,
                unfocusedBorderColor = colors.cardBorder
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Password Field
        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                validationError = null
            },
            label = { Text("Password (min 6 characters)") },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { dismissKeyboard() }
            ),
            trailingIcon = {
                Text(
                    text = if (passwordVisible) "Hide" else "Show",
                    style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                    color = colors.careBlue,
                    modifier = Modifier
                        .clickable { passwordVisible = !passwordVisible }
                        .padding(end = 12.dp)
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                focusedBorderColor = colors.activityGreen,
                unfocusedBorderColor = colors.cardBorder
            )
        )

        // Validation Error / API Error
        val errorMessage = validationError ?: (authState as? AuthState.Error)?.message
        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.alertRed.copy(alpha = 0.1f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "⚠️", fontSize = 14.sp)
                SelectionContainer {
                    Text(
                        text = errorMessage,
                        style = PetioTheme.typography.caption,
                        color = colors.alertRed,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        // Forgot password button (Sign In mode only)
        if (!isSignUpMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "Forgot Password?",
                    style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
                    color = colors.careBlue,
                    modifier = Modifier.clickable {
                        resetEmail = email
                        showForgotPasswordSheet = true
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Main Submit Button
        Button(
            onClick = {
                dismissKeyboard()
                if (!email.contains("@") || !email.contains(".")) {
                    validationError = "Please enter a valid email address."
                    return@Button
                }
                if (password.length < 6) {
                    validationError = "Password must be at least 6 characters."
                    return@Button
                }

                if (isSignUpMode) {
                    onSignUp(email.trim(), password)
                } else {
                    onSignIn(email.trim(), password)
                }
            },
            enabled = authState !is AuthState.Loading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.activityGreen,
                contentColor = Color.White
            )
        ) {
            if (authState is AuthState.Loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = if (isSignUpMode) "Create Account" else "Sign In",
                    style = PetioTheme.typography.headline,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Continue as Guest Bypass
        TextButton(
            onClick = onContinueAsGuest,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Continue as Guest (Offline Mode)",
                style = PetioTheme.typography.body.copy(fontSize = 14.sp),
                color = colors.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}
