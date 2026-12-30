package app.studypod.android

import android.Manifest
import android.app.AppOpsManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.telecom.TelecomManager
import android.util.Log
import app.studypod.core.AppBlocker
import app.studypod.core.BlockableApp
import app.studypod.core.LockPermission
import app.studypod.core.LockStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

class AndroidAppBlocker(private val context: Context) : AppBlocker {
    private val saved = context.getSharedPreferences("blocker", Context.MODE_PRIVATE)

    override val status = MutableStateFlow(currentStatus())
    override val selectedCount = MutableStateFlow(selectedIds().size)
    override val usesSystemPicker = false

    /** Asks for the notification permission. Set while an activity exists. */
    var askNotifications: (() -> Unit)? = null

    private fun currentStatus(): LockStatus {
        val missing = buildList {
            if (!hasUsageAccess()) add(LockPermission.UsageAccess)
            if (!Settings.canDrawOverlays(context)) add(LockPermission.DrawOverApps)
            // Asked only once: blocking works without it, the user just sees no countdown.
            if (Build.VERSION.SDK_INT >= 33 && !saved.getBoolean(ASKED, false) &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                add(LockPermission.Notifications)
            }
        }
        return if (missing.isEmpty()) LockStatus.Ready else LockStatus.NeedsPermission(missing)
    }

    private fun hasUsageAccess(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    override fun refresh() {
        status.value = currentStatus()
    }

    override fun request(permission: LockPermission) {
        val own = Uri.parse("package:${context.packageName}")
        when (permission) {
            // Most phones open the page of this app. The others only know the list of all apps.
            LockPermission.UsageAccess ->
                open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, own), Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            LockPermission.DrawOverApps ->
                open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, own), Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
            LockPermission.Notifications -> {
                saved.edit().putBoolean(ASKED, true).apply()
                askNotifications?.invoke()
                refresh()
            }
            LockPermission.ScreenTime -> Unit
        }
    }

    private fun open(vararg choices: Intent) {
        for (intent in choices) {
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: ActivityNotFoundException) {
                continue
            }
        }
    }

    override fun openSystemPicker() = Unit

    override suspend fun installedApps(): List<BlockableApp> = withContext(Dispatchers.Default) {
        val packages = context.packageManager
        // Calls must always work, so the phone app is not offered.
        val phone = context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
        packages.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName && it.packageName != phone }
            .map { BlockableApp(it.packageName, it.loadLabel(packages).toString()) }
            .sortedBy { it.name.lowercase() }
    }

    override fun selectedIds(): Set<String> = saved.getStringSet(SELECTED, null)?.toSet().orEmpty()

    override fun select(ids: Set<String>) {
        saved.edit().putStringSet(SELECTED, ids).apply()
        selectedCount.value = ids.size
    }

    override fun block(endsAt: Long): Boolean = try {
        context.startForegroundService(BlockerService.intent(context, endsAt))
        true
    } catch (e: IllegalStateException) {
        // Android refuses this while the app is in the background.
        Log.w("StudyPod", "Blocker not started", e)
        false
    }

    override fun unblock() {
        context.stopService(Intent(context, BlockerService::class.java))
    }

    private companion object {
        const val SELECTED = "selected"
        const val ASKED = "askedNotifications"
    }
}
