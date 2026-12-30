package com.margelo.nitro.nitroplayer.media

import android.app.Application
import android.content.pm.PackageInfo
import android.content.pm.Signature
import android.content.pm.SigningInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadow.api.Shadow

/** Which vehicle apps get to browse the library without Android's own trust. */
@RunWith(RobolectricTestRunner::class)
class CarAppsTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val real = Signature(byteArrayOf(1, 2, 3))
    private val fake = Signature(byteArrayOf(4, 5, 6))
    private val known = mapOf(CAR_APP to CarApps.sha1(real))

    private fun install(
        name: String,
        signature: Signature,
    ) {
        val signing = Shadow.newInstanceOf(SigningInfo::class.java)
        shadowOf(signing).setSignatures(arrayOf(signature))
        shadowOf(app.packageManager).installPackage(
            PackageInfo().apply {
                packageName = name
                signingInfo = signing
            },
        )
    }

    @Test
    fun aKnownAppWithItsOwnCertificateIsLetIn() {
        install(CAR_APP, real)

        assertTrue(CarApps.isKnown(app, CAR_APP, known))
    }

    @Test
    fun anAppThatTookTheNameIsRefused() {
        install(CAR_APP, fake)

        assertFalse(CarApps.isKnown(app, CAR_APP, known))
    }

    @Test
    fun anyOtherAppIsRefused() {
        install("com.example.other", real)

        assertFalse(CarApps.isKnown(app, "com.example.other", known))
    }

    @Test
    fun anAppThatCantBeReadIsRefused() {
        assertFalse(CarApps.isKnown(app, CAR_APP, known))
    }

    private companion object {
        const val CAR_APP = "com.example.car"
    }
}
