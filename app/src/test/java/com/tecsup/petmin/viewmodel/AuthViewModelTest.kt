package com.tecsup.petmin.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import com.tecsup.petmin.data.auth.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    @Before fun setup() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun cleanup() { Dispatchers.resetMain() }

    @Test fun missingConfigurationNeverCreatesAFakeSession() = runTest {
        val repository = FakeAuth().apply { sessions.value = AccountSession(false) }
        val model = AuthViewModel(repository, FakeData())
        runCurrent()
        model.email("adult@example.test")
        model.password("Password-123")
        model.submit()
        assertFalse(model.state.value.configured)
        assertFalse(model.state.value.checkingSession)
        assertNull(model.state.value.user)
        assertEquals(0, repository.calls)
    }

    @Test fun createAccountRequiresMatchingPasswordsAndUsesTheRealRepositoryContract() = runTest {
        val repository = FakeAuth()
        val data = FakeData()
        val model = AuthViewModel(repository, data)
        runCurrent()
        model.changeMode(AuthMode.CREATE_ACCOUNT)
        model.email(" adult@example.test ")
        model.password("Password-123")
        model.confirmation("different")
        model.submit()
        assertNotNull(model.state.value.error)
        assertEquals(0, repository.calls)
        model.confirmation("Password-123")
        model.submit()
        runCurrent()
        assertEquals(1, repository.creations)
        assertEquals("adult@example.test", repository.lastEmail)
        assertEquals("account-A", model.state.value.user?.uid)
        assertEquals("account-A", data.active)
        assertEquals("", model.state.value.password)
        assertEquals("", model.state.value.confirmation)
    }

    @Test fun repeatedSubmitDuringNetworkRequestSendsOnlyOneLogin() = runTest {
        val repository = FakeAuth().apply { gate = CompletableDeferred() }
        val model = AuthViewModel(repository, FakeData())
        runCurrent()
        model.email("adult@example.test")
        model.password("secret")
        model.submit()
        model.submit()
        assertTrue(model.state.value.busy)
        assertEquals(1, repository.calls)
        repository.gate!!.complete(Unit)
        advanceUntilIdle()
        assertNotNull(model.state.value.user)
        assertFalse(model.state.value.busy)
    }

    @Test fun networkFailureLeavesTheUserSignedOutAndAllowsRetry() = runTest {
        val repository = FakeAuth().apply { failure = AuthFailure("Sin Internet") }
        val model = AuthViewModel(repository, FakeData())
        runCurrent()
        model.email("adult@example.test")
        model.password("secret")
        model.submit()
        assertNull(model.state.value.user)
        assertEquals("Sin Internet", model.state.value.error)
        repository.failure = null
        model.submit()
        runCurrent()
        assertNotNull(model.state.value.user)
        assertNull(model.state.value.error)
    }

    @Test fun passwordRecoveryDoesNotAuthenticateOrClaimAnAccountExists() = runTest {
        val repository = FakeAuth()
        val model = AuthViewModel(repository, FakeData())
        runCurrent()
        model.changeMode(AuthMode.RESET_PASSWORD)
        model.email("adult@example.test")
        model.submit()
        assertEquals(1, repository.resets)
        assertNull(model.state.value.user)
        assertTrue(model.state.value.notice.orEmpty().startsWith("Si ese correo"))
    }

    @Test fun restoredSessionUsesItsDataAndSignOutClearsUserViewModels() = runTest {
        val repository = FakeAuth().apply { sessions.value = AccountSession(true, AccountUser("account-A", "adult@example.test")) }
        val data = FakeData()
        val model = AuthViewModel(repository, data)
        runCurrent()
        val accountModel = ClearedModel()
        model.email("private@example.test")
        model.accountStoreOwner.viewModelStore.put("private-conversation", accountModel)
        assertEquals("account-A", model.state.value.user?.uid)
        model.signOut()
        runCurrent()
        assertNull(model.state.value.user)
        assertNull(data.active)
        assertEquals("", model.state.value.email)
        assertTrue(accountModel.cleared)
        repository.sessions.value = AccountSession(true, AccountUser("account-B", "other@example.test"))
        runCurrent()
        assertEquals("account-B", data.active)
        assertNull(model.accountStoreOwner.viewModelStore["private-conversation"])
    }

    @Test fun failureToSelectLocalAccountDoesNotExposeTheApp() = runTest {
        val repository = FakeAuth().apply { sessions.value = AccountSession(true, AccountUser("account-A", "adult@example.test")) }
        val model = AuthViewModel(repository, object : AccountDataSession {
            override suspend fun useAccount(uid: String?) { error("Storage unavailable") }
        })
        runCurrent()
        assertNull(model.state.value.user)
        assertNotNull(model.state.value.error)
        assertFalse(model.state.value.checkingSession)
    }

    @Test fun switchingFormsClearsSecretsAndErrors() = runTest {
        val model = AuthViewModel(FakeAuth(), FakeData())
        runCurrent()
        model.password("temporary-secret")
        model.confirmation("temporary-secret")
        model.submit()
        model.changeMode(AuthMode.CREATE_ACCOUNT)
        assertEquals("", model.state.value.password)
        assertEquals("", model.state.value.confirmation)
        assertNull(model.state.value.error)
    }

    @Test fun localPreparationCanRetryWithoutCreatingOrSigningInAgain() = runTest {
        val repository = FakeAuth().apply { sessions.value = AccountSession(true, AccountUser("account-A", "adult@example.test")) }
        var failStorage = true
        val model = AuthViewModel(repository, object : AccountDataSession {
            override suspend fun useAccount(uid: String?) { if (failStorage) error("Storage unavailable") }
        })
        runCurrent()
        assertTrue(model.state.value.canRetrySession)
        assertNull(model.state.value.user)
        model.email("another@example.test")
        model.password("Password-123")
        model.submit()
        assertEquals(0, repository.calls)
        failStorage = false
        model.retrySession()
        runCurrent()
        assertEquals("account-A", model.state.value.user?.uid)
        assertFalse(model.state.value.canRetrySession)
        assertNull(model.state.value.error)
        assertEquals(0, repository.creations)
        assertEquals(0, repository.calls)
    }

    @Test fun registrationBlocksDuplicateRequestsAndReturnsToSignInAfterSignOut() = runTest {
        val repository = FakeAuth().apply { gate = CompletableDeferred() }
        val model = AuthViewModel(repository, FakeData())
        runCurrent()
        model.changeMode(AuthMode.CREATE_ACCOUNT)
        model.email("adult@example.test")
        model.password("Password-123")
        model.confirmation("Password-123")
        model.submit()
        model.submit()
        assertEquals(1, repository.creations)
        assertTrue(model.state.value.busy)
        repository.gate!!.complete(Unit)
        advanceUntilIdle()
        assertNotNull(model.state.value.user)
        model.signOut()
        runCurrent()
        assertEquals(AuthMode.SIGN_IN, model.state.value.mode)
        assertNull(model.state.value.user)
        assertEquals("", model.state.value.password)
    }

    @Test fun failedLocalPreparationKeepsObservingAccountChanges() = runTest {
        val repository = FakeAuth().apply { sessions.value = AccountSession(true, AccountUser("account-A", "adult@example.test")) }
        val data = object : AccountDataSession {
            override suspend fun useAccount(uid: String?) { if (uid == "account-A") error("Storage unavailable") }
        }
        val model = AuthViewModel(repository, data)
        runCurrent()
        assertTrue(model.state.value.canRetrySession)
        repository.sessions.value = AccountSession(true, AccountUser("account-B", "other@example.test"))
        runCurrent()
        assertEquals("account-B", model.state.value.user?.uid)
        assertFalse(model.state.value.canRetrySession)
    }

    @Test fun oversizedCredentialsAreRejectedInsteadOfSilentlyTruncated() = runTest {
        val repository = FakeAuth()
        val model = AuthViewModel(repository, FakeData())
        runCurrent()
        model.email("adult@example.test")
        model.password("x".repeat(129))
        model.submit()
        assertNotNull(model.state.value.error)
        assertEquals(0, repository.calls)
        model.password("Password-123")
        model.email("a".repeat(254) + "@example.test")
        model.submit()
        assertNotNull(model.state.value.error)
        assertEquals(0, repository.calls)
    }

    private class ClearedModel : ViewModel() {
        var cleared = false
        override fun onCleared() { cleared = true }
    }
    private class FakeData : AccountDataSession {
        var active: String? = null
        override suspend fun useAccount(uid: String?) { active = uid }
    }
    private class FakeAuth : AuthRepository {
        override val sessions = MutableStateFlow(AccountSession(true))
        var calls = 0
        var creations = 0
        var resets = 0
        var lastEmail = ""
        var gate: CompletableDeferred<Unit>? = null
        var failure: AuthFailure? = null
        override suspend fun signIn(email: String, password: String) {
            calls++
            gate?.await()
            failure?.let { throw it }
            sessions.value = AccountSession(true, AccountUser("account-A", email))
        }
        override suspend fun createAccount(email: String, password: String) {
            creations++
            lastEmail = email
            signIn(email, password)
        }
        override suspend fun resetPassword(email: String) { resets++ }
        override fun signOut() { sessions.value = AccountSession(true) }
    }
}
