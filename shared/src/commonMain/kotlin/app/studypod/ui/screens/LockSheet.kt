package app.studypod.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.studypod.Strings
import app.studypod.core.AppGraph
import app.studypod.core.BlockableApp
import app.studypod.core.LockPermission
import app.studypod.core.LockStatus
import app.studypod.design.Desk
import app.studypod.design.LocalType
import app.studypod.ui.Field
import app.studypod.ui.KeyButton
import app.studypod.ui.PaperRow
import app.studypod.ui.PaperSheet
import app.studypod.ui.Text

/** Asks for the permissions first, then lets the user pick the apps to lock. */
@Composable
fun LockSheet(graph: AppGraph, visible: Boolean, onClose: () -> Unit) {
    val blocker = graph.platform.blocker
    val status by blocker.status.collectAsState()
    val missing = (status as? LockStatus.NeedsPermission)?.missing.orEmpty()
    LaunchedEffect(visible) { if (visible) blocker.refresh() }

    if (missing.isNotEmpty()) {
        PaperSheet(visible, Strings.LOCK_PERMISSION_TITLE, onClose) {
            missing.forEach { Permission(it) { blocker.request(it) } }
        }
        return
    }
    PaperSheet(visible, Strings.LOCK_TITLE, onClose, scrolls = false) {
        val type = LocalType.current
        val count by blocker.selectedCount.collectAsState()
        Text(Strings.LOCK_INTRO, type.body, Desk.inkSoft)
        Spacer(Modifier.height(14.dp))
        if (blocker.usesSystemPicker) {
            KeyButton(Strings.LOCK_PICK_SYSTEM, blocker::openSystemPicker, Modifier.fillMaxWidth(), Desk.ink, Desk.paper)
            Spacer(Modifier.height(12.dp))
            Text(if (count == 0) Strings.LOCK_NONE else Strings.lockCount(count), type.body, Desk.ink)
            Spacer(Modifier.height(8.dp))
        } else {
            AppList(graph)
        }
    }
}

@Composable
private fun Permission(permission: LockPermission, onGrant: () -> Unit) {
    val type = LocalType.current
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(Strings.permissionTitle(permission), type.heading, Desk.ink)
            Text(Strings.permissionReason(permission), type.small, Desk.inkSoft)
        }
        Spacer(Modifier.width(14.dp))
        KeyButton(Strings.GRANT, onGrant, color = Desk.ink, ink = Desk.paper)
    }
}

@Composable
private fun AppList(graph: AppGraph) {
    val blocker = graph.platform.blocker
    var apps by remember { mutableStateOf<List<BlockableApp>?>(null) }
    var chosen by remember { mutableStateOf(blocker.selectedIds()) }
    var query by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { apps = blocker.installedApps() }

    Field(Strings.LOCK_SEARCH, query, { query = it })
    Spacer(Modifier.height(8.dp))
    val shown = remember(apps, query) {
        // Chosen apps come first, in the order they had when the sheet opened.
        apps.orEmpty().filter { it.name.contains(query.trim(), ignoreCase = true) }.sortedByDescending { it.id in chosen }
    }
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
        items(shown, key = { it.id }) { app ->
            PaperRow(
                app.name, "",
                {
                    chosen = if (app.id in chosen) chosen - app.id else chosen + app.id
                    blocker.select(chosen)
                },
                checked = app.id in chosen,
            )
        }
        item { Text(Strings.BATTERY_HINT, LocalType.current.small, Desk.inkSoft, Modifier.padding(vertical = 14.dp)) }
    }
}
