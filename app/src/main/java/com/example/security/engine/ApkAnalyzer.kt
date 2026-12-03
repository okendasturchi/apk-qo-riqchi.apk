package com.example.security.engine

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.example.data.local.ThreatDatabaseDao
import com.example.security.model.ApkAnalysisResult
import com.example.security.model.RiskLevel
import com.example.security.model.ScanVerdict
import com.example.security.model.SignatureInfoResult
import java.io.File
import java.io.FileOutputStream

class ApkAnalyzer(
  private val context: Context,
  private val threatDao: ThreatDatabaseDao
) {

  suspend fun analyzeUri(uri: Uri): ApkAnalysisResult {
    val contentResolver = context.contentResolver
    val (displayName, reportedSize) = queryDisplayNameAndSize(uri)
    val maxScanBytes = 300L * 1024L * 1024L

    if (reportedSize > maxScanBytes) {
      return errorResult(uri = uri, fileName = displayName, error = "FILE_TOO_LARGE")
    }

    var tempFile: File? = null
    try {
      val targetFile: File
      val actualSize: Long

      if (uri.scheme == "file") {
        val path = uri.path
        val directFile = if (path != null) File(path) else null
        if (directFile == null || !directFile.exists() || !directFile.canRead()) {
          return errorResult(uri = uri, fileName = displayName, error = "READ_FAILED")
        }
        val length = directFile.length()
        if (length == 0L) {
          return errorResult(uri = uri, fileName = displayName, error = "EMPTY_FILE")
        }
        if (length > maxScanBytes) {
          return errorResult(uri = uri, fileName = displayName, error = "FILE_TOO_LARGE")
        }
        targetFile = directFile
        actualSize = length
      } else {
        val created = File.createTempFile("apk_scan_", ".apk", context.cacheDir)
        tempFile = created
        val inputStream = runCatching { contentResolver.openInputStream(uri) }.getOrNull()
          ?: return errorResult(uri = uri, fileName = displayName, error = "READ_FAILED")

        var copiedBytes = 0L
        inputStream.use { input ->
          FileOutputStream(created).use { output ->
            val buffer = ByteArray(8192)
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
              if (read > 0) {
                copiedBytes += read
                if (copiedBytes > maxScanBytes) {
                  return errorResult(uri = uri, fileName = displayName, error = "FILE_TOO_LARGE")
                }
                output.write(buffer, 0, read)
              }
            }
          }
        }
        if (copiedBytes == 0L) {
          return errorResult(uri = uri, fileName = displayName, error = "EMPTY_FILE")
        }
        targetFile = created
        actualSize = if (reportedSize > 0L) reportedSize else copiedBytes
      }

      val header = ByteArray(4)
      val headerRead =
        targetFile.inputStream().use { headerStream -> headerStream.read(header) }
      if (headerRead < 4 || !HashEngine.hasZipMagicBytes(header)) {
        return errorResult(uri = uri, fileName = displayName, error = "INVALID_FORMAT")
      }

      val sha256 = HashEngine.sha256(targetFile)
      val threatMatch = threatDao.findThreatBySha256(sha256)

      val pm = context.packageManager
      val pkgInfo = parseArchivePackageInfo(pm, targetFile.absolutePath)

      if (pkgInfo == null) {
        val assessment =
          RiskEngine.evaluate(
            RiskEvaluationInput(
              knownThreatFamily = threatMatch?.familyName,
              signatureInfo =
                SignatureInfoResult(
                  isSigned = false,
                  isDebugCertificate = false,
                  sha256Fingerprint = "",
                  subjectDn = "",
                  issuerDn = "",
                  statusLabel = "UNKNOWN"
                ),
              permissions = emptyList(),
              targetSdk = 0,
              isDebuggable = false,
              isUnknownOrigin = true,
              isParseIncomplete = threatMatch == null
            )
          )
        return ApkAnalysisResult(
          uriString = uri.toString(),
          fileName = displayName,
          fileSizeBytes = actualSize,
          sha256 = sha256,
          packageName = "unknown.package",
          appName = displayName.removeSuffix(".apk"),
          versionName = "UNKNOWN",
          versionCode = 0L,
          minSdk = 0,
          targetSdk = 0,
          isDebuggable = false,
          allowBackup = false,
          signatureInfo =
            SignatureInfoResult(
              isSigned = false,
              isDebugCertificate = false,
              sha256Fingerprint = "",
              subjectDn = "",
              issuerDn = "",
              statusLabel = "UNKNOWN"
            ),
          permissions = emptyList(),
          riskAssessment = assessment
        )
      }

      val appInfo = pkgInfo.applicationInfo
      appInfo?.sourceDir = targetFile.absolutePath
      appInfo?.publicSourceDir = targetFile.absolutePath

      val appLabel =
        appInfo?.let { runCatching { pm.getApplicationLabel(it).toString() }.getOrNull() }
          ?: displayName.removeSuffix(".apk")

      val versionName = pkgInfo.versionName ?: "1.0"
      val versionCode =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          pkgInfo.longVersionCode
        } else {
          @Suppress("DEPRECATION")
          pkgInfo.versionCode.toLong()
        }

      val minSdk = appInfo?.minSdkVersion ?: 0
      val targetSdk = appInfo?.targetSdkVersion ?: 0
      val flags = appInfo?.flags ?: 0
      val isDebuggable = (flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
      val allowBackup = (flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0

      val permissions = pkgInfo.requestedPermissions?.toList().orEmpty().distinct()
      val signatureInfo = SignatureAnalyzer.analyze(pkgInfo)

      val assessment =
        RiskEngine.evaluate(
          RiskEvaluationInput(
            knownThreatFamily = threatMatch?.familyName,
            signatureInfo = signatureInfo,
            permissions = permissions,
            targetSdk = targetSdk,
            isDebuggable = isDebuggable,
            isUnknownOrigin = true,
            isSystemApp = false,
            isParseIncomplete = false
          )
        )

      return ApkAnalysisResult(
        uriString = uri.toString(),
        fileName = displayName,
        fileSizeBytes = actualSize,
        sha256 = sha256,
        packageName = pkgInfo.packageName.orEmpty(),
        appName = appLabel,
        versionName = versionName,
        versionCode = versionCode,
        minSdk = minSdk,
        targetSdk = targetSdk,
        isDebuggable = isDebuggable,
        allowBackup = allowBackup,
        signatureInfo = signatureInfo,
        permissions = permissions,
        riskAssessment = assessment
      )
    } catch (_: Throwable) {
      return errorResult(uri = uri, fileName = displayName, error = "READ_FAILED")
    } finally {
      tempFile?.let { runCatching { it.delete() } }
    }
  }

  @Suppress("DEPRECATION")
  private fun parseArchivePackageInfo(pm: PackageManager, archivePath: String): PackageInfo? {
    val flags =
      PackageManager.GET_PERMISSIONS or
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          PackageManager.GET_SIGNING_CERTIFICATES
        } else {
          PackageManager.GET_SIGNATURES
        }

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.getPackageArchiveInfo(archivePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
    } else {
      pm.getPackageArchiveInfo(archivePath, flags)
    }
  }

  private fun queryDisplayNameAndSize(uri: Uri): Pair<String, Long> {
    var name = uri.lastPathSegment?.substringAfterLast('/') ?: "package.apk"
    var size = 0L
    runCatching {
      context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
          if (nameIdx != -1) {
            cursor.getString(nameIdx)?.let { name = it }
          }
          if (sizeIdx != -1 && !cursor.isNull(sizeIdx)) {
            size = cursor.getLong(sizeIdx)
          }
        }
      }
    }
    return name to size
  }

  private fun errorResult(uri: Uri, fileName: String, error: String): ApkAnalysisResult {
    return ApkAnalysisResult(
      uriString = uri.toString(),
      fileName = fileName,
      fileSizeBytes = 0L,
      sha256 = "",
      packageName = "",
      appName = fileName,
      versionName = "-",
      versionCode = 0L,
      minSdk = 0,
      targetSdk = 0,
      isDebuggable = false,
      allowBackup = false,
      signatureInfo =
        SignatureInfoResult(
          isSigned = false,
          isDebugCertificate = false,
          sha256Fingerprint = "",
          subjectDn = "",
          issuerDn = "",
          statusLabel = "UNKNOWN"
        ),
      permissions = emptyList(),
      riskAssessment =
        RiskEngine.evaluate(
          RiskEvaluationInput(
            signatureInfo =
              SignatureInfoResult(
                isSigned = false,
                isDebugCertificate = false,
                sha256Fingerprint = "",
                subjectDn = "",
                issuerDn = "",
                statusLabel = "UNKNOWN"
              ),
            permissions = emptyList(),
            targetSdk = 0,
            isDebuggable = false,
            isParseIncomplete = true
          )
        ).copy(riskLevel = RiskLevel.UNKNOWN, verdict = ScanVerdict.UNKNOWN),
      errorMessage = error
    )
  }
}
