package com.hussein.jana.core.designsystem.paging

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import com.hussein.jana.core.designsystem.JanaLoadingState
import com.hussein.jana.core.designsystem.Res
import com.hussein.jana.core.designsystem.btn_retry
import com.hussein.jana.core.designsystem.paging_footer_error
import org.jetbrains.compose.resources.stringResource

/**
 * Footer for an appending list: a spinner while the next page loads, or an error row with a
 * Retry button when it failed. Emits nothing in any other state.
 */
fun LazyListScope.janaPagingFooter(
    appendState: LoadState,
    onRetry: () -> Unit,
) {
    when (appendState) {
        is LoadState.Loading -> item(key = "paging_footer_loading") { JanaLoadingState() }
        is LoadState.Error -> item(key = "paging_footer_error") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.paging_footer_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = onRetry) {
                    Text(text = stringResource(Res.string.btn_retry))
                }
            }
        }
        is LoadState.NotLoading -> Unit
    }
}
