package app.studypod.ios

import app.studypod.core.AppBlocker
import app.studypod.core.BlockableApp
import app.studypod.core.LockPermission
import app.studypod.core.LockStatus
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Written in Swift in the iOS app, because Apple's Screen Time frameworks have no Objective-C interface
 * that Kotlin could call.
 */
interface ScreenTimeBridge {
    /** False on a simulator or a build without the Family Controls entitlement. */
    val isSupported: Boolean
    val isAuthorized: Boolean

    /** Apps, categories and websites the user picked. Not `selectedCount`: Swift would see that as `selectedCount_`, because [AppBlocker] has one of another type. */
    val pickedCount: Int

    /** [onDone] runs on the main thread, whether or not the user agreed. */
    fun requestAuthorization(onDone: () -> Unit)
    fun openPicker(onDone: () -> Unit)
    fun block(endsAtMs: Long): Boolean
    fun unblock()
}

class IosAppBlocker(private val bridge: ScreenTimeBridge) : AppBlocker {
    override val status = MutableStateFlow(currentStatus())
    override val selectedCount = MutableStateFlow(bridge.pickedCount)
    override val usesSystemPicker = true

    private fun currentStatus(): LockStatus = when {
        !bridge.isSupported -> LockStatus.Unsupported
        !bridge.isAuthorized -> LockStatus.NeedsPermission(listOf(LockPermission.ScreenTime))
        else -> LockStatus.Ready
    }

    override fun refresh() {
        status.value = currentStatus()
        selectedCount.value = bridge.pickedCount
    }

    override fun request(permission: LockPermission) = bridge.requestAuthorization(::refresh)
    override fun openSystemPicker() = bridge.openPicker(::refresh)

    override suspend fun installedApps() = emptyList<BlockableApp>()
    override fun selectedIds() = emptySet<String>()
    override fun select(ids: Set<String>) = Unit

    override fun block(endsAt: Long) = bridge.block(endsAt)
    override fun unblock() = bridge.unblock()
}
