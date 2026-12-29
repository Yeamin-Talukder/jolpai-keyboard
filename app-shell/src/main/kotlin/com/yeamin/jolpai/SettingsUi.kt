package com.yeamin.jolpai

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.delay
import com.yeamin.jolpai.ui.R as UiR

/*
 * Jolpai's settings design system: Material 3 with Material Symbols (Rounded) icons, the same
 * icon files the keyboard draws (keyboard-ui/res/drawable/ms_*.xml).
 *
 * Every screen is a SettingsScaffold (title beside the back button) holding
 * SettingsGroups: rounded cards of rows, each row led by a tinted icon badge.
 */

/** A Material Symbol from keyboard-ui's drawables. */
@Composable
fun MsIcon(@DrawableRes res: Int, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) =
    Icon(painterResource(res), contentDescription, modifier, tint)

/**
 * The setting the search box just opened: its row scrolls into view and is tinted for a moment,
 * so nobody has to hunt for it on the page. [title] is the row's title in the app's language.
 */
class Highlight {
    var title by mutableStateOf<String?>(null)
}

val LocalHighlight = staticCompositionLocalOf { Highlight() }

/** How long a found setting stays tinted. */
const val HIGHLIGHT_MS = 2600L

/** Tints this row and brings it into view while it is the one search opened (see [Highlight]). */
@Composable
fun Modifier.highlight(title: String?, corner: Int = 20): Modifier {
    val on = title != null && LocalHighlight.current.title == title
    val requester = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    if (on) {
        LaunchedEffect(title) {
            delay((PAGE_MS + PAGE_DELAY_MS).toLong()) // once the page has slid in
            // Some room above and below, so the row is clear of the title and the floating button.
            requester.bringIntoView(with(density) { Rect(0f, -96.dp.toPx(), 1f, 170.dp.toPx()) })
        }
    }
    val tint by animateColorAsState(
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (on) 1f else 0f),
        tween(400),
        label = "highlight",
    )
    return this.bringIntoViewRequester(requester).background(tint, RoundedCornerShape(corner.dp))
}

/** Whether the window is tall enough to keep the keyboard preview in view above a page's settings. */
@Composable
fun canPinPreview(): Boolean =
    with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } >= 640.dp

/**
 * A settings screen: title beside the back arrow, and [content] in a column with the standard
 * side margins. [pinned] stays in view above it while it scrolls (the keyboard preview).
 * [scrollable] false lets the content hold its own lazy list (give that list `Modifier.weight(1f)`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScaffold(
    title: String,
    onBack: (() -> Unit)?,
    scrollable: Boolean = true,
    pinned: (@Composable ColumnScope.() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scroll.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(title, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) { MsIcon(UiR.drawable.ms_arrow_back, tr("Back", "পেছনে")) }
                    }
                },
                actions = actions,
                scrollBehavior = scroll,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    // Over a pinned preview the bar keeps the page's colour: only what is under both scrolls.
                    scrolledContainerColor = if (pinned == null) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { inner ->
        Column(Modifier.padding(inner).imePadding().fillMaxSize()) {
            if (pinned != null) Column(Modifier.padding(horizontal = 16.dp), content = pinned)
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                content()
                // Room under the last row for the floating "try the keyboard" button.
                if (scrollable) Spacer(Modifier.height(FabClearance))
            }
        }
    }
}

/** A titled group of rows on one rounded card. */
@Composable
fun SettingsGroup(title: String? = null, tone: GroupTone = GroupTone.SECONDARY, content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalGroupTone provides tone) { GroupBody(title, content) }
}

@Composable
private fun GroupBody(title: String?, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.highlight(title, corner = 24).padding(vertical = 6.dp), content = content)
        }
    }
}

/** Colour family for a group's icon badges, so sections are easy to tell apart. */
enum class GroupTone { PRIMARY, SECONDARY, TERTIARY }

val LocalGroupTone = compositionLocalOf { GroupTone.SECONDARY }

@Composable
internal fun toneColors(tone: GroupTone): Pair<Color, Color> = with(MaterialTheme.colorScheme) {
    when (tone) {
        GroupTone.PRIMARY -> primaryContainer to onPrimaryContainer
        GroupTone.SECONDARY -> secondaryContainer to onSecondaryContainer
        GroupTone.TERTIARY -> tertiaryContainer to onTertiaryContainer
    }
}

/** A gentle spring: rows sink a little while pressed and settle back. */
@Composable
private fun pressScale(source: MutableInteractionSource): Float {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.97f else 1f,
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    return scale
}

/** The icon in a tinted circle that leads each row. */
@Composable
fun IconBadge(
    @DrawableRes icon: Int,
    container: Color = toneColors(LocalGroupTone.current).first,
    tint: Color = toneColors(LocalGroupTone.current).second,
    size: Int = 40,
) {
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        MsIcon(icon, null, Modifier.size((size * 0.55f).dp), tint)
    }
}

/** Row layout shared by every item: badge, title + summary, trailing control. */
@Composable
private fun RowBody(
    @DrawableRes icon: Int?,
    title: String,
    summary: String?,
    enabled: Boolean,
    modifier: Modifier,
    summaryLines: Int = Int.MAX_VALUE,
    trailing: @Composable (() -> Unit)?,
) {
    Row(
        modifier
            .highlight(title)
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .alpha(if (enabled) 1f else 0.45f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            IconBadge(icon)
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal))
            if (!summary.isNullOrEmpty()) {
                Text(
                    summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = summaryLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

/** A row that opens something: icon badge, title, summary (at most [summaryLines] lines) and a chevron. */
@Composable
fun SettingsItem(
    title: String,
    summary: String? = null,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    showChevron: Boolean = true,
    summaryLines: Int = Int.MAX_VALUE,
    trailing: @Composable (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source)
    RowBody(
        icon, title, summary, enabled,
        Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(20.dp))
            .clickable(interactionSource = source, indication = ripple(), enabled = enabled, onClick = onClick),
        summaryLines,
        trailing ?: if (showChevron) {
            { MsIcon(UiR.drawable.ms_chevron_right, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            null
        },
    )
}

/** An on/off setting: the whole row toggles. */
@Composable
fun SettingsSwitch(
    title: String,
    summary: String? = null,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source)
    RowBody(
        icon, title, summary, enabled,
        Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(20.dp))
            .toggleable(value = checked, interactionSource = source, indication = ripple(), enabled = enabled, role = Role.Switch, onValueChange = onChange),
    ) { Switch(checked = checked, onCheckedChange = null, enabled = enabled) }
}

/**
 * One choice of a few, in a single row: icon, title and a short explanation, with the choices as
 * buttons underneath across the whole card (equal widths when there are three or fewer short ones).
 * It replaces a group of radio rows plus a separate note, so a page shows the same options in less space.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> SettingsChoice(
    title: String,
    summary: String?,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) {
    Column(
        Modifier
            .highlight(title)
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .alpha(if (enabled) 1f else 0.45f),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                IconBadge(icon)
                Spacer(Modifier.width(16.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal))
                if (!summary.isNullOrEmpty()) {
                    Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (options.size <= 3 && options.all { it.second.length <= 12 }) {
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (value, label) ->
                    ChoiceButton(label, value == selected, enabled, Modifier.weight(1f)) { onSelect(value) }
                }
            }
        } else {
            FlowRow(
                Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                options.forEach { (value, label) -> ChoiceButton(label, value == selected, enabled) { onSelect(value) } }
            }
        }
    }
}

/** One of a [SettingsChoice]'s options: outlined, and filled when it is the one in use. */
@Composable
private fun ChoiceButton(label: String, selected: Boolean, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(if (selected) scheme.secondaryContainer else scheme.surfaceContainer, label = "choice")
    val line by animateColorAsState(if (selected) scheme.primary else scheme.outline.copy(alpha = 0.6f), label = "choiceLine")
    Surface(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = container,
        contentColor = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
        border = BorderStroke(1.dp, line),
        modifier = modifier.semantics { role = Role.RadioButton },
    ) {
        Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 14.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}

/** One choice of several: the whole row selects. */
@Composable
fun SettingsRadio(title: String, summary: String? = null, selected: Boolean, enabled: Boolean = true, onSelect: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .alpha(if (enabled) 1f else 0.45f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (summary != null) Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Explanatory text under a group or at the top of a screen. */
@Composable
fun SettingsNote(text: String, modifier: Modifier = Modifier) =
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    )

/** Space to leave under a page's last row so the floating keyboard button never covers it. */
val FabClearance = 96.dp

/** Padding for text and controls placed directly inside a [SettingsGroup]. */
val GroupContentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
