package farayan.farabank.impls

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import farayan.farabank.modules.authentication.TokenStorageContract
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AndroidTokenStorage(
    context: Context
) : TokenStorageContract {

    private val preferences: SharedPreferences = context.getSharedPreferences("secure_tokens", Context.MODE_PRIVATE)

    private val keyStore: KeyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }

    init {
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            generateKey()
        }
    }

    override suspend fun saveRefreshToken(token: String) {
        val encrypted = encrypt(token)

        preferences.edit {
            putString(TOKEN_KEY, encrypted)
        }
    }

    override suspend fun getAccessToken(): String? {
        val encrypted = preferences.getString(TOKEN_KEY, null) ?: return null

        return decrypt(encrypted)
    }

    override suspend fun getRefreshToken(): String? {
        val encrypted = preferences.getString(TOKEN_KEY, null) ?: return null

        return decrypt(encrypted)
    }

    override suspend fun clearRefreshToken() {
        preferences.edit { remove(TOKEN_KEY) }
    }

    private fun generateKey() {
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEY_STORE
        )

        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setKeySize(256)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setRandomizedEncryptionRequired(true)
            .build()

        keyGenerator.init(spec)
        keyGenerator.generateKey()
    }

    private fun getKey(): SecretKey {
        return keyStore.getKey(KEY_ALIAS, null) as SecretKey
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)

        cipher.init(
            Cipher.ENCRYPT_MODE,
            getKey()
        )

        val encrypted = cipher.doFinal(
            value.toByteArray(StandardCharsets.UTF_8)
        )

        val iv = cipher.iv

        // Store IV + ciphertext together
        val result = ByteArray(iv.size + encrypted.size)

        System.arraycopy(
            iv,
            0,
            result,
            0,
            iv.size
        )

        System.arraycopy(
            encrypted,
            0,
            result,
            iv.size,
            encrypted.size
        )

        return Base64.encodeToString(
            result,
            Base64.NO_WRAP
        )
    }

    private fun decrypt(value: String): String {
        val data = Base64.decode(
            value,
            Base64.NO_WRAP
        )

        val iv = data.copyOfRange(
            0,
            GCM_IV_LENGTH
        )

        val encrypted = data.copyOfRange(
            GCM_IV_LENGTH,
            data.size
        )

        val cipher = Cipher.getInstance(TRANSFORMATION)

        cipher.init(
            Cipher.DECRYPT_MODE,
            getKey(),
            GCMParameterSpec(
                GCM_TAG_LENGTH,
                iv
            )
        )

        return String(
            cipher.doFinal(encrypted),
            StandardCharsets.UTF_8
        )
    }

    companion object {
        private const val ANDROID_KEY_STORE =
            "AndroidKeyStore"

        private const val KEY_ALIAS =
            "my_app_token_key"

        private const val TOKEN_KEY =
            "refresh_token"

        private const val TRANSFORMATION =
            "AES/GCM/NoPadding"

        private const val GCM_IV_LENGTH =
            12

        private const val GCM_TAG_LENGTH =
            128
    }
}