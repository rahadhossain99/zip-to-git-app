package com.zip2git.app.data

import android.content.ContentResolver
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

object ZipProcessor {

    suspend fun extractZip(
        resolver: ContentResolver,
        uri: Uri,
        stripSingleRoot: Boolean
    ): List<ZipEntryItem> = withContext(Dispatchers.IO) {
        val rawItems = mutableListOf<ZipEntryItem>()
        resolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zis ->
                val buffer = ByteArray(8192)
                var entry = zis.nextEntry
                while (entry != null) {
                    val cleanName = entry.name.trimStart('/')
                    if (!entry.isDirectory &&
                        cleanName.isNotEmpty() &&
                        !cleanName.startsWith("__MACOSX/") &&
                        !cleanName.endsWith(".DS_Store")
                    ) {
                        val baos = ByteArrayOutputStream()
                        var len: Int
                        while (zis.read(buffer).also { len = it } > 0) {
                            baos.write(buffer, 0, len)
                        }
                        val bytes = baos.toByteArray()
                        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        rawItems.add(
                            ZipEntryItem(
                                origPath = cleanName,
                                path = cleanName,
                                sizeBytes = bytes.size.toLong(),
                                base64Content = b64,
                                included = true
                            )
                        )
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        applyRootStripping(rawItems, stripSingleRoot)
    }


    suspend fun readSingleFile(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String,
        targetFolder: String = ""
    ): ZipEntryItem = withContext(Dispatchers.IO) {
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val cleanFolder = targetFolder.trim().trim('/')
        val fullPath = if (cleanFolder.isNotEmpty()) "$cleanFolder/$fileName" else fileName
        ZipEntryItem(
            origPath = fullPath,
            path = fullPath,
            sizeBytes = bytes.size.toLong(),
            base64Content = b64,
            included = true
        )
    }

    fun applyRootStripping(items: List<ZipEntryItem>, stripRoot: Boolean): List<ZipEntryItem> {
        if (!stripRoot || items.isEmpty()) {
            return items.map { it.copy(path = it.origPath) }
        }
        val allHaveSlash = items.all { it.origPath.contains('/') }
        val firstSegs = items.map { it.origPath.substringBefore('/') }
        val commonPrefix = if (allHaveSlash && firstSegs.distinct().size == 1) {
            firstSegs.first() + "/"
        } else {
            ""
        }
        return items.map { item ->
            val newPath = if (commonPrefix.isNotEmpty() && item.origPath.startsWith(commonPrefix)) {
                item.origPath.removePrefix(commonPrefix)
            } else {
                item.origPath
            }
            item.copy(path = newPath)
        }
    }

    fun generateAutoReadme(
        repoName: String,
        owner: String,
        branch: String,
        zipName: String,
        files: List<ZipEntryItem>
    ): String {
        val included = files.filter { it.included }
        val totalBytes = included.sumOf { it.sizeBytes }
        val hasAssets = included.any { it.path.startsWith("assets/") }
        val cdnSuffix = if (hasAssets) "assets/" else ""

        val sb = StringBuilder()
        sb.appendLine("# $repoName")
        sb.appendLine()
        sb.appendLine("> **Zip2Git** অ্যান্ড্রয়েড অ্যাপের মাধ্যমে `${zipName.ifEmpty { "archive.zip" }}` থেকে স্বয়ংক্রিয়ভাবে আপলোড করা হয়েছে।")
        sb.appendLine()
        sb.appendLine("## প্রজেক্ট সারসংক্ষেপ")
        sb.appendLine("- **মোট ফাইল:** ${included.size}টি (${formatBytes(totalBytes)})")
        sb.appendLine("- **ব্রাঞ্চ:** `$branch`")
        sb.appendLine("- **jsDelivr CDN লিংক:** `https://cdn.jsdelivr.net/gh/$owner/$repoName@$branch/$cdnSuffix`")
        sb.appendLine()
        sb.appendLine("## ফাইল তালিকা")
        included.take(80).forEach { f ->
            sb.appendLine("- `${f.path}` (${formatBytes(f.sizeBytes)})")
        }
        if (included.size > 80) {
            sb.appendLine("- ...এবং আরও ${included.size - 80}টি ফাইল")
        }
        return sb.toString()
    }

    fun formatBytes(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024.0)
        else -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
    }

    fun parseRepoUrl(raw: String): RepoRef? {
        val clean = raw.trim().removeSuffix(".git").trimEnd('/')
        if (clean.isEmpty()) return null
        val regex = Regex("github\\.com/([^/\s\]+)/([^/\\s]+)", RegexOption.IGNORE_CASE)
        val m = regex.find(clean)
        if (m != null) return RepoRef(m.groupValues[1], m.groupValues[2])
        val parts = clean.split('/').filter { it.isNotBlank() }
        return if (parts.size == 2) RepoRef(parts[0], parts[1]) else null
    }
}
