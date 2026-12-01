package com.tecsup.petmin

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.tecsup.petmin.data.auth.AuthMode
import com.tecsup.petmin.ui.auth.AuthenticationScreen
import com.tecsup.petmin.ui.theme.PetMinTheme
import com.tecsup.petmin.viewmodel.AuthUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** UI-only checks; never create real Firebase accounts or send recovery mail. */
class AuthenticationScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun loginOffersRegistrationAndRecovery() {
        var chosen: AuthMode? = null
        compose.setContent {
            PetMinTheme { AuthenticationScreen(AuthUiState(configured = true, checkingSession = false), {}, {}, {}, { chosen = it }, {}) }
        }
        compose.onNodeWithTag("authEmail").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("authCreateAccountTab").performScrollTo().performClick()
        assertEquals(AuthMode.CREATE_ACCOUNT, chosen)
        compose.onNodeWithTag("authResetPassword").performScrollTo().performClick()
        assertEquals(AuthMode.RESET_PASSWORD, chosen)
    }

    @Test fun registrationRequiresAConfirmationFieldAndShowsLocalDataScope() {
        compose.setContent {
            PetMinTheme { AuthenticationScreen(AuthUiState(configured = true, checkingSession = false, mode = AuthMode.CREATE_ACCOUNT), {}, {}, {}, {}, {}) }
        }
        compose.onNodeWithTag("authConfirmation").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Crear mi cuenta").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("authCreateAccountTab").performScrollTo().assertIsSelected()
        compose.onNodeWithTag("authLearningWithoutDispenser").performScrollTo().assertIsDisplayed()
    }

    @Test fun missingConfigurationBlocksSubmissionAndShowsAnHonestError() {
        compose.setContent {
            PetMinTheme { AuthenticationScreen(AuthUiState(configured = false, checkingSession = false), {}, {}, {}, {}, {}) }
        }
        compose.onNodeWithTag("authNotConfigured").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("authSubmit").performScrollTo().assertIsNotEnabled()
    }

    @Test fun pendingRequestBlocksRepeatedTaps() {
        compose.setContent {
            PetMinTheme { AuthenticationScreen(AuthUiState(configured = true, checkingSession = false, busy = true), {}, {}, {}, {}, {}) }
        }
        compose.onNodeWithTag("authEmail").assertIsNotEnabled()
        compose.onNodeWithTag("authSubmit").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithTag("authSwitchMode").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithTag("authCreateAccountTab").performScrollTo().assertIsNotEnabled()
    }

    @Test fun storageFailureOffersRetryWithoutSendingAnotherRegistration() {
        var retries = 0
        var submissions = 0
        compose.setContent {
            PetMinTheme {
                AuthenticationScreen(AuthUiState(configured = true, checkingSession = false, canRetrySession = true),
                    {}, {}, {}, {}, { submissions++ }, onRetrySession = { retries++ })
            }
        }
        compose.onNodeWithTag("authSubmit").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithTag("authRetrySession").performScrollTo().performClick()
        assertEquals(1, retries)
        assertEquals(0, submissions)
    }
}
