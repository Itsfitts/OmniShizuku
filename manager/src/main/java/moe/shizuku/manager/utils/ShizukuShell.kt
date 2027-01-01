package moe.shizuku.manager.utils

import android.util.Log
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuPlusAPI

private const val TAG = "ShizukuShell"
private const val SHELL_COMMAND_TIMEOUT_SECONDS = 15L

data class ShellResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String
) {
    val isSuccess: Boolean get() = exitCode == 0
    val combinedOutput: String get() = stdout.ifBlank { stderr }
}

/**
 * Runs [cmd] as shell through ShizukuPlus-API and returns structured stdout/stderr/exitCode,
 * or null if Shizuku binder is down / timed out / refused.
 */
fun runShellResult(
    cmd: String,
    timeoutMs: Long = SHELL_COMMAND_TIMEOUT_SECONDS * 1000L
): ShellResult? {
    if (!Shizuku.pingBinder()) return null
    val effectiveTimeoutMs = timeoutMs.coerceAtLeast(1L)
    return try {
        val result = ShizukuPlusAPI.executeShell(arrayOf("sh", "-c", cmd), effectiveTimeoutMs)
        if (result.timedOut) {
            Log.w(TAG, "Timed out waiting for shell command: $cmd")
            null
        } else {
            ShellResult(exitCode = result.exitCode, stdout = result.output, stderr = result.error)
        }
    } catch (e: Throwable) {
        Log.w(TAG, "Shell command via Shizuku failed: $cmd", e)
        null
    }
}

/**
 * Runs [cmd] as shell through Shizuku and returns stdout on exit code 0, or null when it
 * failed (non-zero exit, server down, permission denied, or timed out).
 */
fun runShellCommand(cmd: String): String? {
    val result = runShellResult(cmd) ?: return null
    return if (result.isSuccess) {
        result.stdout
    } else {
        Log.w(TAG, "Shell command exited ${result.exitCode}: $cmd -> ${result.stderr}")
        null
    }
}

/**
 * Starts [cmd] as shell through Shizuku and hands the process back without waiting for it.
 *
 * The other one reads the output to the end, which is what almost every command here wants and
 * is exactly wrong for `logcat`: it never ends. The caller reads the stream itself and kills the
 * process when it has seen enough.
 *
 * Null when there is nothing to start it with - no server, or the call refused - so a caller can
 * say so rather than sitting in front of a stream that will never produce anything.
 */
fun newShellProcess(cmd: String): Process? {
    if (!Shizuku.pingBinder()) return null

    return try {
        Shizuku.newProcess(arrayOf("sh", "-c", cmd), null, null)
    } catch (e: Throwable) {
        Log.w(TAG, "Could not start a shell process via Shizuku: $cmd", e)
        null
    }
}
