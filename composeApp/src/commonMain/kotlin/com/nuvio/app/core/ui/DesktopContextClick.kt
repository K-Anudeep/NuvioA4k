package com.nuvio.app.core.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Indication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import com.nuvio.app.isDesktop

@OptIn(ExperimentalFoundationApi::class)
internal fun Modifier.platformContextClickable(
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit,
    onContextClick: (() -> Unit)? = null,
): Modifier =
    if (isDesktop) {
        this
            .clickable(
                enabled = enabled,
                role = role,
                onClick = onClick,
            )
            .desktopSecondaryClick(enabled = enabled, onContextClick = onContextClick)
    } else {
        this.combinedClickable(
            enabled = enabled,
            role = role,
            onClick = onClick,
            onLongClick = onContextClick,
        )
    }

@OptIn(ExperimentalFoundationApi::class)
internal fun Modifier.platformContextClickable(
    interactionSource: MutableInteractionSource?,
    indication: Indication?,
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit,
    onContextClick: (() -> Unit)? = null,
): Modifier =
    if (isDesktop) {
        this
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                enabled = enabled,
                role = role,
                onClick = onClick,
            )
            .desktopSecondaryClick(enabled = enabled, onContextClick = onContextClick)
    } else {
        this.combinedClickable(
            interactionSource = interactionSource,
            indication = indication,
            enabled = enabled,
            role = role,
            onClick = onClick,
            onLongClick = onContextClick,
        )
    }

private fun Modifier.desktopSecondaryClick(
    enabled: Boolean,
    onContextClick: (() -> Unit)?,
): Modifier {
    if (!enabled || onContextClick == null) return this
    return pointerInput(enabled, onContextClick) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                if (event.type == PointerEventType.Press &&
                    event.buttons.isSecondaryPressed &&
                    event.changes.none { it.isConsumed }
                ) {
                    event.changes.forEach { it.consume() }
                    onContextClick()
                }
            }
        }
    }
}
