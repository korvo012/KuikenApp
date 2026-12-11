package com.example.data

import android.os.Build
import java.io.File

internal object DeviceRuntimeEnv {
  fun isEmulatorEnvironment(): Boolean {
    val fp = Build.FINGERPRINT.lowercase()
    val model = Build.MODEL.lowercase()
    val manufacturer = Build.MANUFACTURER.lowercase()
    val hardware = Build.HARDWARE.lowercase()
    val product = Build.PRODUCT.lowercase()
    val device = Build.DEVICE.lowercase()
    val board = Build.BOARD.lowercase()
    val brand = Build.BRAND.lowercase()

    if (
      fp.startsWith("generic") ||
        fp.startsWith("unknown") ||
        fp.contains("emulator") ||
        (fp.contains("test-keys") &&
          (brand == "generic" || brand == "aosp" || product.contains("sdk") || product.contains("cf_"))) ||
        model.contains("google_sdk") ||
        model.contains("emulator") ||
        model.contains("android sdk built for") ||
        model.contains("cuttlefish") ||
        manufacturer.contains("genymotion") ||
        hardware.contains("goldfish") ||
        hardware.contains("ranchu") ||
        hardware.contains("cutf") ||
        hardware.contains("vsoc") ||
        product.contains("sdk") ||
        product.contains("emulator") ||
        product.contains("cf_") ||
        product.contains("vbox") ||
        device.contains("vsoc") ||
        device.contains("emulator") ||
        device.contains("generic") ||
        board.contains("cutf") ||
        board.contains("goldfish") ||
        board.contains("ranchu") ||
        (brand.startsWith("generic") && device.startsWith("generic"))
    ) {
      return true
    }

    return runCatching {
      File("/dev/qemu_pipe").exists() ||
        File("/dev/goldfish_pipe").exists() ||
        File("/dev/socket/qemud").exists()
    }.getOrDefault(false)
  }
}
