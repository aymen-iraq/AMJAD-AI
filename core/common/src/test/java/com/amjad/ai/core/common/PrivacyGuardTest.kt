package com.amjad.ai.core.common

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyGuardTest {
    @Test
    fun detectsBankingAndAuthPackages() {
        assertTrue(PrivacyGuard.isSensitivePackage("com.google.android.apps.authenticator2"))
        assertTrue(PrivacyGuard.isSensitivePackage("com.example.mybank"))
        assertTrue(PrivacyGuard.isSensitivePackage("com.paypal.android.p2pmobile"))
        assertFalse(PrivacyGuard.isSensitivePackage(AmjadConstants.ALIGHT_MOTION_PACKAGE))
    }

    @Test
    fun detectsSensitiveHintsBilingually() {
        assertTrue(PrivacyGuard.isSensitiveInputHint("Enter your OTP code"))
        assertTrue(PrivacyGuard.isSensitiveInputHint("أدخل كلمة المرور"))
        assertFalse(PrivacyGuard.isSensitiveInputHint("Search video templates"))
    }
}
