package dev.rscode

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.system.Os
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

class MainActivity : org.holool.gpui.GpuiActivity() {
    override fun nativeLibraryName() = "rscode"

    override fun onCreate(savedInstanceState: Bundle?) {
        val root = File(filesDir, "resources/app")
        unpack(root)
        Os.setenv("HOME", filesDir.path, true)
        Os.setenv("TMPDIR", cacheDir.path, true)
        Os.setenv("SHELL", "/system/bin/sh", true)
        Os.setenv("VSCODE_SRC", root.path, true)
        Os.setenv("RUST_BACKTRACE", "1", true)
        val log = File(filesDir, "stderr.log")
        val crash = if (log.exists()) log.readText().takeIf { "panicked" in it }?.takeLast(4000) else null
        Os.dup2(FileOutputStream(log).fd, 2)
        super.onCreate(savedInstanceState)
        if (crash != null) AlertDialog.Builder(this).setTitle("Last crash").setMessage(crash).setPositiveButton("OK", null).show()
        if (!Environment.isExternalStorageManager()) {
            startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName")))
        }
    }

    private fun unpack(root: File) {
        val stamp = File(filesDir, "stamp")
        val version = packageManager.getPackageInfo(packageName, 0).lastUpdateTime.toString()
        if (stamp.exists() && stamp.readText() == version) return
        root.deleteRecursively()
        ZipInputStream(assets.open("app.zip")).use { zip ->
            generateSequence { zip.nextEntry }.filterNot { it.isDirectory }.forEach { entry ->
                val file = File(root, entry.name)
                require(file.canonicalPath.startsWith(root.canonicalPath + "/"))
                file.parentFile?.mkdirs()
                file.outputStream().use { zip.copyTo(it) }
            }
        }
        stamp.writeText(version)
    }
}
