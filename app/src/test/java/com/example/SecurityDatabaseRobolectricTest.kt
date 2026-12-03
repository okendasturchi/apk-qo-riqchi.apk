package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ScanHistoryEntity
import com.example.data.local.SecurityDatabase
import com.example.data.local.ThreatHashEntity
import com.example.security.engine.ApkAnalyzer
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecurityDatabaseRobolectricTest {

  private lateinit var context: Context
  private lateinit var db: SecurityDatabase

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, SecurityDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun teardown() {
    db.close()
  }

  @Test
  fun `room database persists and wipes scan history and threat hashes`() = runTest {
    db.threatDatabaseDao().insertThreats(
      listOf(
        ThreatHashEntity(
          sha256 = "deadbeef",
          familyName = "TestFamily",
          severity = "CRITICAL",
          addedAt = 1000L
        )
      )
    )
    val match = db.threatDatabaseDao().findThreatBySha256("deadbeef")
    assertNotNull(match)
    assertEquals("TestFamily", match?.familyName)

    db.scanHistoryDao().insertHistory(
      ScanHistoryEntity(
        scanType = "APK_FILE",
        targetName = "sample.apk",
        packageName = "com.sample.app",
        sha256 = "1234",
        riskScore = 10,
        riskLevel = "LOW",
        verdict = "SAFE",
        confidence = "HIGH",
        summaryText = "clean"
      )
    )
    assertEquals(1, db.scanHistoryDao().observeAllHistory().first().size)

    db.wipeAllUserData()
    assertEquals(0, db.scanHistoryDao().observeAllHistory().first().size)
    // Threat signatures remain intact when user wipes personal scan data
    assertNotNull(db.threatDatabaseDao().findThreatBySha256("deadbeef"))
  }

  @Test
  fun `apk analyzer rejects non-zip files cleanly`() = runTest {
    val badFile = File(context.cacheDir, "not_an_apk.apk")
    badFile.writeText("plain text payload")
    val analyzer = ApkAnalyzer(context, db.threatDatabaseDao())
    val result = analyzer.analyzeUri(Uri.fromFile(badFile))
    assertEquals("INVALID_FORMAT", result.errorMessage)
    badFile.delete()
  }

  @Test
  fun `apk analyzer handles missing uri gracefully`() = runTest {
    val analyzer = ApkAnalyzer(context, db.threatDatabaseDao())
    val result = analyzer.analyzeUri(Uri.parse("file:///nonexistent_missing_file.apk"))
    assertNotNull(result.errorMessage)
    assertNull(result.packageName.takeIf { it.isNotEmpty() })
  }
}
