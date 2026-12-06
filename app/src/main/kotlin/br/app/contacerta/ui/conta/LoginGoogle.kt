package br.app.contacerta.ui.conta

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import timber.log.Timber

/**
 * Pede ao Credential Manager um ID token do Google para o [clientId] "Web" com o [nonceHash] (SHA-256).
 * Retorna `null` se o usuário cancelar ou não houver conta Google disponível.
 */
suspend fun pedirIdTokenGoogle(
    context: Context,
    clientId: String,
    nonceHash: String,
): String? {
    val opcao =
        GetGoogleIdOption
            .Builder()
            .setServerClientId(clientId)
            .setFilterByAuthorizedAccounts(false)
            .setNonce(nonceHash)
            .build()
    val pedido = GetCredentialRequest.Builder().addCredentialOption(opcao).build()
    return try {
        val credencial = CredentialManager.create(context).getCredential(context, pedido).credential
        if (credencial is CustomCredential && credencial.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            GoogleIdTokenCredential.createFrom(credencial.data).idToken
        } else {
            null
        }
    } catch (e: NoCredentialException) {
        Timber.i(e, "Nenhuma conta Google no aparelho")
        null
    } catch (e: GetCredentialException) {
        Timber.i(e, "Login com Google cancelado ou indisponível")
        null
    } catch (e: GoogleIdTokenParsingException) {
        Timber.w(e, "Credencial do Google inválida")
        null
    }
}
