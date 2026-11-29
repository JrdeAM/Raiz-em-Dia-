package br.com.skala.app.data

import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Versão de desenvolvimento (emulador/Android Studio): usa um token de teste. Na primeira vez, o
 * Logcat mostra "Enter this debug secret into the allow list..."; cadastre esse token em
 * Firebase > App Check > Apps > Gerenciar tokens de depuração (ver FIREBASE.md).
 */
internal fun instalarAppCheck(app: FirebaseApp = FirebaseApp.getInstance()) {
    FirebaseAppCheck.getInstance(app).installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
}
