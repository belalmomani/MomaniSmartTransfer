package com.momani.smarttransfer.adb

data class TvApp(val pkg: String, val system: Boolean, val disabled: Boolean) {
    /** Core system packages stay untouchable: turning them off can leave the TV unusable. */
    val isProtected get() = pkg == "android" || pkg.startsWith("com.android.") || pkg in CORE

    private companion object {
        val CORE = setOf(
            "com.google.android.tvlauncher", "com.google.android.tvrecommendations", "com.google.android.gms",
            "com.google.android.gsf", "com.google.android.permissioncontroller", "com.google.android.packageinstaller",
            "com.google.android.inputmethod.latin", "com.google.android.apps.tv.launcherx",
        )
    }
}

private val PACKAGE_NAME = Regex("[A-Za-z0-9._]+")

private fun String.packages(): List<String> =
    lines().map { it.trim() }.filter { it.startsWith("package:") }.map { it.removePrefix("package:").substringBefore(' ') }

suspend fun AdbSession.listApps(): List<TvApp> {
    val all = shell("pm list packages").output.packages()
    val system = shell("pm list packages -s").output.packages().toSet()
    val off = shell("pm list packages -d").output.packages().toSet()
    return all.map { TvApp(it, it in system, it in off) }.sortedBy { it.pkg }
}

/** Turns an app off (it stays installed and can be turned back on) or back on. */
suspend fun AdbSession.setEnabled(pkg: String, enabled: Boolean): Boolean {
    require(PACKAGE_NAME.matches(pkg)) { "bad package name" }
    val cmd = if (enabled) "pm enable --user 0 $pkg" else "pm disable-user --user 0 $pkg"
    return shell(cmd).let { it.ok && !it.output.contains("Exception") }
}

/** Apps the user installed (not part of the firmware). */
suspend fun AdbSession.listUserPackages(): List<String> = shell("pm list packages -3").output.packages().sorted()

/** Opens an app on the TV: as a TV app first, then as a normal launcher app. Returns false if neither exists. */
suspend fun AdbSession.launchApp(pkg: String): Boolean {
    require(PACKAGE_NAME.matches(pkg)) { "bad package name" }
    for (category in listOf("android.intent.category.LEANBACK_LAUNCHER", "android.intent.category.LAUNCHER")) {
        val out = shell("monkey -p $pkg -c $category 1")
        if (out.ok && !out.output.contains("No activities found") && !out.output.contains("Error")) return true
    }
    return false
}
