package io.github.drahmedabdulrahman10_alt.nabda.data.local

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts small secrets (the AI API keys) with an AES key that lives in the Android Keystore and
 * never leaves the device. Values written before encryption existed are read back as they are.
 * If the key is gone (for example after restoring a backup on another phone) the secret reads as
 * empty and the user simply enters it again.
 */
object SecretBox {

    private const val KEY_ALIAS = "nabda_secrets"
    private const val PREFIX = "enc1:"
    private const val TAG_BITS = 128

    // Every settings save writes the keys again. Remembering the last stored form of each key (in
    // memory only; the plain key is in memory anyway) means an unchanged key keeps its ciphertext
    // and only a key that really changed is encrypted, with no Keystore work on other saves.
    private val storedByPlain = ConcurrentHashMap<String, String>()
    private val plainByStored = ConcurrentHashMap<String, String>()

    private fun remember(plain: String, stored: String) {
        if (storedByPlain.size >= 8) {
            storedByPlain.clear()
            plainByStored.clear()
        }
        storedByPlain[plain] = stored
        plainByStored[stored] = plain
    }

    fun encrypt(plain: String): String {
        if (plain.isEmpty()) return ""
        storedByPlain[plain]?.let { return it }
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            val body = Base64.encodeToString(cipher.doFinal(plain.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
            "$PREFIX$iv:$body".also { remember(plain, it) }
        } catch (e: Exception) {
            // Keystore unavailable: keep the app working rather than losing the key.
            plain
        }
    }

    fun isEncrypted(stored: String): Boolean = stored.startsWith(PREFIX)

    fun decrypt(stored: String): String {
        if (!stored.startsWith(PREFIX)) return stored
        plainByStored[stored]?.let { return it }
        return try {
            val (iv, body) = stored.removePrefix(PREFIX).split(':', limit = 2)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, Base64.decode(iv, Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(body, Base64.NO_WRAP)), Charsets.UTF_8)
                .also { if (it.isNotEmpty()) remember(it, stored) }
        } catch (e: Exception) {
            ""
        }
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }
}
