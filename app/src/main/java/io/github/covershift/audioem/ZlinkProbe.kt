package io.github.covershift.audioem

// Fixed classifications only: never retain arbitrary package names or broadcast extras.
object ZlinkProbe {
    const val PACKAGE = "com.zjinnova.zlink"
    const val ACTION = "com.zjinnova.zlink"
    const val QF_MUSIC = "com.qf.action.BT.MUSIC.INFO"
    fun status(value: String?): String = when (value) {
        "CONNECTED", "DISCONNECT", "MAIN_AUDIO_START", "MAIN_AUDIO_STOP" -> value
        else -> "OTHER"
    }
    fun mode(value: String?): String = when (value) {
        "carplay_wired", "carplay_wireless" -> value
        null, "" -> "UNKNOWN"
        else -> "OTHER"
    }
}
