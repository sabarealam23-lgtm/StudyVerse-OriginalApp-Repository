package com.example

import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun dualAdminLock_verifiesBothEmailsAndBackupUid() {
    assertTrue(
      com.example.core.model.isAdminAccount(
        uid = "primary_uid",
        email = "sabarealam23@gmail.com",
        isEmailVerified = true
      )
    )
    assertTrue(
      com.example.core.model.isAdminAccount(
        uid = "backup_email_uid",
        email = "SabreAlam6390@gmail.com",
        isEmailVerified = true
      )
    )
    assertTrue(
      com.example.core.model.isAdminAccount(
        uid = com.example.core.model.BACKUP_ADMIN_UID,
        email = null,
        isEmailVerified = false
      )
    )
    assertFalse(
      com.example.core.model.isAdminAccount(
        uid = "attacker_uid",
        email = "sabarealam23@gmail.com",
        isEmailVerified = false
      )
    )
    assertFalse(
      com.example.core.model.isAdminAccount(
        uid = "regular_uid",
        email = "student@gmail.com",
        isEmailVerified = true
      )
    )

    val backupSession = com.example.core.model.AuthSessionState.Authenticated(
      uid = "other_uid",
      displayName = "Backup Admin",
      email = "sabrealam6390@gmail.com",
      isEmailVerified = true
    )
    assertTrue(backupSession.isAdmin)
  }
}
