package com.scholarnote.core.data.stylus

import android.app.role.RoleManager
import android.content.Context
import android.database.ContentObserver
import android.hardware.input.InputManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.InputDevice
import android.view.MotionEvent
import android.view.ViewConfiguration
import com.scholarnote.core.model.SystemStylusProfile
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

interface StylusSettingsGateway {
    fun currentProfile(): SystemStylusProfile
    fun observeProfile(): Flow<SystemStylusProfile>
}

@Singleton
class SystemStylusSettingsInspector @Inject constructor(
    @ApplicationContext private val context: Context
) : StylusSettingsGateway {

    override fun currentProfile(): SystemStylusProfile {
        val resolver = context.contentResolver

        val handwritingSetting = readSecureBoolean(resolver, KEY_STYLUS_HANDWRITING_ENABLED)
        val pointerIconSetting = readSecureBoolean(resolver, KEY_STYLUS_POINTER_ICON_ENABLED)
        val notesRoleHeld = checkNotesRoleHeld()

        val stylusDevices = mutableListOf<String>()
        var supportsPressure = false
        var supportsTilt = false
        var pressureMin = 0f
        var pressureMax = 1f

        val deviceIds = runCatching { InputDevice.getDeviceIds() }.getOrDefault(IntArray(0))
        deviceIds.forEach { deviceId ->
            val device = runCatching { InputDevice.getDevice(deviceId) }.getOrNull() ?: return@forEach
            if (isStylusInputDevice(device)) {
                stylusDevices.add(device.name.ifBlank { "Hardware Stylus" })
                device.getMotionRange(MotionEvent.AXIS_PRESSURE)?.let { range ->
                    supportsPressure = true
                    pressureMin = range.min
                    pressureMax = range.max.coerceAtLeast(range.min + 0.01f)
                }
                if (device.getMotionRange(MotionEvent.AXIS_TILT) != null) {
                    supportsTilt = true
                }
            }
        }

        val touchSlop = runCatching { ViewConfiguration.get(context).scaledTouchSlop }
            .getOrDefault(24)

        return SystemStylusProfile(
            systemHandwritingEnabled = handwritingSetting,
            systemPointerIconEnabled = pointerIconSetting,
            systemNoteRoleHeld = notesRoleHeld,
            connectedStylusNames = stylusDevices.distinct(),
            supportsHardwarePressure = supportsPressure,
            supportsHardwareTilt = supportsTilt,
            pressureMin = pressureMin,
            pressureMax = pressureMax,
            touchSlopPx = touchSlop
        )
    }

    override fun observeProfile(): Flow<SystemStylusProfile> = callbackFlow {
        trySend(currentProfile())

        val mainHandler = Handler(Looper.getMainLooper())
        val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
        val inputListener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) {
                trySend(currentProfile())
            }

            override fun onInputDeviceRemoved(deviceId: Int) {
                trySend(currentProfile())
            }

            override fun onInputDeviceChanged(deviceId: Int) {
                trySend(currentProfile())
            }
        }
        runCatching { inputManager?.registerInputDeviceListener(inputListener, mainHandler) }

        val observer = object : ContentObserver(mainHandler) {
            override fun onChange(selfChange: Boolean) {
                trySend(currentProfile())
            }
        }
        val resolver = context.contentResolver
        runCatching {
            resolver.registerContentObserver(
                Settings.Secure.getUriFor(KEY_STYLUS_HANDWRITING_ENABLED),
                false,
                observer
            )
            resolver.registerContentObserver(
                Settings.Secure.getUriFor(KEY_STYLUS_POINTER_ICON_ENABLED),
                false,
                observer
            )
        }

        awaitClose {
            runCatching { inputManager?.unregisterInputDeviceListener(inputListener) }
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }.distinctUntilChanged()

    private fun readSecureBoolean(
        resolver: android.content.ContentResolver,
        key: String
    ): Boolean? = runCatching {
        when (Settings.Secure.getInt(resolver, key, -1)) {
            1 -> true
            0 -> false
            else -> null
        }
    }.getOrNull()

    private fun checkNotesRoleHeld(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return false
        return runCatching {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_NOTES) ?: false
        }.getOrDefault(false)
    }

    private fun isStylusInputDevice(device: InputDevice): Boolean {
        val hasStylusSource = (device.sources and InputDevice.SOURCE_STYLUS) == InputDevice.SOURCE_STYLUS
        val hasBtStylusSource = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            (device.sources and InputDevice.SOURCE_BLUETOOTH_STYLUS) == InputDevice.SOURCE_BLUETOOTH_STYLUS
        } else {
            false
        }
        return hasStylusSource || hasBtStylusSource
    }

    private companion object {
        const val KEY_STYLUS_HANDWRITING_ENABLED = "stylus_handwriting_enabled"
        const val KEY_STYLUS_POINTER_ICON_ENABLED = "stylus_pointer_icon_enabled"
    }
}
