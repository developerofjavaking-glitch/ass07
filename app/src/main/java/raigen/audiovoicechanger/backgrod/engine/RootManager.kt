package raigen.audiovoicechanger.backgrod.engine

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import raigen.audiovoicechanger.backgrod.model.RootStatus

class RootManager(private val context: Context) {

    private val _status = MutableStateFlow(RootStatus())
    val status: StateFlow<RootStatus> = _status.asStateFlow()

    data class ExecResult(val ok: Boolean, val output: String, val exitCode: Int)

    private fun findSuBinary(): String? {
        val candidates = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "su"
        )
        for (path in candidates) {
            if (path == "su") return path
            if (File(path).exists()) return path
        }
        return "su"
    }

    fun detectRootManager(): String {
        val pm = context.packageManager
        val managers = listOf(
            "me.weishu.kernelsu" to "KernelSU",
            "com.topjohnwu.magisk" to "Magisk",
            "me.bmax.apatch" to "APatch"
        )
        for ((pkg, name) in managers) {
            val installed = runCatching { pm.getPackageInfo(pkg, 0); true }.getOrDefault(false)
            if (installed) return name
        }
        return "Superuser / su"
    }

    fun execSu(cmd: String): ExecResult {
        val su = findSuBinary() ?: return ExecResult(false, "su binary not found", -1)
        return runCatching {
            val proc = ProcessBuilder(su, "-c", cmd)
                .redirectErrorStream(true)
                .start()
            val out = proc.inputStream.bufferedReader().readText().trim()
            val code = proc.waitFor()
            ExecResult(code == 0, out, code)
        }.getOrElse { err ->
            ExecResult(false, err.localizedMessage ?: "su invocation failed", -1)
        }
    }

    suspend fun checkRootStatus(): RootStatus = withContext(Dispatchers.IO) {
        val mgr = detectRootManager()
        val idRes = execSu(
            "id -u; " +
                "[ -f /data/adb/modules/audixff/module.prop ] && echo MODULE_OK; " +
                "[ -f /data/adb/modules_update/audixff/module.prop ] && echo MODULE_OK; " +
                "[ -f /data/adb/modules/audixff/remove ] && echo MODULE_REMOVE"
        )
        val lines = idRes.output.lines().map { it.trim() }
        val uid = lines.firstOrNull()?.toIntOrNull() ?: -1
        val suOk = idRes.ok && uid == 0
        val moduleOk = lines.any { it == "MODULE_OK" }
        val removePending = lines.any { it == "MODULE_REMOVE" }

        val detail = when {
            !suOk -> "Root access denied or device not rooted ($mgr). Grant root in Magisk / KernelSU."
            moduleOk && removePending -> "Root active (UID 0 via $mgr) — module scheduled for removal on reboot."
            moduleOk -> "Root active (UID 0 via $mgr) — AudixFF priv-app module installed."
            else -> "Root active (UID 0 via $mgr) — tap Install Module for priv-app audio routing."
        }

        val st = RootStatus(
            suAvailable = suOk,
            suPath = if (suOk) (findSuBinary() ?: "su") else "",
            managerName = mgr,
            uid = uid,
            moduleInstalled = moduleOk,
            moduleRemovePending = removePending,
            daemonRunning = suOk,
            statusDetail = detail
        )
        _status.value = st
        st
    }

    suspend fun installPrivModule(): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val zipFile = buildModuleZip()
        val cmd = """
            mkdir -p /data/adb/modules_update/audixff/system/priv-app/AudixFF &&
            mkdir -p /data/adb/modules_update/audixff/system/etc/permissions &&
            cp '${zipFile.absolutePath}' /data/local/tmp/audixff_mod.zip &&
            rm -rf /data/adb/modules/audixff/remove &&
            unzip -o /data/local/tmp/audixff_mod.zip -d /data/adb/modules_update/audixff/ &&
            chmod -R 0755 /data/adb/modules_update/audixff &&
            echo MODULE_INSTALLED
        """.trimIndent()
        val res = execSu(cmd)
        checkRootStatus()
        val ok = res.ok && res.output.contains("MODULE_INSTALLED")
        val msg = if (ok) {
            "AudixFF Magisk/KernelSU module staged! Reboot device to activate priv-app routing."
        } else {
            "Module install requires root shell + unzip: ${res.output.ifBlank { "Permission denied" }}"
        }
        ok to msg
    }

    suspend fun removePrivModule(): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val res = execSu(
            "touch /data/adb/modules/audixff/remove 2>/dev/null; " +
                "rm -rf /data/adb/modules_update/audixff 2>/dev/null; echo REMOVED"
        )
        checkRootStatus()
        val ok = res.ok
        val msg = if (ok) {
            "Module marked for removal. Reboot device to complete uninstall."
        } else {
            "Failed to remove module: ${res.output}"
        }
        ok to msg
    }

    fun buildModuleZip(): File {
        val outFile = File(context.cacheDir, "audixff_magisk_module.zip")
        val pkg = context.packageName
        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            fun addText(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            addText(
                "module.prop",
                """
                id=audixff
                name=RAIGEN AudixFF Audio Bridge
                version=v2.1
                versionCode=210
                author=RAIGEN Studio
                description=Grants MODIFY_AUDIO_ROUTING priv-app whitelist for RAIGEN AudixFF ($pkg).
                """.trimIndent() + "\n"
            )
            addText(
                "system/etc/permissions/privapp-permissions-$pkg.xml",
                """
                <?xml version="1.0" encoding="utf-8"?>
                <permissions>
                    <privapp-permissions package="$pkg">
                        <permission name="android.permission.MODIFY_AUDIO_ROUTING" />
                        <permission name="android.permission.CAPTURE_AUDIO_OUTPUT" />
                    </privapp-permissions>
                </permissions>
                """.trimIndent() + "\n"
            )
            addText(
                "customize.sh",
                """
                ui_print "****************************************"
                ui_print "  RAIGEN AudixFF Priv-App Audio Bridge  "
                ui_print "****************************************"
                set_perm_recursive ${'$'}MODPATH 0 0 0755 0644
                """.trimIndent() + "\n"
            )
        }
        return outFile
    }
}
