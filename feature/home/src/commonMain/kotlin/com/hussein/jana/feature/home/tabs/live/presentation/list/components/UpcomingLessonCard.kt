package com.hussein.jana.feature.home.tabs.live.presentation.list.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.OutlinedButton
import com.hussein.jana.core.designsystem.live_cancel_lesson
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.hussein.jana.core.designsystem.AmberDark
import com.hussein.jana.core.designsystem.AmberLight
import com.hussein.jana.core.designsystem.JanaDateTimeLabel
import com.hussein.jana.core.designsystem.JanaStatusChip
import com.hussein.jana.core.designsystem.LiveRed
import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.ScholarlyTeal
import com.hussein.jana.core.designsystem.live_join_zoom
import com.hussein.jana.core.designsystem.live_status_cancelled
import com.hussein.jana.core.designsystem.live_status_ended
import com.hussein.jana.core.designsystem.live_status_live_now
import com.hussein.jana.core.designsystem.live_status_upcoming
import com.hussein.jana.feature.home.tabs.live.domain.model.LessonStatus
import com.hussein.jana.feature.home.tabs.live.domain.model.LiveLesson
import com.hussein.jana.feature.home.tabs.live.presentation.lessonScheduleText
import org.jetbrains.compose.resources.stringResource

import androidx.compose.ui.text.style.TextOverflow

@Composable
fun UpcomingLessonCard(
    lesson: LiveLesson,
    onLessonClick: () -> Unit,
    onJoinZoomClick: () -> Unit,
    modifier: Modifier = Modifier,
    isJoining: Boolean = false,
    /** Shows a "Cancel lesson" button under Join when set. Null hides it. */
    onCancelClick: (() -> Unit)? = null,
) {
    val (statusTextRes, containerColor, textColor) = when (lesson.status) {
        LessonStatus.LIVE_NOW -> Triple(
            Res.string.live_status_live_now,
            LiveRed.copy(alpha = 0.15f),
            LiveRed,
        )
        LessonStatus.ENDED -> Triple(
            Res.string.live_status_ended,
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LessonStatus.CANCELLED -> Triple(
            Res.string.live_status_cancelled,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        )
        LessonStatus.UPCOMING -> Triple(
            Res.string.live_status_upcoming,
            AmberLight,
            AmberDark,
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onLessonClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                JanaStatusChip(
                    status = stringResource(statusTextRes),
                    containerColor = containerColor,
                    textColor = textColor,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = lesson.subject,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = lesson.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(12.dp))

            JanaDateTimeLabel(
                formattedDateTime = lessonScheduleText(lesson),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onJoinZoomClick,
                enabled = !isJoining,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.VideoCall,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.live_join_zoom),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onCancelClick != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onCancelClick,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.live_cancel_lesson),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
