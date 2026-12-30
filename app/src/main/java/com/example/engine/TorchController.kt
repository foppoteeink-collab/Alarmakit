package com.example.engine

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Controls optional back LED camera torch flashing at a safe, controlled cadence (~1.2 Hz)
 * for deaf and deep-sleeping users. Gracefully no-ops if hardware flash is absent.
 */
class TorchController(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var flashJob: Job? = null
    private var activeCameraId: String? = null

    private fun resolveTorchCameraId(): String? {
        if (activeCameraId != null) return activeCameraId
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
        return try {
            val found = manager.cameraIdList.firstOrNull { id ->
                val chars = manager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                hasFlash && isBack
            } ?: manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            activeCameraId = found
            found
        } catch (_: Throwable) {
            null
        }
    }

    fun hasFlashHardware(): Boolean = resolveTorchCameraId() != null

    fun startFlashing() {
        stop()
        val cameraId = resolveTorchCameraId() ?: return
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return

        flashJob = scope.launch {
            var torchOn = false
            try {
                while (isActive) {
                    torchOn = !torchOn
                    try {
                        manager.setTorchMode(cameraId, torchOn)
                    } catch (_: Throwable) {
                        break
                    }
                    delay(if (torchOn) 350L else 500L)
                }
            } finally {
                turnOffSafe(manager, cameraId)
            }
        }
    }

    fun stop() {
        flashJob?.cancel()
        flashJob = null
        val cameraId = activeCameraId ?: return
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        turnOffSafe(manager, cameraId)
    }

    private fun turnOffSafe(manager: CameraManager, cameraId: String) {
        try {
            manager.setTorchMode(cameraId, false)
        } catch (_: Throwable) {
        }
    }
}
