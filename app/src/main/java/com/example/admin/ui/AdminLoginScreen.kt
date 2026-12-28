package com.example.admin.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.admin.model.AdminAuthSession

@Composable
fun AdminLoginScreen(
    authSession: AdminAuthSession,
    isLoading: Boolean,
    isOwnerConfigured: Boolean = true,
    onBack: () -> Unit,
    onLoginWithEmailPassword: (String, String) -> Unit,
    onSendPasswordReset: (String) -> Unit,
    onSetupOwnerAccount: (String, String, String) -> Unit = { _, _, _ -> }
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var showOwnerSetupDialog by remember { mutableStateOf(false) }
    var setupOwnerName by remember { mutableStateOf("") }
    var setupOwnerEmail by remember { mutableStateOf("") }
    var setupOwnerPassword by remember { mutableStateOf("") }

    AdminPanelTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AdminColors.Background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("admin_login_screen")
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .testTag("admin_login_back_btn")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = AdminColors.TextPrimary
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = AdminColors.GoldBright.copy(alpha = 0.14f),
                    border = BorderStroke(1.5.dp, AdminColors.Gold),
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.AdminPanelSettings,
                            contentDescription = "Panel Login",
                            tint = AdminColors.Gold,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Text(
                    text = "PRIYA LIVE PANEL",
                    color = AdminColors.Gold,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = "Sign in with your Panel Email & Password",
                    color = AdminColors.TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                if (!authSession.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AdminColors.CoralRed.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, AdminColors.CoralRed),
                        modifier = Modifier.fillMaxWidth().testTag("admin_login_error_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.GppBad, contentDescription = null, tint = AdminColors.CoralRed)
                            Text(authSession.errorMessage, color = AdminColors.CoralRed, fontSize = 12.sp)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = AdminColors.SurfaceCard,
                    border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email") },
                            placeholder = { Text("Enter panel email") },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = AdminColors.Cyan) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = adminOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("panel_email_input")
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            placeholder = { Text("Enter password") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = AdminColors.Cyan) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPassword = !showPassword },
                                    modifier = Modifier.testTag("panel_password_visibility_btn")
                                ) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showPassword) "Hide Password" else "Show Password",
                                        tint = AdminColors.TextSecondary
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            colors = adminOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("panel_password_input")
                        )

                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            TextButton(
                                onClick = {
                                    resetEmail = email
                                    showForgotDialog = true
                                },
                                modifier = Modifier.testTag("panel_forgot_password_btn")
                            ) {
                                Text("Forgot Password?", color = AdminColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Button(
                            onClick = { onLoginWithEmailPassword(email, password) },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("panel_login_btn")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.Black, strokeWidth = 2.dp)
                            } else {
                                Text("LOGIN", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 15.sp, letterSpacing = 1.sp)
                            }
                        }

                        if (!isOwnerConfigured) {
                            OutlinedButton(
                                onClick = { showOwnerSetupDialog = true },
                                enabled = !isLoading,
                                border = BorderStroke(1.dp, AdminColors.Cyan),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("panel_setup_owner_btn")
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = AdminColors.Cyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "First-Time Setup: Register New Owner",
                                    color = AdminColors.Cyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showForgotDialog) {
            AlertDialog(
                onDismissRequest = { showForgotDialog = false },
                containerColor = Color.White,
                title = { Text("Reset Password", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Enter your registered email to receive a password reset link.",
                            color = AdminColors.TextSecondary,
                            fontSize = 12.sp
                        )
                        OutlinedTextField(
                            value = resetEmail,
                            onValueChange = { resetEmail = it },
                            label = { Text("Email") },
                            singleLine = true,
                            colors = adminOutlinedTextFieldColors()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onSendPasswordReset(resetEmail)
                            showForgotDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black)
                    ) { Text("Send Reset Link", color = Color.Black, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showForgotDialog = false }) { Text("Cancel", color = AdminColors.TextSecondary) }
                }
            )
        }

        if (showOwnerSetupDialog) {
            AlertDialog(
                onDismissRequest = { showOwnerSetupDialog = false },
                containerColor = Color.White,
                title = { Text("Register New Owner", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Set up the new Owner account for this Panel. When Firebase is connected, this also syncs your Owner profile.",
                            color = AdminColors.TextSecondary,
                            fontSize = 12.sp
                        )
                        OutlinedTextField(
                            value = setupOwnerName,
                            onValueChange = { setupOwnerName = it },
                            label = { Text("Owner Name") },
                            singleLine = true,
                            colors = adminOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("owner_setup_name_input")
                        )
                        OutlinedTextField(
                            value = setupOwnerEmail,
                            onValueChange = { setupOwnerEmail = it },
                            label = { Text("Owner Email") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = adminOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("owner_setup_email_input")
                        )
                        OutlinedTextField(
                            value = setupOwnerPassword,
                            onValueChange = { setupOwnerPassword = it },
                            label = { Text("Password (min 6 chars)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            colors = adminOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("owner_setup_password_input")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onSetupOwnerAccount(setupOwnerEmail, setupOwnerPassword, setupOwnerName)
                            showOwnerSetupDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black),
                        modifier = Modifier.testTag("owner_setup_confirm_btn")
                    ) { Text("Create Owner", color = Color.Black, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showOwnerSetupDialog = false }) { Text("Cancel", color = AdminColors.TextSecondary) }
                }
            )
        }
    }
}
