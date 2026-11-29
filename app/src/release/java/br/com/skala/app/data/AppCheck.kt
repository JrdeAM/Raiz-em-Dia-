package br.com.skala.app.data

import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * Versão de release: o Google Play confirma que quem chama o Firebase é o app oficial, instalado
 * pela loja. Scripts e apps modificados ficam sem acesso quando o App Check é exigido no console.
 */
internal fun instalarAppCheck(app: FirebaseApp = FirebaseApp.getInstance()) {
    FirebaseAppCheck.getInstance(app).installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
}
