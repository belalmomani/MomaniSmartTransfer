package com.momani.smarttransfer.adb

/** Android key codes the remote sends with `input keyevent`. */
enum class RemoteKey(val code: Int) {
    UP(19), DOWN(20), LEFT(21), RIGHT(22), OK(23),
    BACK(4), HOME(3), MENU(82), PLAY_PAUSE(85),
    VOLUME_UP(24), VOLUME_DOWN(25), MUTE(164), POWER(26),
}

suspend fun AdbSession.press(key: RemoteKey): Boolean = shell("input keyevent ${key.code}").ok

/** `input text` only types plain ASCII; the Arabic-capable helper is planned for step 3 of the roadmap. */
fun typeable(text: String): Boolean = text.isNotEmpty() && text.length <= 200 && text.all { it in ' '..'~' } && '%' !in text

suspend fun AdbSession.type(text: String): Boolean =
    typeable(text) && shell("input text " + shellQuote(text.replace(" ", "%s"))).ok
