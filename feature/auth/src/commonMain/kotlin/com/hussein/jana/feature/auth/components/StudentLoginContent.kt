package com.hussein.jana.feature.auth.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.hussein.jana.core.designsystem.AmberDark
import com.hussein.jana.core.designsystem.JanaButton
import com.hussein.jana.core.designsystem.JanaErrorBanner
import com.hussein.jana.core.designsystem.JanaLogoCard
import com.hussein.jana.core.designsystem.JanaPasswordField
import com.hussein.jana.core.designsystem.JanaTextField
import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.auth_btn_student
import com.hussein.jana.core.designsystem.auth_email_hint
import com.hussein.jana.core.designsystem.auth_email_label
import com.hussein.jana.core.designsystem.auth_forgot_password
import com.hussein.jana.core.designsystem.auth_no_account
import com.hussein.jana.core.designsystem.auth_or_continue
import com.hussein.jana.core.designsystem.auth_password_hint
import com.hussein.jana.core.designsystem.auth_password_label
import com.hussein.jana.core.designsystem.auth_password_protected
import com.hussein.jana.core.designsystem.auth_register_link
import com.hussein.jana.core.designsystem.auth_remember_device
import com.hussein.jana.core.designsystem.auth_subtitle_student
import com.hussein.jana.core.designsystem.auth_teacher_id_hint
import com.hussein.jana.core.designsystem.auth_teacher_id_label
import com.hussein.jana.core.designsystem.auth_welcome_student
import com.hussein.jana.feature.auth.LoginIntent
import com.hussein.jana.feature.auth.LoginState
import com.hussein.jana.feature.auth.message
import org.jetbrains.compose.resources.stringResource

@Composable
fun StudentLoginContent(
    state: LoginState,
    onIntent: (LoginIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = !state.isLoading

    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        // Hero — centered JANA logo replaces the generic Person icon
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
        ) {
            JanaLogoCard(size = 72.dp)
        }

        // Headline
        Text(
            text = stringResource(Res.string.auth_welcome_student),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Subtitle
        Text(
            text = stringResource(Res.string.auth_subtitle_student),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(20.dp))

        // Teacher ID — the UUID each student receives from their teacher before signing in
        JanaTextField(
            value = state.teacherId,
            onValueChange = { onIntent(LoginIntent.TeacherIdChanged(it)) },
            label = "${stringResource(Res.string.auth_teacher_id_label)} *",
            placeholder = stringResource(Res.string.auth_teacher_id_hint),
            errorText = state.teacherIdError?.message(),
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
            leadingIcon = Icons.Rounded.School,
            textDirection = TextDirection.Ltr,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Email
        JanaTextField(
            value = state.email,
            onValueChange = { onIntent(LoginIntent.EmailChanged(it)) },
            label = "${stringResource(Res.string.auth_email_label)} *",
            placeholder = stringResource(Res.string.auth_email_hint),
            errorText = state.emailError?.message(),
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            leadingIcon = Icons.Rounded.AlternateEmail,
            textDirection = TextDirection.Ltr,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Password
        JanaPasswordField(
            value = state.password,
            onValueChange = { onIntent(LoginIntent.PasswordChanged(it)) },
            label = "${stringResource(Res.string.auth_password_label)} *",
            isVisible = state.isPasswordVisible,
            onToggleVisibility = { onIntent(LoginIntent.TogglePasswordVisibility) },
            placeholder = stringResource(Res.string.auth_password_hint),
            errorText = state.passwordError?.message(),
            enabled = enabled,
            labelTrailing = { ProtectedBadge() },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Remember device + Forgot password — weight splits the row cleanly on one line
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Checkbox(
                checked = state.rememberDevice,
                onCheckedChange = { onIntent(LoginIntent.ToggleRememberDevice) },
                enabled = enabled,
            )
            // Weight(1f): takes all space that "Forgot Password?" doesn't need
            Text(
                text = stringResource(Res.string.auth_remember_device),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(onClick = { onIntent(LoginIntent.ForgotPasswordClicked) }) {
                Text(
                    text = stringResource(Res.string.auth_forgot_password),
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberDark,
                    maxLines = 1,
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // General error (backend / session) or transient info message
        val bannerText = state.generalError?.message() ?: state.infoMessage?.message()
        if (bannerText != null) {
            JanaErrorBanner(message = bannerText, modifier = Modifier.padding(bottom = 12.dp))
        }

        // Sign In button
        JanaButton(
            text = stringResource(Res.string.auth_btn_student),
            onClick = { onIntent(LoginIntent.SignInClicked) },
            isLoading = state.isLoading,
            shape = RoundedCornerShape(50),
            modifier = Modifier.height(56.dp),
        )
        Spacer(modifier = Modifier.height(20.dp))

        // Divider
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f))
            Text(
                text = stringResource(Res.string.auth_or_continue),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            HorizontalDivider(modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(16.dp))

        // Social login
        SocialLoginRow(
            onGoogleClick = { onIntent(LoginIntent.GoogleSignInClicked) },
            onFacebookClick = { onIntent(LoginIntent.FacebookSignInClicked) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(20.dp))

        // Footer — register link
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.auth_no_account),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.width(4.dp))
            val registerText = buildAnnotatedString {
                withStyle(
                    style = SpanStyle(
                        color = AmberDark,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline,
                    ),
                ) {
                    append(stringResource(Res.string.auth_register_link))
                    append(" →")
                }
            }
            TextButton(
                onClick = { onIntent(LoginIntent.RegisterClicked) },
                contentPadding = PaddingValues(0.dp),
            ) {
                Text(text = registerText, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun ProtectedBadge() {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
    ) {
        Text(
            text = stringResource(Res.string.auth_password_protected),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
