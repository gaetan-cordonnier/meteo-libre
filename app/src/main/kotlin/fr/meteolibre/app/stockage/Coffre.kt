package fr.meteolibre.app.stockage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import fr.meteolibre.app.ui.reglages.CoffreCle
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val ALIAS = "cle_meteofrance"
private const val ALGORITHME = "AES/GCM/NoPadding"

/** Clé Météo-France chiffrée par une clé matérielle du téléphone. Elle n'est jamais journalisée. */
class Coffre(contexte: Context) : CoffreCle {
    private val preferences = contexte.getSharedPreferences("coffre", Context.MODE_PRIVATE)

    private fun secret(): SecretKey {
        val magasin = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (magasin.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generateur = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generateur.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return generateur.generateKey()
    }

    override fun lire(): String? {
        val valeur = preferences.getString(ALIAS, null) ?: return null
        return try {
            val (vecteur, chiffre) = valeur.split(':').map { Base64.decode(it, Base64.NO_WRAP) }
            val cipher = Cipher.getInstance(ALGORITHME)
            cipher.init(Cipher.DECRYPT_MODE, secret(), GCMParameterSpec(128, vecteur))
            String(cipher.doFinal(chiffre))
        } catch (e: GeneralSecurityException) {
            null // Clé matérielle perdue (restauration) : la clé sera à ressaisir.
        }
    }

    override fun ecrire(cle: String?) {
        if (cle == null) {
            preferences.edit { remove(ALIAS) }
            return
        }
        val cipher = Cipher.getInstance(ALGORITHME)
        cipher.init(Cipher.ENCRYPT_MODE, secret())
        val chiffre = cipher.doFinal(cle.toByteArray())
        val valeur = listOf(cipher.iv, chiffre).joinToString(":") { Base64.encodeToString(it, Base64.NO_WRAP) }
        preferences.edit { putString(ALIAS, valeur) }
    }
}
