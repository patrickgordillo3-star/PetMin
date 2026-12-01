package com.tecsup.petmin.data.auth

import org.junit.Assert.*
import org.junit.Test

class AccountStorageNamesTest {
    @Test fun signedOutSessionNeverUsesPersonalOrLegacyData() {
        assertEquals("petmin_signed_out.db", AccountStorageNames.databaseName(null, "owner"))
    }
    @Test fun onlyTheOriginalOwnerCanUseTheExistingDatabase() {
        assertEquals("petmin.db", AccountStorageNames.databaseName("owner", "owner"))
        assertNotEquals("petmin.db", AccountStorageNames.databaseName("other", "owner"))
    }
    @Test fun accountsHaveStableDistinctNamesWithoutUidPathInjection() {
        val first = AccountStorageNames.databaseName("../private/one", null)
        assertTrue(first.matches(Regex("petmin_user_[a-f0-9]{64}\\.db")))
        assertEquals(first, AccountStorageNames.databaseName("../private/one", null))
        assertNotEquals(first, AccountStorageNames.databaseName("../private/two", null))
    }
    @Test fun validationRejectsInvalidRegistrationButAllowsExistingShorterPasswordsToSignIn() {
        assertNotNull(AuthValidation.error(AuthMode.CREATE_ACCOUNT, "bad", "Password-123", "Password-123"))
        assertNotNull(AuthValidation.error(AuthMode.CREATE_ACCOUNT, "adult@example.test", "short", "short"))
        assertNotNull(AuthValidation.error(AuthMode.CREATE_ACCOUNT, "adult@example.test", "Password-123", "different"))
        assertNull(AuthValidation.error(AuthMode.SIGN_IN, "adult@example.test", "secret", ""))
        assertNull(AuthValidation.error(AuthMode.RESET_PASSWORD, "adult@example.test", "", ""))
    }
}
