package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.SnBouncyButton
import com.example.ui.components.SnFeedbackBanner
import com.example.ui.theme.SoftOrangeContainer
import com.example.ui.theme.VibrantOrange
import com.example.ui.viewmodel.AuthViewModel

@Composable
fun EmailVerificationScreen(
    email: String,
    authViewModel: AuthViewModel,
    onVerified: () -> Unit,
    onSignOut: () -> Unit
) {
    val state by authViewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(SoftOrangeContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MarkEmailUnread,
                        contentDescription = null,
                        tint = VibrantOrange,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Text(
                    text = "ইমেইল ভেরিফিকেশন প্রয়োজন",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "পূর্ণ অ্যাকাউন্ট সুবিধা ও অর্ডার করার জন্য অনুগ্রহ করে আপনার ইমেইল ($email) যাচাই করুন।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                SnFeedbackBanner(
                    message = state.errorMessage ?: state.successMessage,
                    isError = state.errorMessage != null
                )

                SnBouncyButton(
                    onClick = { authViewModel.reloadVerificationStatus(onVerified) },
                    enabled = !state.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("check_verification_button")
                ) {
                    Text("যাচাইকরণ রিফ্রেশ করুন", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { authViewModel.sendVerificationEmail() },
                    enabled = !state.isLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("resend_verification_button")
                ) {
                    Text("পুনরায় ভেরিফিকেশন লিংক পাঠান")
                }

                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("verification_signout_button")
                ) {
                    Text("অন্য অ্যাকাউন্ট দিয়ে লগইন করুন")
                }
            }
        }
    }
}
