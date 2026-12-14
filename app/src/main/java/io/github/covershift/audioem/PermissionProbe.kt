package io.github.covershift.audioem

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

/** Manifest-only probe. No bind/start, broadcast send, provider query, socket or vendor RPC. */
object PermissionProbe {
    const val PERMISSION = "zjinnova.android.permission.ZLINK_SERVICE"
    const val ACTION = "zjinnova.android.intent.action.ZLINK_SERVICE"
    private val candidates = listOf(
        ComponentName(ZlinkProbe.PACKAGE, "com.zjinnova.android.zlink.features.service.DaemonService"),
        ComponentName("com.qf.framework", "com.qf.framework.MainService"),
        ComponentName("com.qf.framework", "com.qf.framework.volume.MiscService")
    )

    @Suppress("DEPRECATION")
    fun summary(c: Context): String = buildString {
        val pm = c.packageManager
        appendLine("CAN: DESHABILITADO")
        try {
            val info = pm.getPermissionInfo(PERMISSION, 0)
            val granted = pm.checkPermission(PERMISSION,c.packageName) == PackageManager.PERMISSION_GRANTED
            appendLine("Permiso: " + PermissionRules.baseName(info.protectionLevel) + " / " + (if (granted) "CONCEDIDO" else "DENEGADO"))
            appendLine("Propietario correcto: " + (info.packageName == ZlinkProbe.PACKAGE))
        } catch (_: Exception) { appendLine("Permiso: NO VERIFICADO") }
        try {
            val s = pm.getServiceInfo(candidates.first(),0)
            appendLine("DaemonService: exported=" + s.exported + " / enabled=" + s.enabled)
        } catch (_: Exception) { appendLine("DaemonService: NO VERIFICADO") }
        appendLine("Binder: NO PROBADO EN VEHÍCULO")
        appendLine("Metadatos: PENDIENTES")
        appendLine("La prueba de banco es una compilación separada.")
    }

    @Suppress("DEPRECATION")
    fun inspect(c: Context): String = buildString {
        val pm = c.packageManager
        appendLine("ZLINK PERMISSION / 0.1.5-dev")
        appendLine("SDK=" + Build.VERSION.SDK_INT + " CAN=DISABLED")
        appendLine("LOCAL ONLY | NO SERVICE CALLS")
        appendLine()
        appendLine("ZLINK_SERVICE")
        try {
            val info = pm.getPermissionInfo(PERMISSION, 0)
            val level = info.protectionLevel
            val ownerMatches = info.packageName == ZlinkProbe.PACKAGE
            val granted = pm.checkPermission(PERMISSION, c.packageName) == PackageManager.PERMISSION_GRANTED
            appendLine("owner=" + InterfaceRules.safeName(info.packageName))
            appendLine("protection=" + PermissionRules.baseName(level))
            appendLine("flags=0x" + PermissionRules.flags(level).toUInt().toString(16))
            appendLine("granted=" + granted)
            appendLine("decision=" + PermissionRules.decision(ownerMatches, level, granted))
        } catch (_: PackageManager.NameNotFoundException) {
            appendLine("NOT_DECLARED_OR_NOT_VISIBLE")
        } catch (_: SecurityException) {
            appendLine("ACCESS_DENIED")
        } catch (_: Exception) {
            appendLine("PERMISSION_INSPECTION_ERROR")
        }
        appendLine()
        appendLine("SERVICE ACTION (manifest resolution only)")
        try {
            val matches = pm.queryIntentServices(Intent(ACTION).setPackage(ZlinkProbe.PACKAGE), 0)
            appendLine("matches=" + matches.size)
            matches.take(8).forEach {
                appendLine(InterfaceRules.safeName(it.serviceInfo?.name))
            }
        } catch (_: SecurityException) {
            appendLine("ACCESS_DENIED")
        } catch (_: Exception) {
            appendLine("RESOLUTION_ERROR")
        }
        for (component in candidates) {
            appendLine()
            appendLine(component.shortClassName.substringAfterLast('.'))
            try {
                val s = pm.getServiceInfo(component, PackageManager.MATCH_DISABLED_COMPONENTS)
                val appEnabled = when (pm.getApplicationEnabledSetting(s.packageName)) {
                    PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> s.applicationInfo.enabled
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                    else -> false
                }
                val enabled = appEnabled && when (pm.getComponentEnabledSetting(component)) {
                    PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> s.enabled
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                    else -> false
                }
                val granted = s.permission.isNullOrEmpty() ||
                    pm.checkPermission(s.permission, c.packageName) == PackageManager.PERMISSION_GRANTED
                appendLine("exported=" + s.exported + " enabled=" + enabled)
                appendLine("permission=" + InterfaceRules.safeName(s.permission))
                appendLine("permissionSatisfied=" + granted)
                appendLine("status=" + InterfaceRules.classify(enabled,s.exported,granted))
            } catch (_: PackageManager.NameNotFoundException) {
                appendLine("NOT_FOUND_OR_NOT_VISIBLE")
            } catch (_: SecurityException) {
                appendLine("ACCESS_DENIED")
            } catch (_: Exception) {
                appendLine("INSPECTION_ERROR")
            }
        }
        appendLine()
        appendLine("END | No bind, no commands, no metadata values.")
        appendLine("Permission grant / resolution does not prove callable IPC.")
    }
}
