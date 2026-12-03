package com.example.security.engine

import android.content.pm.PackageInfo
import android.content.pm.Signature
import android.os.Build
import com.example.security.model.SignatureInfoResult
import java.io.ByteArrayInputStream
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate

object SignatureAnalyzer {

  fun analyze(packageInfo: PackageInfo?): SignatureInfoResult {
    if (packageInfo == null) {
      return SignatureInfoResult(
        isSigned = false,
        isDebugCertificate = false,
        sha256Fingerprint = "",
        subjectDn = "",
        issuerDn = "",
        statusLabel = "UNKNOWN"
      )
    }

    val signatures = extractSignatures(packageInfo)
    if (signatures.isEmpty()) {
      return SignatureInfoResult(
        isSigned = false,
        isDebugCertificate = false,
        sha256Fingerprint = "",
        subjectDn = "",
        issuerDn = "",
        statusLabel = "UNSIGNED"
      )
    }

    val primarySig = signatures.first()
    val sigBytes = primarySig.toByteArray()
    val fingerprint = MessageDigest.getInstance("SHA-256")
      .digest(sigBytes)
      .joinToString(":") { "%02X".format(it) }

    var subject = ""
    var issuer = ""
    var isDebug = false

    runCatching {
      val certFactory = CertificateFactory.getInstance("X.509")
      val cert =
        certFactory.generateCertificate(ByteArrayInputStream(sigBytes)) as? X509Certificate
      if (cert != null) {
        subject = cert.subjectX500Principal?.name.orEmpty()
        issuer = cert.issuerX500Principal?.name.orEmpty()
        isDebug =
          subject.contains("Android Debug", ignoreCase = true) ||
            issuer.contains("Android Debug", ignoreCase = true)
      }
    }

    val status =
      when {
        isDebug -> "DEBUG_SIGNED"
        else -> "VALID_SIGNED"
      }

    return SignatureInfoResult(
      isSigned = true,
      isDebugCertificate = isDebug,
      sha256Fingerprint = fingerprint,
      subjectDn = subject,
      issuerDn = issuer,
      statusLabel = status
    )
  }

  @Suppress("DEPRECATION")
  private fun extractSignatures(packageInfo: PackageInfo): Array<Signature> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val signingInfo = packageInfo.signingInfo
      when {
        signingInfo == null -> emptyArray()
        signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners ?: emptyArray()
        else -> signingInfo.signingCertificateHistory ?: emptyArray()
      }
    } else {
      packageInfo.signatures ?: emptyArray()
    }
  }
}
