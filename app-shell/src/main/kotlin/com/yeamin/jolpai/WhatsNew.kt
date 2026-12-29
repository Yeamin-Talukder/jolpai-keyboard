package com.yeamin.jolpai

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yeamin.jolpai.ui.R as UiR
import kotlinx.coroutines.launch

/** "What's new" on the home page, with a dot until this [version]'s changes have been opened. */
@Composable
fun WhatsNewTile(version: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val unread = HomeMemory.newsSeen != version
    SmallTile(
        tr("What's new", "নতুন কী আছে"),
        tr("In $version", "${version.digits()}-এ"),
        UiR.drawable.ms_new_releases,
        GroupTone.TERTIARY,
        modifier,
        dot = if (unread) tr("Not opened yet", "এখনো দেখা হয়নি") else null,
        onClick = onClick,
    )
}

/** A low tile: icon, title and one line under it. [dot] says what the dot on its icon means. */
@Composable
fun SmallTile(
    title: String,
    note: String,
    @DrawableRes icon: Int,
    tone: GroupTone,
    modifier: Modifier = Modifier,
    dot: String? = null,
    leading: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = scheme.surfaceContainer, modifier = modifier) {
        Row(
            Modifier.highlight(title).heightIn(min = 60.dp).padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                if (leading != null) leading() else MsIcon(icon, null, tint = toneColors(tone).second)
                if (dot != null) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 3.dp, y = (-3).dp)
                            .size(11.dp)
                            .background(scheme.primary, CircleShape)
                            .border(2.dp, scheme.surfaceContainer, CircleShape)
                            .semantics { contentDescription = dot },
                    )
                }
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(note, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * Every version's changes, newest first; the [installed] one is marked. When an update is
 * [available], its changes come first (from its release notes).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsNewSheet(installed: String, available: LatestRelease?, onClose: () -> Unit) {
    val context = LocalContext.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(Modifier.padding(start = 20.dp, end = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                UiR.drawable.ms_new_releases,
                container = MaterialTheme.colorScheme.tertiaryContainer,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Spacer(Modifier.width(14.dp))
            Text(tr("What's new", "নতুন কী আছে"), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = { scope.launch { sheet.hide() }.invokeOnCompletion { onClose() } }) {
                MsIcon(UiR.drawable.ms_close, tr("Close", "বন্ধ করুন"))
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (available != null) {
                item(key = "available") {
                    ReleaseCard(tr("Version ${available.version}", "ভার্সন ${available.version}"), tr("Update", "আপডেট"), available.notes)
                }
            }
            items(Changelog.RELEASES, key = { it.version }) { r ->
                // The changes themselves stay English, so the version and date keep Latin digits.
                ReleaseCard(
                    if (r.released) tr("Version ${r.version} · ${r.date}", "ভার্সন ${r.version} · ${r.date}")
                    else tr("${r.version} · in development", "${r.version} · তৈরি হচ্ছে"),
                    if (r.released && AppUpdates.compareVersions(r.version, installed) == 0) tr("Installed", "ইনস্টল করা") else null,
                    r.changes,
                )
            }
            item(key = "all") {
                FilledTonalButton(onClick = { openLink(context, JolpaiLinks.RELEASES) }, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("All releases", "সব রিলিজ"))
                }
            }
        }
    }
}

@Composable
private fun ReleaseCard(title: String, tag: String?, changes: List<String>) {
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                if (tag != null) {
                    Spacer(Modifier.width(10.dp))
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            tag,
                            Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
            changes.forEach { change ->
                Row {
                    Text("•", Modifier.width(16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    Text(change, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
