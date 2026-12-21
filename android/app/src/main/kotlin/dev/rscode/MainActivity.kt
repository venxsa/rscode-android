package dev.rscode

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.system.Os
import java.io.File
import org.json.JSONObject
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

class MainActivity : org.holool.gpui.GpuiActivity() {
    override fun nativeLibraryName() = "rscode"

    override fun onCreate(savedInstanceState: Bundle?) {
        val root = File(filesDir, "resources/app")
        val libs = File(filesDir, "nodelibs")
        unpack("app.zip", root)
        unpack("nodelibs.zip", libs)
        unpack("rootfs.zip", File(filesDir, "rootfs"))
        Os.setenv("RSCODE_NODE", File(applicationInfo.nativeLibraryDir, "libnode.so").path, true)
        Os.setenv("LD_LIBRARY_PATH", libs.path, true)
        Os.setenv("RSCODE_PROOT", File(applicationInfo.nativeLibraryDir, "libproot.so").path, true)
        Os.setenv("PROOT_LOADER", File(applicationInfo.nativeLibraryDir, "libproot_loader.so").path, true)
        Os.setenv("RSCODE_ROOTFS", File(filesDir, "rootfs").path, true)
        Os.setenv("RSCODE_CURL", File(applicationInfo.nativeLibraryDir, "libcurl_exe.so").path, true)
        Os.setenv("CURL_CA_BUNDLE", File(libs, "cert.pem").path, true)
        Os.setenv("SSL_CERT_FILE", File(libs, "cert.pem").path, true)
        defaults()
        File(filesDir, "projects").mkdirs()
        bootstrapRootfs()
        intent?.getStringExtra("args")?.let { Os.setenv("RSCODE_ARGS", it, true) }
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
            val bars = insets.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout() or android.view.WindowInsets.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            android.view.WindowInsets.CONSUMED
        }
        content.requestApplyInsets()
        if (crash != null) AlertDialog.Builder(this).setTitle("Last crash").setMessage(crash).setPositiveButton("OK", null).show()
        if (!Environment.isExternalStorageManager()) {
            startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName")))
        }
    }

    private fun bootstrapRootfs() {
        val stamp = File(filesDir, "rootfs/var/lib/rscode-setup")
        if (stamp.exists()) return
        Thread {
            val lib = applicationInfo.nativeLibraryDir
            val command = listOf("$lib/libproot.so", "--link2symlink", "-0", "-r", File(filesDir, "rootfs").path, "-b", "/dev", "-b", "/proc", "-w", "/root", "/usr/bin/env", "-u", "LD_LIBRARY_PATH", "PATH=/usr/sbin:/usr/bin:/sbin:/bin", "/sbin/apk", "add", "--no-cache", "bash", "git", "openssh-client", "curl", "nano", "less", "ncurses")
            val builder = ProcessBuilder(command).redirectErrorStream(true)
            builder.environment()["PROOT_LOADER"] = "$lib/libproot_loader.so"
            builder.environment()["PROOT_TMP_DIR"] = cacheDir.path
            builder.environment()["PROOT_NO_SECCOMP"] = "1"
            val log = File(filesDir, "rootfs-setup.log")
            builder.redirectOutput(log)
            val ok = runCatching { builder.start().waitFor() == 0 }.getOrDefault(false)
            if (ok) {
                stamp.parentFile?.mkdirs()
                stamp.writeText("1")
            }
        }.start()
    }

    private fun defaults() {
        val marker = File(filesDir, ".rscode/defaults8")
        if (marker.exists()) return
        val settings = File(filesDir, ".rscode/User/settings.json")
        settings.parentFile?.mkdirs()
        val wanted = JSONObject(
            """{
  "workbench.tips.enabled": false,
  "editor.minimap.enabled": false,
  "editor.wordWrap": "on",
  "editor.fontSize": 15,
  "editor.scrollbar.verticalScrollbarSize": 16,
  "editor.scrollbar.horizontalScrollbarSize": 16,
  "breadcrumbs.enabled": false,
  "explorer.compactFolders": false,
  "files.autoSave": "afterDelay",
  "extensions.autoUpdate": false,
  "editor.quickSuggestions": {"other": "on", "comments": "off", "strings": "on"},
  "editor.quickSuggestionsDelay": 10,
  "editor.suggestOnTriggerCharacters": true,
  "editor.wordBasedSuggestions": "allDocuments",
  "editor.acceptSuggestionOnCommitCharacter": true,
  "editor.parameterHints.enabled": true,
  "editor.inlineSuggest.enabled": true,
  "git.path": "${applicationInfo.nativeLibraryDir}/libgit_proxy.so",
  "git.enabled": true,
  "terminal.integrated.fontSize": 14,
  "workbench.layoutControl.enabled": false,
  "workbench.navigationControl.enabled": false,
  "workbench.startupEditor": "newUntitledFile",
  "workbench.tree.indent": 14,
  "workbench.editor.tabActionLocation": "right",
  "editor.lineHeight": 26,
  "editor.glyphMargin": false,
  "editor.folding": false,
  "editor.lineDecorationsWidth": 4,
  "editor.cursorWidth": 3,
  "editor.padding.top": 8,
  "editor.smoothScrolling": false,
  "workbench.list.smoothScrolling": false,
  "terminal.integrated.smoothScrolling": false,
  "workbench.reduceMotion": "on",
  "editor.bracketPairColorization.enabled": false,
  "editor.guides.indentation": false,
  "editor.guides.bracketPairs": false,
  "editor.occurrencesHighlight": "off",
  "editor.selectionHighlight": false,
  "editor.hover.delay": 600,
  "editor.codeLens": false,
  "editor.colorDecorators": false,
  "editor.inlayHints.enabled": "off",
  "editor.stickyScroll.enabled": false,
  "files.watcherExclude": {"**/node_modules/**": true, "**/.git/objects/**": true, "**/.git/subtree-cache/**": true},
  "search.followSymlinks": false,
  "telemetry.telemetryLevel": "off",
  "update.mode": "none",
  "extensions.autoCheckUpdates": false,
  "workbench.enableExperiments": false,
  "editor.renderWhitespace": "none",
  "editor.tabSize": 2,
  "editor.scrollBeyondLastLine": false,
  "workbench.editor.showTabs": "multiple"
}"""
        )
        val forced = listOf("editor.smoothScrolling")
        val current = runCatching { JSONObject(settings.readText()) }.getOrNull() ?: if (settings.exists()) return else JSONObject()
        wanted.keys().asSequence().toList().forEach { key -> if (!current.has(key) || key in forced) current.put(key, wanted.get(key)) }
        settings.writeText(current.toString(2))
        marker.writeText("1")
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
                if (entry.name.startsWith("bin/") || asset == "rootfs.zip") file.setExecutable(true)
            }
        }
        File(root, "links.tsv").takeIf { it.exists() }?.forEachLine { line ->
            val (path, target) = line.split('\t', limit = 2)
            val link = File(root, path)
            link.parentFile?.mkdirs()
            Os.symlink(target, link.path)
        }
        if (asset == "rootfs.zip") listOf("dev", "proc", "sys", "tmp", "root", "storage").forEach { File(root, it).mkdirs() }
        stamp.writeText(version)
    }
}
