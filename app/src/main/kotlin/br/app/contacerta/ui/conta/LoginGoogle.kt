package br.app.contacerta.ui.conta

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import br.app.contacerta.data.log.RegistroDeEventos
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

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
        RegistroDeEventos.informacao("nenhuma_conta_google_aparelho", e)
        null
    } catch (e: GetCredentialException) {
        RegistroDeEventos.informacao("login_google_cancelado_ou_indisponivel", e)
        null
    } catch (e: GoogleIdTokenParsingException) {
        RegistroDeEventos.aviso("credencial_google_invalida", e)
        null
    }
}
