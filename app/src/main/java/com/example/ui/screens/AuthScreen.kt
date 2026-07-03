package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ImoViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AuthScreen(
    viewModel: ImoViewModel,
    onAuthSuccess: () -> Unit
) {
    var isEmailMode by remember { mutableStateOf(false) }
    
    // Mobile Auth State
    var phoneNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var isOtpSent by remember { mutableStateOf(false) }
    
    // Email Auth State
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isResettingPassword by remember { mutableStateOf(false) }
    
    // Loading & Error States
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    val primaryBlue = Color(0xFF1E88E5)
    val darkBg = Color(0xFF0F172A)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(darkBg, Color(0xFF020617))))
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 450.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero Illustration
            Image(
                painter = painterResource(id = R.drawable.img_onboarding_hero),
                contentDescription = "Onboarding illustration",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.height(24.dp))

            // App Brand Name & Slogan
            Text(
                text = "imo2",
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            
            Text(
                text = "Fast. Secure. Edge Calling",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.LightGray.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
            )

            // Form Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Mode Selector Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0F172A))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Button(
                            onClick = { 
                                isEmailMode = false
                                errorMessage = null
                                successMessage = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isEmailMode) Color(0xFF1E293B) else Color.Transparent,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mobile_tab_btn")
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mobile")
                        }

                        Button(
                            onClick = { 
                                isEmailMode = true
                                errorMessage = null
                                successMessage = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isEmailMode) Color(0xFF1E293B) else Color.Transparent,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("email_tab_btn")
                        ) {
                            Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Email")
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Error & Success Message banners
                    if (errorMessage != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {
                            Text(
                                text = errorMessage!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (successMessage != null) {
                        Surface(
                            color = Color(0xFF065F46),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {
                            Text(
                                text = successMessage!!,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Fields animation
                    AnimatedContent(targetState = isEmailMode) { showEmail ->
                        if (showEmail) {
                            // Email login screen
                            Column(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it },
                                    label = { Text("Email Address") },
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = primaryBlue,
                                        unfocusedBorderColor = Color.Gray,
                                        focusedLabelColor = primaryBlue,
                                        unfocusedLabelColor = Color.Gray
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("email_input_field")
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                if (!isResettingPassword) {
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        label = { Text("Password") },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = primaryBlue,
                                            unfocusedBorderColor = Color.Gray,
                                            focusedLabelColor = primaryBlue,
                                            unfocusedLabelColor = Color.Gray
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("password_input_field")
                                    )
                                }

                                Spacer(modifier = Modifier.height(24.dp))

                                if (isLoading) {
                                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                                } else {
                                    Button(
                                        onClick = {
                                            if (isResettingPassword) {
                                                isLoading = true
                                                errorMessage = null
                                                viewModel.viewModelScope.launch {
                                                    delay(1000)
                                                    isLoading = false
                                                    successMessage = "A reset link has been dispatched to $email"
                                                    isResettingPassword = false
                                                }
                                            } else {
                                                isLoading = true
                                                errorMessage = null
                                                viewModel.loginWithEmail(email, password,
                                                    onSuccess = {
                                                        isLoading = false
                                                        onAuthSuccess()
                                                    },
                                                    onError = {
                                                        isLoading = false
                                                        errorMessage = it
                                                    }
                                                )
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = primaryBlue),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("email_submit_btn")
                                    ) {
                                        Text(
                                            text = if (isResettingPassword) "Reset Password" else "Sign In",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    TextButton(
                                        onClick = { 
                                            isResettingPassword = !isResettingPassword
                                            errorMessage = null
                                            successMessage = null
                                        },
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    ) {
                                        Text(
                                            text = if (isResettingPassword) "Back to Sign In" else "Forgot Password?",
                                            color = primaryBlue
                                        )
                                    }
                                }
                            }
                        } else {
                            // Mobile login screen
                            Column(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = phoneNumber,
                                    onValueChange = { phoneNumber = it },
                                    label = { Text("Mobile Number (with country code)") },
                                    placeholder = { Text("+15550199") },
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = primaryBlue,
                                        unfocusedBorderColor = Color.Gray,
                                        focusedLabelColor = primaryBlue,
                                        unfocusedLabelColor = Color.Gray
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mobile_input_field")
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                if (isOtpSent) {
                                    OutlinedTextField(
                                        value = otpCode,
                                        onValueChange = { otpCode = it },
                                        label = { Text("Enter 6-digit OTP") },
                                        placeholder = { Text("123456") },
                                        singleLine = true,
                                        leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = primaryBlue,
                                            unfocusedBorderColor = Color.Gray,
                                            focusedLabelColor = primaryBlue,
                                            unfocusedLabelColor = Color.Gray
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("otp_input_field")
                                    )
                                }

                                Spacer(modifier = Modifier.height(24.dp))

                                if (isLoading) {
                                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                                } else {
                                    Button(
                                        onClick = {
                                            if (!isOtpSent) {
                                                if (phoneNumber.length < 8) {
                                                    errorMessage = "Please enter a valid mobile number"
                                                    return@Button
                                                }
                                                isLoading = true
                                                viewModel.viewModelScope.launch {
                                                    delay(1200)
                                                    isLoading = false
                                                    isOtpSent = true
                                                    successMessage = "OTP dispatched! For testing, use code: 123456"
                                                }
                                            } else {
                                                isLoading = true
                                                errorMessage = null
                                                viewModel.loginWithMobile(phoneNumber, otpCode,
                                                    onSuccess = {
                                                        isLoading = false
                                                        onAuthSuccess()
                                                    },
                                                    onError = {
                                                        isLoading = false
                                                        errorMessage = it
                                                    }
                                                )
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = primaryBlue),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("mobile_submit_btn")
                                    ) {
                                        Text(
                                            text = if (isOtpSent) "Verify & Log In" else "Send Verification Code",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                    }

                                    if (isOtpSent) {
                                        TextButton(
                                            onClick = { 
                                                isOtpSent = false
                                                otpCode = ""
                                                errorMessage = null
                                                successMessage = null
                                            },
                                            modifier = Modifier
                                                .align(Alignment.CenterHorizontally)
                                                .padding(top = 8.dp)
                                        ) {
                                            Text("Change Mobile Number", color = primaryBlue)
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
}
