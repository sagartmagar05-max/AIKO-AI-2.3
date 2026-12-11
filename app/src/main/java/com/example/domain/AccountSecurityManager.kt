package com.example.domain

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.util.Base64
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object AccountSecurityManager {

    const val ADMIN_PHONE = "9706845883"
    const val PRO_PRICE_NPR = 980

    fun normalizePhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length == 13 && digits.startsWith("977")) {
            digits.substring(3)
        } else {
            digits
        }
    }

    fun isValidPhone(normalized: String): Boolean = normalized.length in 7..15

    fun isAdminPhone(normalized: String): Boolean = normalized == ADMIN_PHONE

    fun isValidFourDigitPin(pin: String): Boolean = pin.length == 4 && pin.all { it.isDigit() }

    fun isValidUserPassword(password: String): Boolean = password.trim().length >= 4

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        if (trimmed.isEmpty()) return true // optional unless user enters one
        return Regex("""^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""").matches(trimmed)
    }

    fun isNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val activeNetwork = cm.activeNetwork ?: return false
                val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN))
            } else {
                @Suppress("DEPRECATION")
                cm.activeNetworkInfo?.isConnected == true
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun hashPin(pin: String, existingSaltBase64: String? = null): Pair<String, String> =
        hashSecret(pin, existingSaltBase64)

    fun hashPassword(password: String, existingSaltBase64: String? = null): Pair<String, String> =
        hashSecret(password.trim(), existingSaltBase64)

    private fun hashSecret(secret: String, existingSaltBase64: String? = null): Pair<String, String> {
        val salt = if (!existingSaltBase64.isNullOrBlank()) {
            Base64.decode(existingSaltBase64, Base64.NO_WRAP)
        } else {
            ByteArray(16).also { SecureRandom().nextBytes(it) }
        }
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)

        val derivedBytes = try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val spec = PBEKeySpec(secret.toCharArray(), salt, 10_000, 256)
            factory.generateSecret(spec).encoded
        } catch (_: Throwable) {
            val md = MessageDigest.getInstance("SHA-256")
            var digest = md.digest(salt + secret.toByteArray(Charsets.UTF_8))
            repeat(500) {
                digest = md.digest(digest + salt)
            }
            digest
        }

        val hashB64 = Base64.encodeToString(derivedBytes, Base64.NO_WRAP)
        return hashB64 to saltB64
    }

    fun verifyPin(pin: String, storedHash: String, storedSalt: String): Boolean {
        if (!isValidFourDigitPin(pin) || storedHash.isBlank() || storedSalt.isBlank()) return false
        val (computedHash, _) = hashSecret(pin, storedSalt)
        return constantTimeEquals(computedHash, storedHash)
    }

    fun verifyPassword(password: String, storedHash: String, storedSalt: String): Boolean {
        val clean = password.trim()
        if (!isValidUserPassword(clean) || storedHash.isBlank() || storedSalt.isBlank()) return false
        val (computedHash, _) = hashSecret(clean, storedSalt)
        return constantTimeEquals(computedHash, storedHash)
    }

    fun generateOfflineProKey(phoneNumber: String): String {
        val normalized = normalizePhone(phoneNumber)
        val md = MessageDigest.getInstance("SHA-256")
        val payload = "AIKO_PRO_980::$ADMIN_PHONE::$normalized"
        val hash = md.digest(payload.toByteArray(Charsets.UTF_8))
        val hex = hash.joinToString("") { "%02X".format(it) }.take(8)
        return "AIKO-${hex.substring(0, 4)}-${hex.substring(4, 8)}"
    }

    fun verifyOfflineProKey(phoneNumber: String, enteredKey: String): Boolean {
        val normalized = normalizePhone(phoneNumber)
        if (!isValidPhone(normalized)) return false
        val expected = generateOfflineProKey(normalized)
        return constantTimeEquals(enteredKey.trim().uppercase(), expected)
    }

    fun copyScreenshotSafely(context: Context, uri: Uri, phoneNumber: String): String? {
        val normalized = normalizePhone(phoneNumber).ifBlank { "user" }
        val baseDir = File(context.filesDir, "payment_proofs").apply { mkdirs() }
        val safeName = "proof_${normalized}_${System.currentTimeMillis()}.jpg"
        val destFile = File(baseDir, safeName)

        val canonicalBase = baseDir.canonicalPath
        val canonicalDest = destFile.canonicalPath
        if (!canonicalDest.startsWith(canonicalBase + File.separator)) return null

        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                }
            } ?: return null
            destFile.absolutePath
        } catch (_: Throwable) {
            destFile.delete()
            null
        }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}
