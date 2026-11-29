package br.com.skala.app.data

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp

/** Escolhe onde os dados ficam: no Firebase (com google-services.json) ou só no celular. */
object Repositorios {
    lateinit var auth: AuthRepository
        private set
    lateinit var salao: SalaoRepository
        private set

    /**
     * Liga o modo de teste (contas e dados só no celular) mesmo com o google-services.json no
     * projeto. Útil para testar sem acesso ao Firebase. Deixe false antes de fazer commit.
     */
    private const val FORCAR_MODO_TESTE = false

    /** true quando o app está ligado ao Firebase; false com os dados de teste no celular. */
    var usandoFirebase = false
        private set

    fun iniciar(context: Context) {
        if (::auth.isInitialized) return
        if (!FORCAR_MODO_TESTE && FirebaseApp.getApps(context).isNotEmpty()) {
            // Antes de qualquer acesso ao Auth/Firestore, para todas as chamadas levarem o token
            instalarAppCheck()
            auth = FirebaseAuthRepository()
            salao = FirebaseSalaoRepository()
            usandoFirebase = true
        } else {
            Log.w("Repositorios", "Sem google-services.json: usando os dados de teste guardados no celular")
            FakeAuthRepository.iniciar(context)
            FakeSalaoRepository.iniciar(context)
            auth = FakeAuthRepository
            salao = FakeSalaoRepository
        }
    }
}
