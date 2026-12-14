package com.wanderstest3.pojarush.packs

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.util.zip.ZipInputStream

sealed class ImportResult {
    data class Ok(val name: String) : ImportResult()
    data class Rejected(val reason: String) : ImportResult()
}

/**
 * Imports resource packs picked with the system file picker
 * (ActivityResultContracts.OpenMultipleDocuments, mime "*/*").
 * Accepts .zip / .mcpack. A pack must contain pack.mcmeta (Java format).
 * .jar files are rejected: they're Java mods/loaders, which Horizon can't run.
 */
class PackImporter(private val context: Context, private val packsDir: File) {

    fun import(uri: Uri): ImportResult {
        val name = displayName(uri) ?: return ImportResult.Rejected("Couldn't read the file name.")
        val ext = name.substringAfterLast('.', "").lowercase()

        if (ext == "jar") return ImportResult.Rejected(
            "$name is a Java mod/loader (.jar). Horizon is a Rust rewrite with no JVM, so Fabric/Forge mods can't load.")
        if (ext != "zip" && ext != "mcpack") return ImportResult.Rejected("Unsupported file type: .$ext (use .zip).")

        if (!hasPackMeta(uri)) return ImportResult.Rejected("$name has no pack.mcmeta at its root, so it isn't a Java resource pack.")

        packsDir.mkdirs()
        val safe = name.replace(Regex("[^A-Za-z0-9._ -]"), "_").removeSuffix(".mcpack").removeSuffix(".zip") + ".zip"
        val dest = uniqueFile(packsDir, safe)
        context.contentResolver.openInputStream(uri)?.use { i -> dest.outputStream().use { o -> i.copyTo(o) } }
            ?: return ImportResult.Rejected("Couldn't open $name.")
        return ImportResult.Ok(dest.name)
    }

    fun list(): List<File> = packsDir.listFiles { f -> f.extension == "zip" }?.sortedBy { it.name } ?: emptyList()

    fun delete(file: File) = file.takeIf { it.parentFile == packsDir }?.delete() ?: false

    private fun hasPackMeta(uri: Uri): Boolean = runCatching {
        context.contentResolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(raw.buffered()).use { zip ->
                generateSequence { zip.nextEntry }.take(5000).any { it.name == "pack.mcmeta" }
            }
        } ?: false
    }.getOrDefault(false)

    private fun displayName(uri: Uri): String? =
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && i >= 0) c.getString(i) else null
        }

    private fun uniqueFile(dir: File, name: String): File {
        var f = File(dir, name); var n = 1
        while (f.exists()) { f = File(dir, name.removeSuffix(".zip") + " ($n).zip"); n++ }
        return f
    }
}
