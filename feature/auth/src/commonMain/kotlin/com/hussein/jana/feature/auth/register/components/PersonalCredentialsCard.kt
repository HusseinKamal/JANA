package com.hussein.jana.feature.auth.register.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecentActors
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.hussein.jana.core.designsystem.JanaCard
import com.hussein.jana.core.designsystem.JanaTextField
import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.ScholarlyTeal
import com.hussein.jana.core.designsystem.auth_teacher_id_hint
import com.hussein.jana.core.designsystem.auth_teacher_id_label
import com.hussein.jana.core.designsystem.register_email_hint
import com.hussein.jana.core.designsystem.register_email_label
import com.hussein.jana.core.designsystem.register_full_name_bilingual
import com.hussein.jana.core.designsystem.register_full_name_hint
import com.hussein.jana.core.designsystem.register_full_name_label
import com.hussein.jana.core.designsystem.register_personal_title
import com.hussein.jana.feature.auth.message
import com.hussein.jana.feature.auth.register.RegisterIntent
import com.hussein.jana.feature.auth.register.RegisterState
import org.jetbrains.compose.resources.stringResource

/**
 * "Personal Credentials" card — Teacher ID, Email, Full Legal Name.
 * Validation errors render inline per field.
 */
@Composable
fun PersonalCredentialsCard(
    state: RegisterState,
    onIntent: (RegisterIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = !state.isLoading

    JanaCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {

            // ── Section header ────────────────────────────────────────────────
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.RecentActors,
                    contentDescription = null,
                    tint = ScholarlyTeal,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.register_personal_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = ScholarlyTeal,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            // ── Teacher ID (UUID shared by the teacher) ───────────────────────
            JanaTextField(
                value = state.teacherId,
                onValueChange = { onIntent(RegisterIntent.TeacherIdChanged(it)) },
                label = stringResource(Res.string.auth_teacher_id_label),
                placeholder = stringResource(Res.string.auth_teacher_id_hint),
                errorText = state.teacherIdError?.message(),
                enabled = enabled,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
                leadingIcon = Icons.Rounded.School,
                textDirection = TextDirection.Ltr,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))

            // ── Email ─────────────────────────────────────────────────────────
            JanaTextField(
                value = state.email,
                onValueChange = { onIntent(RegisterIntent.EmailChanged(it)) },
                label = stringResource(Res.string.register_email_label),
                placeholder = stringResource(Res.string.register_email_hint),
                errorText = state.emailError?.message(),
                enabled = enabled,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                leadingIcon = Icons.Rounded.AlternateEmail,
                textDirection = TextDirection.Ltr,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))

            // ── Full Legal Name ───────────────────────────────────────────────
            JanaTextField(
                value = state.fullName,
                onValueChange = { onIntent(RegisterIntent.FullNameChanged(it)) },
                label = stringResource(Res.string.register_full_name_label),
                placeholder = stringResource(Res.string.register_full_name_hint),
                errorText = state.fullNameError?.message(),
                enabled = enabled,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                leadingIcon = Icons.Rounded.Person,
                labelTrailing = {
                    Text(
                        text = stringResource(Res.string.register_full_name_bilingual),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            // TODO: collect phone via profile update once the backend RegisterRequest/profile API supports it.
        }
    }
}
