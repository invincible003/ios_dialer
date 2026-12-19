package com.invincible.liquidphone.util

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

data class RootGrantResult(
    val rootGranted: Boolean,
    val grantedPermissions: List<String> = emptyList(),
    val failedPermissions: List<String> = emptyList(),
    val specialGranted: Boolean = false,
    val roleGranted: Boolean = false,
    val error: String? = null
)

object RootHelper {

    val REQUIRED_RUNTIME_PERMISSIONS: List<String> = listOf(
        Manifest.permission.CALL_PHONE,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.ANSWER_PHONE_CALLS,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.WRITE_CONTACTS,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.WRITE_CALL_LOG,
        Manifest.permission.BLUETOOTH_CONNECT,
        Manifest.permission.POST_NOTIFICATIONS
    )

    private val APPOPS_PERMISSIONS: List<String> = buildList {
        add("SYSTEM_ALERT_WINDOW")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            add("USE_FULL_SCREEN_INTENT")
        }
    }

    fun areRuntimePermissionsGranted(context: Context): Boolean {
        return REQUIRED_RUNTIME_PERMISSIONS.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun missingRuntimePermissions(context: Context): List<String> {
        return REQUIRED_RUNTIME_PERMISSIONS.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Executes shell commands inside a global mount namespace (`su --mount-master` / `su -mm`),
     * falling back to plain `su` if the root manager does not accept those flags.
     */
    fun runGlobalMountRoot(commands: List<String>, timeoutSeconds: Long = 20L): Pair<Int, String> {
        val candidates = listOf(
            arrayOf("su", "-mm"),
            arrayOf("su", "--mount-master"),
            arrayOf("su")
        )
        var lastError = "Root binary not available"
        for (argv in candidates) {
            val attempt = runCatching {
                val proc = ProcessBuilder(*argv)
                    .redirectErrorStream(true)
                    .start()

                val outputBuilder = StringBuilder()
                val readerThread = Thread {
                    runCatching {
                        BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
                            var line: String?
                            while (reader.readLine().also { line = it } != null) {
                                outputBuilder.append(line).append('\n')
                            }
                        }
                    }
                }.apply { isDaemon = true; start() }

                proc.outputStream.bufferedWriter().use { writer ->
                    commands.forEach { cmd ->
                        writer.write(cmd)
                        writer.newLine()
                    }
                    writer.write("exit")
                    writer.newLine()
                    writer.flush()
                }

                val finished = proc.waitFor(timeoutSeconds, TimeUnit.SECONDS)
                if (!finished) {
                    proc.destroyForcibly()
                    return@runCatching -2 to "Root request timed out"
                }
                readerThread.join(1500L)
                proc.exitValue() to outputBuilder.toString().trim()
            }.getOrElse { ex ->
                lastError = ex.message ?: "Failed to invoke su"
                null
            }

            if (attempt != null) {
                val (code, out) = attempt
                // If flag unsupported by this su binary, try the next candidate
                val unknownFlag = out.contains("invalid option", ignoreCase = true) ||
                    out.contains("unrecognized option", ignoreCase = true) ||
                    out.contains("unknown option", ignoreCase = true)
                if (!unknownFlag) {
                    return code to out
                }
                lastError = out
            }
        }
        return -1 to lastError
    }

    fun requestRootAndGrantAll(context: Context): RootGrantResult {
        val (idCode, idOut) = runGlobalMountRoot(listOf("id"), timeoutSeconds = 25L)
        if (idCode != 0 || !idOut.contains("uid=0")) {
            return RootGrantResult(
                rootGranted = false,
                error = idOut.ifBlank { "Root access denied" }
            )
        }

        val pkg = context.packageName
        val cachedWallpaper = File(context.filesDir, "cached_wallpaper.img")
        val grantCmds = buildList {
            REQUIRED_RUNTIME_PERMISSIONS.forEach { perm ->
                add("pm grant $pkg $perm")
            }
            APPOPS_PERMISSIONS.forEach { op ->
                add("appops set $pkg $op allow")
            }
            add("cmd role add-role-holder --user 0 android.app.role.DIALER $pkg")
            add("cp /data/system/users/0/wallpaper '${cachedWallpaper.absolutePath}' 2>/dev/null && chmod 644 '${cachedWallpaper.absolutePath}' 2>/dev/null || true")
        }

        runGlobalMountRoot(grantCmds, timeoutSeconds = 20L)

        val granted = mutableListOf<String>()
        val failed = mutableListOf<String>()
        REQUIRED_RUNTIME_PERMISSIONS.forEach { perm ->
            if (ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED) {
                granted += perm
            } else {
                failed += perm
            }
        }

        val roleManager = context.getSystemService(RoleManager::class.java)
        val roleHeld = roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true

        return RootGrantResult(
            rootGranted = true,
            grantedPermissions = granted,
            failedPermissions = failed,
            specialGranted = true,
            roleGranted = roleHeld
        )
    }

    fun copyWallpaperToCacheWithRoot(targetFile: File): Boolean {
        val cmd = "cp /data/system/users/0/wallpaper '${targetFile.absolutePath}' && chmod 644 '${targetFile.absolutePath}'"
        val (code, _) = runGlobalMountRoot(listOf(cmd), timeoutSeconds = 10L)
        return code == 0 && targetFile.exists() && targetFile.length() > 0L
    }
}
