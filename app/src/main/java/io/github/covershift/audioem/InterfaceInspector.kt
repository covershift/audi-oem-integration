package io.github.covershift.audioem

import android.content.ComponentName
import android.content.Context
import android.content.pm.ComponentInfo
import android.content.pm.PackageManager
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.os.Build

/**
 * Local manifest inventory and media-session shape, not an IPC client.
 * Never binds, starts, sends to, queries a provider of, or invokes vendor services.
 * No APK extraction, private data, arbitrary extras or metadata values.
 */
object InterfaceInspector {
    private const val MAX_COMPONENTS = 64
    private val packages = listOf(ZlinkProbe.PACKAGE, "com.qf.framework")
    @Suppress("DEPRECATION")
    fun inspect(c: Context): String = buildString {
        appendLine("AUDI OEM / INTERFACES 0.1.4-dev")
        appendLine("SDK=" + Build.VERSION.SDK_INT + " | CAN=DISABLED")
        appendLine("LOCAL ONLY | no IPC calls to vendor services")
        val pm = c.packageManager
        fun granted(permission: String?) = permission.isNullOrEmpty() ||
            pm.checkPermission(permission, c.packageName) == PackageManager.PERMISSION_GRANTED
        fun enabled(info: ComponentInfo): Boolean {
            val app = info.applicationInfo
            val appState = pm.getApplicationEnabledSetting(info.packageName)
            val appEnabled = when (appState) {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> app.enabled
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                else -> false
            }
            val state = pm.getComponentEnabledSetting(ComponentName(info.packageName, info.name))
            return appEnabled && when (state) {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> info.enabled
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                else -> false
            }
        }
        for (pkg in packages) {
            appendLine()
            appendLine("PACKAGE: " + pkg)
            try {
                val p = pm.getPackageInfo(pkg, PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS or
                    PackageManager.GET_PROVIDERS or PackageManager.MATCH_DISABLED_COMPONENTS)
                appendLine("version=" + InterfaceRules.safeName(p.versionName))
                val services = p.services.orEmpty().sortedBy { it.name }
                val receivers = p.receivers.orEmpty().sortedBy { it.name }
                val providers = p.providers.orEmpty().sortedBy { it.name }
                appendLine("services=" + services.size + " receivers=" + receivers.size + " providers=" + providers.size)
                fun row(kind: String, item: ComponentInfo, permission: String?) {
                    val access = InterfaceRules.classify(enabled(item), item.exported, granted(permission))
                    appendLine(kind + " " + InterfaceRules.safeName(item.name) + " | " + access +
                        " | permission=" + InterfaceRules.safeName(permission))
                }
                services.take(MAX_COMPONENTS).forEach { row("S", it, it.permission) }
                receivers.take(MAX_COMPONENTS).forEach { row("R", it, it.permission) }
                providers.take(MAX_COMPONENTS).forEach { item ->
                    val access = InterfaceRules.classify(enabled(item), item.exported, granted(item.readPermission))
                    appendLine("P " + InterfaceRules.safeName(item.name) + " | " + access +
                        " | authority=" + InterfaceRules.safeName(item.authority) +
                        " | read=" + InterfaceRules.safeName(item.readPermission))
                }
                if (listOf(services.size,receivers.size,providers.size).any { it > MAX_COMPONENTS })
                    appendLine("TRUNCATED: max 64 components per type")
            } catch (_: PackageManager.NameNotFoundException) {
                appendLine("NOT_FOUND_OR_NOT_VISIBLE")
            } catch (_: SecurityException) {
                appendLine("ACCESS_DENIED")
            } catch (_: Exception) {
                appendLine("INSPECTION_ERROR")
            }
        }
        appendLine()
        appendLine("ZLINK MEDIA SESSION SHAPE")
        try {
            val manager = c.getSystemService(MediaSessionManager::class.java) ?: error("unavailable")
            val sessions = manager.getActiveSessions(ComponentName(c, MediaAccess::class.java))
                .filter { it.packageName == ZlinkProbe.PACKAGE }
            appendLine("sessions=" + sessions.size)
            sessions.take(8).forEachIndexed { index, session ->
                val playback = session.playbackState
                val metadata = session.metadata
                val known = listOf(
                    MediaMetadata.METADATA_KEY_TITLE to "TITLE",
                    MediaMetadata.METADATA_KEY_DISPLAY_TITLE to "DISPLAY_TITLE",
                    MediaMetadata.METADATA_KEY_ARTIST to "ARTIST",
                    MediaMetadata.METADATA_KEY_ALBUM_ARTIST to "ALBUM_ARTIST",
                    MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE to "DISPLAY_SUBTITLE",
                    MediaMetadata.METADATA_KEY_MEDIA_ID to "MEDIA_ID",
                    MediaMetadata.METADATA_KEY_DURATION to "DURATION"
                ).filter { metadata?.containsKey(it.first) == true }.map { it.second }
                appendLine("session=" + (index+1) + " playbackState=" + (playback?.state?.toString() ?: "NULL") +
                    " metadata=" + (if (metadata == null) "NULL" else "PRESENT") +
                    " keyCount=" + (metadata?.size() ?: 0) + " standardKeys=" + known.joinToString(","))
            }
        } catch (_: SecurityException) {
            appendLine("MEDIA_ACCESS_DENIED")
        } catch (_: Exception) {
            appendLine("MEDIA_INSPECTION_ERROR")
        }
        appendLine("CANDIDATE_ONLY does not prove callable IPC or metadata access.")
        appendLine("END | no private values, no CAN, no network")
    }
}
