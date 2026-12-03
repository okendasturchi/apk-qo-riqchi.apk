package com.example.security.engine

import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.security.MessageDigest

object HashEngine {
  private const val BUFFER_SIZE = 8192

  fun sha256(inputStream: InputStream): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(BUFFER_SIZE)
    var read: Int
    while (inputStream.read(buffer).also { read = it } != -1) {
      if (read > 0) {
        digest.update(buffer, 0, read)
      }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
  }

  fun sha256(file: File): String {
    FileInputStream(file).use { stream ->
      return sha256(stream)
    }
  }

  fun sha256(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    return digest.joinToString("") { "%02x".format(it) }
  }

  fun hasZipMagicBytes(headerBytes: ByteArray): Boolean {
    if (headerBytes.size < 4) return false
    return headerBytes[0] == 0x50.toByte() &&
      headerBytes[1] == 0x4B.toByte() &&
      (headerBytes[2] == 0x03.toByte() || headerBytes[2] == 0x05.toByte() || headerBytes[2] == 0x07.toByte())
  }
}
