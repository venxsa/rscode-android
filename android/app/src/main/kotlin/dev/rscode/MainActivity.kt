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
        val libs = File(filesDir, "nodelibs")
        unpack("app.zip", root)
        unpack("nodelibs.zip", libs)
        Os.setenv("RSCODE_NODE", File(applicationInfo.nativeLibraryDir, "libnode.so").path, true)
        Os.setenv("LD_LIBRARY_PATH", libs.path, true)
        Os.setenv("RSCODE_CURL", File(applicationInfo.nativeLibraryDir, "libcurl_exe.so").path, true)
        Os.setenv("CURL_CA_BUNDLE", File(libs, "cert.pem").path, true)
        Os.setenv("SSL_CERT_FILE", File(libs, "cert.pem").path, true)
        defaults()
        Os.setenv("NODE_OPTIONS", "--require=" + File(root, "native-stub.cjs").path, true)
        Os.setenv("HOME", filesDir.path, true)
        Os.setenv("TMPDIR", cacheDir.path, true)
        Os.setenv("SHELL", "/system/bin/sh", true)
        Os.setenv("VSCODE_SRC", root.path, true)
        Os.setenv("RUST_BACKTRACE", "1", true)
        val log = File(filesDir, "stderr.log")
        val crash = if (log.exists()) log.readText().takeIf { "panicked" in it }?.takeLast(4000) else null
        Os.dup2(FileOutputStream(log).fd, 2)
        super.onCreate(savedInstanceState)
        val content = findViewById<android.view.View>(android.R.id.content)
        content.setOnApplyWindowInsetsListener { view, insets ->
            val bars = insets.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            android.view.WindowInsets.CONSUMED
        }
        content.requestApplyInsets()
        if (crash != null) AlertDialog.Builder(this).setTitle("Last crash").setMessage(crash).setPositiveButton("OK", null).show()
        if (!Environment.isExternalStorageManager()) {
            startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName")))
        }
    }

    private fun defaults() {
        val settings = File(filesDir, ".rscode/User/settings.json")
        if (File(filesDir, ".rscode/defaults2").exists()) return
        File(filesDir, ".rscode").mkdirs()
        File(filesDir, ".rscode/defaults2").writeText("1")
        settings.parentFile?.mkdirs()
        settings.writeText(
            """{
  "window.menuBarVisibility": "compact",
  "window.commandCenter": false,
  "workbench.layoutControl.enabled": false,
  "workbench.tips.enabled": false,
  "editor.minimap.enabled": false,
  "editor.wordWrap": "on",
  "editor.fontSize": 15,
  "editor.scrollbar.verticalScrollbarSize": 16,
  "editor.scrollbar.horizontalScrollbarSize": 16,
  "breadcrumbs.enabled": false,
  "explorer.compactFolders": false,
  "files.autoSave": "afterDelay",
  "extensions.autoUpdate": false
}"""
        )
    }

    private fun unpack(asset: String, root: File) {
        val stamp = File(filesDir, "$asset.stamp")
        val version = packageManager.getPackageInfo(packageName, 0).lastUpdateTime.toString()
        if (stamp.exists() && stamp.readText() == version) return
        root.deleteRecursively()
        ZipInputStream(assets.open(asset)).use { zip ->
            generateSequence { zip.nextEntry }.filterNot { it.isDirectory }.forEach { entry ->
                val file = File(root, entry.name)
                require(file.canonicalPath.startsWith(root.canonicalPath + "/"))
                file.parentFile?.mkdirs()
                file.outputStream().use { zip.copyTo(it) }
                if (entry.name.startsWith("bin/")) file.setExecutable(true)
            }
        }
        File(root, "links.tsv").takeIf { it.exists() }?.forEachLine { line ->
            val (path, target) = line.split('\t', limit = 2)
            val link = File(root, path)
            link.parentFile?.mkdirs()
            Os.symlink(target, link.path)
        }
        stamp.writeText(version)
    }
}
