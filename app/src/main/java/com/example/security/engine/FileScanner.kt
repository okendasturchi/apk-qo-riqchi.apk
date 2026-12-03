package com.example.security.engine

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import com.example.security.model.FolderApkEntry
import java.io.File

class FileScanner(private val context: Context) {

  fun hasAllFilesAccess(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      Environment.isExternalStorageManager()
    } else {
      true
    }
  }

  fun scanTelegramAndDownloadApks(): List<FolderApkEntry> {
    if (!hasAllFilesAccess()) return emptyList()
    val root = runCatching { Environment.getExternalStorageDirectory() }.getOrNull() ?: return emptyList()
    if (!root.exists()) return emptyList()

    val candidateDirs =
      listOf(
        File(root, "Download"),
        File(root, "Downloads"),
        File(root, "Telegram/Telegram Documents"),
        File(root, "Telegram/Telegram Files"),
        File(root, "Android/media/org.telegram.messenger/Telegram/Telegram Documents"),
        File(root, "Android/media/org.telegram.messenger.web/Telegram/Telegram Documents"),
        File(root, "WhatsApp/Media/WhatsApp Documents"),
        File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Documents")
      )

    val found = mutableListOf<FolderApkEntry>()
    val seenPaths = mutableSetOf<String>()

    candidateDirs.forEach { dir ->
      if (dir.exists() && dir.isDirectory) {
        collectApksBounded(dir, depth = 0, maxDepth = 2, out = found, seen = seenPaths)
      }
    }

    return found.sortedByDescending { it.lastModifiedMillis }
  }

  private fun collectApksBounded(
    dir: File,
    depth: Int,
    maxDepth: Int,
    out: MutableList<FolderApkEntry>,
    seen: MutableSet<String>
  ) {
    val files = runCatching { dir.listFiles() }.getOrNull() ?: return
    for (file in files) {
      if (file.isFile && file.name.endsWith(".apk", ignoreCase = true)) {
        val canonical = runCatching { file.canonicalPath }.getOrDefault(file.absolutePath)
        if (seen.add(canonical)) {
          out +=
            FolderApkEntry(
              uriString = Uri.fromFile(file).toString(),
              fileName = file.name,
              sizeBytes = file.length(),
              lastModifiedMillis = file.lastModified()
            )
        }
      } else if (file.isDirectory && depth < maxDepth) {
        collectApksBounded(file, depth + 1, maxDepth, out, seen)
      }
    }
  }

  fun listApksInTree(treeUri: Uri): Pair<String, List<FolderApkEntry>> {
    val resolver = context.contentResolver
    val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
    val folderDisplayName = treeDocId.substringAfterLast(':').ifBlank { treeDocId }
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)

    val projection =
      arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
        DocumentsContract.Document.COLUMN_LAST_MODIFIED
      )

    val results = mutableListOf<FolderApkEntry>()
    runCatching {
      resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
        val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
        val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
        val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

        while (cursor.moveToNext()) {
          val docId = if (idIdx != -1) cursor.getString(idIdx).orEmpty() else continue
          val name = if (nameIdx != -1) cursor.getString(nameIdx).orEmpty() else ""
          val mime = if (mimeIdx != -1) cursor.getString(mimeIdx).orEmpty() else ""
          val size = if (sizeIdx != -1 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
          val mod = if (modIdx != -1 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L

          val isApk =
            name.endsWith(".apk", ignoreCase = true) ||
              mime == "application/vnd.android.package-archive"
          if (isApk) {
            val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            results +=
              FolderApkEntry(
                uriString = fileUri.toString(),
                fileName = name,
                sizeBytes = size,
                lastModifiedMillis = mod
              )
          }
        }
      }
    }

    return folderDisplayName to results.sortedByDescending { it.lastModifiedMillis }
  }

  fun deleteDocument(uri: Uri): Boolean {
    if (uri.scheme == "file") {
      val path = uri.path ?: return false
      return runCatching { File(path).delete() }.getOrDefault(false)
    }
    return runCatching {
      DocumentsContract.deleteDocument(context.contentResolver, uri)
    }.getOrDefault(false)
  }
}
