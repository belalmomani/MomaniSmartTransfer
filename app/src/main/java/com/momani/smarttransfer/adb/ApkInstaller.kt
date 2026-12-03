package com.momani.smarttransfer.adb

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

/** Files ready to install on the TV, with what the user needs to see before agreeing. */
class ApkPackage(
    val files: List<File>,
    val label: String,
    val packageName: String,
    val version: String,
    val sizeBytes: Long,
    private val dir: File,
) {
    fun cleanup() { dir.deleteRecursively() }
}

/** Turns what the user picked (an APK, split APKs, or an .apks/.xapk/.apkm bundle) into a list of APK files. */
class ApkInstaller(private val context: Context) {

    suspend fun prepare(uris: List<Uri>): Result<ApkPackage> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "install").apply { deleteRecursively(); mkdirs() }
            val copied = uris.mapIndexed { i, uri ->
                File(dir, "in$i.bin").also { f ->
                    val input = context.contentResolver.openInputStream(uri) ?: error("Couldn't read this file.")
                    input.use { src -> f.outputStream().use { dst -> src.copyTo(dst) } }
                }
            }
            val apks = mutableListOf<File>()
            for (f in copied) {
                val names = ZipFile(f).use { z -> z.entries().asSequence().map { it.name }.toList() }
                if ("AndroidManifest.xml" in names) {
                    apks += f
                } else {
                    val all = names.filter { it.endsWith(".apk", ignoreCase = true) }
                    val wanted = all.filter { it.startsWith("splits/") }.ifEmpty { all.filterNot { it.startsWith("standalones/") } }
                    require(wanted.isNotEmpty()) { "There is no APK inside this file." }
                    ZipFile(f).use { z ->
                        wanted.forEach { entry ->
                            val out = File(dir, "part${apks.size}.apk")
                            z.getInputStream(z.getEntry(entry)).use { src -> out.outputStream().use { dst -> src.copyTo(dst) } }
                            apks += out
                        }
                    }
                }
            }
            describe(apks, dir)
        }
    }

    @Suppress("DEPRECATION")
    private fun describe(apks: List<File>, dir: File): ApkPackage {
        val pm = context.packageManager
        val info = apks.firstNotNullOfOrNull { pm.getPackageArchiveInfo(it.path, 0)?.also { pi ->
            pi.applicationInfo?.let { ai -> ai.sourceDir = apks.first().path; ai.publicSourceDir = apks.first().path }
        } } ?: error("This doesn't look like an Android app.")
        val label = info.applicationInfo?.loadLabel(pm)?.toString().orEmpty().ifBlank { info.packageName }
        return ApkPackage(apks, label, info.packageName, info.versionName.orEmpty(), apks.sumOf { it.length() }, dir)
    }
}
