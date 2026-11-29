package br.com.skala.app.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction

import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.skala.app.R
import br.com.skala.app.data.SENHA_INICIAL_CLIENTE
import br.com.skala.app.ui.components.DecorCircle
import br.com.skala.app.ui.components.ErrorBanner
import br.com.skala.app.ui.components.LinkButton
import br.com.skala.app.ui.components.PasswordField
import br.com.skala.app.ui.components.PrimaryButton
import br.com.skala.app.ui.components.SkalaLogoHorizontal
import br.com.skala.app.ui.components.TituloDaTela
import br.com.skala.app.ui.theme.SkalaColors
import br.com.skala.app.ui.theme.SkalaTheme

/**
 * Primeiro acesso de uma conta criada pela dona: a cliente entrou com a senha inicial e precisa
 * escolher a dela antes de usar o app. A confirmação do e-mail vem depois, no aviso do Início. Não tem voltar: o único jeito de sair é pelo "Sair".
 */
@Composable
fun TrocarSenhaScreen(
    email: String,
    onTrocar: (novaSenha: String) -> Unit,
    onSair: () -> Unit,
    carregando: Boolean = false,
    erro: String? = null,
) {
    var senha by rememberSaveable { mutableStateOf("") }
    var confirmar by rememberSaveable { mutableStateOf("") }
    var tentouEnviar by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val senhaCurta = senha.length < 8
    val senhaIgualInicial = senha == SENHA_INICIAL_CLIENTE
    val confirmarOk = confirmar == senha && confirmar.isNotEmpty()

    val senhaErro = when {
        !tentouEnviar -> null
        senhaCurta -> stringResource(R.string.erro_senha_curta)
        senhaIgualInicial -> "Escolha uma senha diferente da senha inicial"
        else -> null
    }
    val confirmarErro = if (tentouEnviar && !confirmarOk) stringResource(R.string.erro_senha_diferente) else null

    fun enviar() {
        tentouEnviar = true
        if (!senhaCurta && !senhaIgualInicial && confirmarOk) {
            focusManager.clearFocus()
            onTrocar(senha)
        }
    }

    TelaPrimeiroAcesso {
        TituloDaTela("Crie sua senha")
        Text(
            "Sua conta foi criada pelo salão com uma senha provisória. Para continuar, escolha uma senha só sua para $email.",
            style = MaterialTheme.typography.bodyMedium,
            color = SkalaColors.Muted,
        )
        Spacer(Modifier.height(4.dp))
        PasswordField(
            label = "Nova senha",
            value = senha,
            onValueChange = { senha = it },
            placeholder = stringResource(R.string.cadastro_senha_placeholder),
            errorText = senhaErro,
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
        )
        PasswordField(
            label = stringResource(R.string.campo_confirmar_senha),
            value = confirmar,
            onValueChange = { confirmar = it },
            placeholder = stringResource(R.string.cadastro_confirmar_placeholder),
            errorText = confirmarErro,
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { enviar() }),
        )
        erro?.let { ErrorBanner(it) }
        PrimaryButton(text = "Salvar nova senha", onClick = ::enviar, carregando = carregando)
        Text(
            "Depois enviamos um link para você confirmar seu e-mail.",
            fontSize = 12.sp,
            color = SkalaColors.Muted,
        )
        Spacer(Modifier.height(8.dp))
        LinkButton(text = "Sair", onClick = onSair, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

/** Fundo e cabeçalho da tela de primeiro acesso, no mesmo estilo do cadastro. */
@Composable
private fun TelaPrimeiroAcesso(conteudo: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(SkalaColors.Ivory)) {
        DecorCircle(
            size = 380.dp,
            color = SkalaColors.Blush,
            modifier = Modifier.align(Alignment.TopEnd).offset(x = 160.dp, y = (-210).dp),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SkalaLogoHorizontal(alturaImagem = 44.dp, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            conteudo()
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Trocar senha")
@Composable
private fun TrocarSenhaScreenPreview() {
    SkalaTheme {
        TrocarSenhaScreen(email = "cliente@exemplo.com", onTrocar = {}, onSair = {})
    }
}
