package com.margelo.nitro.nitroplayer.media

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import com.margelo.nitro.nitroplayer.core.NitroPlayerLogger
import java.security.MessageDigest

/**
 * Vehicle apps that may browse the library though Android doesn't trust them with media control. Each is known by
 * its signing certificate too: any app can take the package name on a phone that doesn't have the real one.
 */
internal object CarApps {
    /** Package name to the SHA-1 of its signing certificate, in lowercase hex. */
    private val CERTIFICATES =
        mapOf(
            // Honda RoadSync, signed by Drivemode
            "com.honda.ms.dm.sab" to "6f3d00633ac544be0703a1a46de49db32ef4786c",
        )

    fun isKnown(
        context: Context,
        packageName: String,
        certificates: Map<String, String> = CERTIFICATES,
    ): Boolean {
        val expected = certificates[packageName] ?: return false
        val found = signaturesOf(context, packageName).map(::sha1)
        val known = expected in found
        // Kept in release builds too: a certificate that doesn't match looks the same as no support at all
        NitroPlayerLogger.note(if (known) "car app $packageName let in" else "car app $packageName refused, signed by $found")
        return known
    }

    /** The certificates the app is signed with, and the ones it has moved on from. Empty when it can't be read. */
    private fun signaturesOf(
        context: Context,
        packageName: String,
    ): List<Signature> =
        try {
            val packages = context.packageManager
            val signatures =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    packages.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo?.let {
                        if (it.hasMultipleSigners()) it.apkContentsSigners else it.signingCertificateHistory
                    }
                } else {
                    @Suppress("DEPRECATION")
                    packages.getPackageInfo(packageName, PackageManager.GET_SIGNATURES).signatures
                }
            signatures?.toList().orEmpty()
        } catch (_: PackageManager.NameNotFoundException) {
            emptyList()
        }

    fun sha1(signature: Signature): String =
        MessageDigest
            .getInstance("SHA-1")
            .digest(signature.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
