package com.example.ui.timer.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Tactile 3x4 numeric keypad:
 * 1  2  3
 * 4  5  6
 * 7  8  9
 * 00 0 (del)
 */
@Composable
fun TimerKeypadGrid(
    onDigitClick: (Char) -> Unit,
    onDoubleZeroClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onClearLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("timer_keypad_grid"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        KeypadRow {
            DigitKey(label = "1", onClick = { onDigitClick('1') }, modifier = Modifier.weight(1f))
            DigitKey(label = "2", onClick = { onDigitClick('2') }, modifier = Modifier.weight(1f))
            DigitKey(label = "3", onClick = { onDigitClick('3') }, modifier = Modifier.weight(1f))
        }
        KeypadRow {
            DigitKey(label = "4", onClick = { onDigitClick('4') }, modifier = Modifier.weight(1f))
            DigitKey(label = "5", onClick = { onDigitClick('5') }, modifier = Modifier.weight(1f))
            DigitKey(label = "6", onClick = { onDigitClick('6') }, modifier = Modifier.weight(1f))
        }
        KeypadRow {
            DigitKey(label = "7", onClick = { onDigitClick('7') }, modifier = Modifier.weight(1f))
            DigitKey(label = "8", onClick = { onDigitClick('8') }, modifier = Modifier.weight(1f))
            DigitKey(label = "9", onClick = { onDigitClick('9') }, modifier = Modifier.weight(1f))
        }
        KeypadRow {
            DigitKey(
                label = "00",
                onClick = onDoubleZeroClick,
                modifier = Modifier.weight(1f),
                testTag = "timer_key_00"
            )
            DigitKey(
                label = "0",
                onClick = { onDigitClick('0') },
                modifier = Modifier.weight(1f),
                testTag = "timer_key_0"
            )
            DeleteKey(
                onClick = onDeleteClick,
                onLongClick = onClearLongClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KeypadRow(
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DigitKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "timer_key_$label"
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DeleteKey(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("timer_key_delete")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                contentDescription = stringResource(R.string.timer_delete_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
