package com.yeamin.jolpai.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yeamin.jolpai.clipboard.PanelColors

/** The height of a panel's bottom row, which starts with [BackToKeysButton]. */
internal val PANEL_BAR_HEIGHT = 44.dp

/**
 * The way back from a panel that covers the keys. Every such panel puts it in the same place:
 * the start of its bottom row, 8 dp in from the left. It reads like the ABC key of the symbol
 * pages ("কখগ" on a fixed Bangla layout), with a keyboard icon so it can't be mistaken.
 */
@Composable
internal fun BackToKeysButton(bangla: Boolean, colors: PanelColors, onClick: () -> Unit) {
    val view = LocalView.current
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(50)
    val description = if (bangla) "কীবোর্ডে ফিরে যান" else "Back to the keyboard"
    fun press() {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        onClick()
    }
    // The whole row height takes the touch; the pill inside is what shows.
    Box(
        Modifier
            .height(PANEL_BAR_HEIGHT)
            .clickable(interactionSource = source, indication = null) { press() }
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { press(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .height(36.dp)
                .widthIn(min = 64.dp)
                .clip(shape)
                .background(colors.accent.copy(alpha = 0.2f).compositeOver(colors.surface))
                .border(1.dp, colors.accent.copy(alpha = 0.65f), shape)
                .indication(source, ripple())
                .padding(horizontal = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ms_keyboard), null, tint = colors.text, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (bangla) "কখগ" else "ABC", color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
