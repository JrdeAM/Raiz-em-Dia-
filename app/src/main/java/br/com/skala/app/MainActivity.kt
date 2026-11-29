package br.com.skala.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.com.skala.app.avisos.AvisosDoApp
import br.com.skala.app.avisos.WhatsAppSimulado
import br.com.skala.app.ui.components.WhatsAppSimuladoDialog
import br.com.skala.app.data.Agendamento
import br.com.skala.app.data.AuthErro
import br.com.skala.app.data.SENHA_INICIAL_CLIENTE
import br.com.skala.app.data.Usuario
import br.com.skala.app.data.FakeAuthRepository
import br.com.skala.app.data.HorarioIndisponivel
import br.com.skala.app.data.Repositorios
import br.com.skala.app.data.SemConexao
import br.com.skala.app.data.Cliente
import br.com.skala.app.data.ClienteJaCadastrada
import br.com.skala.app.data.DiaFuncionamento
import br.com.skala.app.data.agendamentosForaDoHorario
import br.com.skala.app.data.StatusDia
import br.com.skala.app.data.temServicoDeCabelo
import br.com.skala.app.data.textoDuracao
import br.com.skala.app.data.titulo
import br.com.skala.app.ui.agendamento.AgendamentoViewModel
import br.com.skala.app.ui.auth.AuthViewModel
import br.com.skala.app.ui.cadastro.CadastroScreen
import br.com.skala.app.ui.cliente.AgendamentosScreen
import br.com.skala.app.ui.cliente.CabeloScreen
import br.com.skala.app.ui.cliente.ConfirmarScreen
import br.com.skala.app.ui.cliente.HorarioScreen
import br.com.skala.app.ui.cliente.InicioScreen
import br.com.skala.app.ui.cliente.MeusDadosScreen
import br.com.skala.app.ui.cliente.PerfilScreen
import br.com.skala.app.ui.cliente.ServicosScreen
import br.com.skala.app.ui.dona.AgendaScreen
import br.com.skala.app.ui.dona.AvisoConflitoDialog
import br.com.skala.app.ui.dona.ClientesScreen
import br.com.skala.app.ui.dona.NovaClienteScreen
import br.com.skala.app.ui.dona.formatarCelular
import br.com.skala.app.ui.dona.EditarDiaScreen
import br.com.skala.app.ui.dona.HorariosScreen
import br.com.skala.app.ui.login.LoginCelularScreen
import br.com.skala.app.ui.login.TrocarSenhaScreen
import br.com.skala.app.ui.login.LoginScreen
import br.com.skala.app.ui.components.isEmailValido
import br.com.skala.app.ui.navegacao.BarraInferior
import br.com.skala.app.ui.navegacao.Rotas
import br.com.skala.app.ui.navegacao.itensCliente
import br.com.skala.app.ui.navegacao.itensDona
import br.com.skala.app.ui.theme.SkalaTheme
import java.time.LocalDate
import java.time.LocalDateTime

class MainActivity : ComponentActivity() {
    /** true quando o app foi aberto tocando num lembrete: vai direto para Meus agendamentos. */
    private var abrirAgendamentos by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Escolhe o banco (Firebase, ou dados de teste no celular) antes de montar as telas
        Repositorios.iniciar(this)
        AvisosDoApp.iniciar(this)
        if (savedInstanceState == null) lerIntent(intent)
        // O app é sempre claro, então os ícones da barra de status ficam escuros.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            SkalaTheme {
                SkalaApp(
                    abrirAgendamentos = abrirAgendamentos,
                    onAgendamentosAbertos = { abrirAgendamentos = false },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        lerIntent(intent)
    }

    private fun lerIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_ABRIR_AGENDAMENTOS, false) == true) abrirAgendamentos = true
    }

    companion object {
        const val EXTRA_ABRIR_AGENDAMENTOS = "abrir_agendamentos"
    }
}

private const val DURACAO_MS = 300

// Telas do fluxo deslizam para os lados; trocar de aba ou entrar/sair usa fade.
private typealias Entrada = AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition
private typealias Saida = AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition

private val abas = (itensCliente + itensDona).map { it.rota }.toSet() + Rotas.LOGIN

private fun AnimatedContentTransitionScope<NavBackStackEntry>.trocaDeAba() =
    initialState.destination.route in abas && targetState.destination.route in abas

private val entrar: Entrada = {
    if (trocaDeAba()) fadeIn(tween(DURACAO_MS)) else slideIntoContainer(SlideDirection.Start, tween(DURACAO_MS))
}
private val sair: Saida = {
    if (trocaDeAba()) fadeOut(tween(DURACAO_MS)) else slideOutOfContainer(SlideDirection.Start, tween(DURACAO_MS))
}
private val voltarEntrando: Entrada = { slideIntoContainer(SlideDirection.End, tween(DURACAO_MS)) }
private val voltarSaindo: Saida = { slideOutOfContainer(SlideDirection.End, tween(DURACAO_MS)) }

/** Vai para `rota` limpando a pilha, para o botão voltar não retornar ao login/painel anterior. */
private fun NavHostController.irLimpandoPilha(rota: String) {
    navigate(rota) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

/** Troca de aba da barra inferior sem empilhar telas. */
private fun NavHostController.irParaAba(rota: String, inicio: String) {
    navigate(rota) {
        popUpTo(inicio) { saveState = true }
        launchSingleTop = true
        restoreState = rota != Rotas.SERVICOS
    }
}

/** Telas por onde se chega antes de entrar de vez no app (login, cadastro e primeiro acesso). */
private val rotasDeEntrada = setOf(
    Rotas.LOGIN, Rotas.CADASTRO, Rotas.LOGIN_CELULAR, Rotas.TROCAR_SENHA,
)

/**
 * Para onde o usuário vai depois de entrar. Conta criada pela dona passa antes pela troca da senha
 * inicial; a confirmação do e-mail fica no aviso do Início, como para quem se cadastra pelo app.
 */
private fun destinoDe(usuario: Usuario): String = when {
    usuario.ehDona -> Rotas.DONA_AGENDA
    usuario.precisaTrocarSenha -> Rotas.TROCAR_SENHA
    else -> Rotas.INICIO
}

/** Mudança de horário esperando a dona confirmar, porque deixa clientes agendadas fora do expediente. */
private class MudancaPendente(val conflitos: List<Agendamento>, val salvar: () -> Unit)

@Composable
fun SkalaApp(
    abrirAgendamentos: Boolean = false,
    onAgendamentosAbertos: () -> Unit = {},
    authViewModel: AuthViewModel = viewModel(),
    agendamentoViewModel: AgendamentoViewModel = viewModel(),
) {
    val nav = rememberNavController()
    val auth by authViewModel.estado.collectAsStateWithLifecycle()
    val fluxo by agendamentoViewModel.estado.collectAsStateWithLifecycle()
    val repositorio = agendamentoViewModel.repositorio
    val dias by repositorio.dias.collectAsStateWithLifecycle()
    val agendamentos by repositorio.agendamentos.collectAsStateWithLifecycle()
    val dadosSalao by repositorio.dadosSalao.collectAsStateWithLifecycle()
    val clientes by repositorio.clientes.collectAsStateWithLifecycle()
    val avisosDona by repositorio.avisosDona.collectAsStateWithLifecycle()
    val rotaAtual = nav.currentBackStackEntryAsState().value?.destination?.route
    val context = LocalContext.current
    val erro = auth.erro?.let { stringResource(it) }
    val usuario = auth.usuario

    fun aviso(texto: String) = Toast.makeText(context, texto, Toast.LENGTH_SHORT).show()
    fun avisoLongo(texto: String) = Toast.makeText(context, texto, Toast.LENGTH_LONG).show()
    fun dia(data: LocalDate) = dias[data] ?: DiaFuncionamento(data)
    fun proximasSemanas(base: DiaFuncionamento) = (1L..4L).map { base.copy(data = base.data.plusWeeks(it)) }

    // Android 13+: a permissão de notificação é pedida quando a cliente confirma o primeiro horário.
    val pedirPermissaoNotificacao = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun pedirNotificacoesSePreciso() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) pedirPermissaoNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    var mudancaPendente by remember { mutableStateOf<MudancaPendente?>(null) }
    var diaCopiado by remember { mutableStateOf<DiaFuncionamento?>(null) }
    var erroNovaCliente by remember { mutableStateOf<String?>(null) }
    // Cliente com e-mail ainda não confirmado não agenda (vale para quem se cadastrou pelo app e para
    // conta criada pela dona). Quem entrou pelo celular não tem e-mail; a dona reserva para qualquer uma.
    val precisaConfirmarParaAgendar =
        usuario != null && !usuario.ehDona && usuario.email.isNotEmpty() && !usuario.emailConfirmado
    var avisoConfirmarParaAgendar by remember { mutableStateOf(false) }

    /** true se a cliente pode seguir para agendar; se não, mostra o aviso para confirmar o e-mail. */
    fun podeAgendar(): Boolean {
        if (precisaConfirmarParaAgendar) avisoConfirmarParaAgendar = true
        return !precisaConfirmarParaAgendar
    }
    // Quando a dona está reservando para uma cliente, o fluxo de agendamento volta para o painel dela.
    val donaReservando = usuario?.ehDona == true
    val nomeParaCliente = fluxo.paraCliente?.nome.takeIf { donaReservando }

    /** A dona escolhe a cliente e entra no mesmo fluxo de agendamento da cliente. */
    fun reservarPara(cliente: Cliente) {
        agendamentoViewModel.iniciarParaCliente(cliente)
        nav.navigate(Rotas.SERVICOS)
    }

    /** Salva os dias; se alguma cliente já agendada ficar com o salão fechado, pergunta antes. */
    fun salvarDias(novos: List<DiaFuncionamento>, depois: () -> Unit) {
        val salvar = {
            novos.forEach(repositorio::salvarDia)
            depois()
        }
        val conflitos = novos.flatMap { it.agendamentosForaDoHorario(agendamentos) }
        if (conflitos.isEmpty()) salvar() else mudancaPendente = MudancaPendente(conflitos, salvar)
    }

    // Login ou cadastro deram certo: a dona vai para o painel, a cliente para o Início (ou, se a
    // conta foi criada pela dona, primeiro para a troca de senha e a confirmação do e-mail).
    LaunchedEffect(usuario) {
        // Passa a acompanhar só os dados que este usuário pode ver (ou limpa tudo ao sair)
        repositorio.conectar(usuario)
        val rota = nav.currentDestination?.route
        if (usuario != null && !usuario.ehDona) {
            repositorio.registrarClienteDoApp(Cliente(usuario.nome, usuario.celular, usuario.email))
        }
        if (usuario != null && rota in rotasDeEntrada) {
            val destino = destinoDe(usuario)
            if (rota != destino) nav.irLimpandoPilha(destino)
        }
    }

    // Cliente logada: os horários dela que ainda não têm lembrete neste celular (como os que a
    // dona marcou por ela) ganham as notificações.
    LaunchedEffect(usuario, agendamentos, dadosSalao) {
        if (usuario != null && !usuario.ehDona) {
            AvisosDoApp.sincronizarCliente(Cliente(usuario.nome, usuario.celular, usuario.email), agendamentos, dadosSalao)
        }
    }

    // Tocou num lembrete: com a cliente logada, abre Meus agendamentos (se não, espera o login).
    LaunchedEffect(abrirAgendamentos, usuario) {
        if (!abrirAgendamentos || usuario == null || usuario.precisaTrocarSenha) return@LaunchedEffect
        if (!usuario.ehDona) nav.irParaAba(Rotas.AGENDAMENTOS, Rotas.INICIO)
        onAgendamentosAbertos()
    }

    Scaffold(
        containerColor = br.com.skala.app.ui.theme.SkalaColors.Ivory,
        bottomBar = {
            when (rotaAtual) {
                in itensCliente.map { it.rota }.takeIf { !donaReservando }.orEmpty() -> BarraInferior(itensCliente, rotaAtual) { rota ->
                    if (rota != Rotas.SERVICOS) {
                        nav.irParaAba(rota, Rotas.INICIO)
                    } else if (podeAgendar()) {
                        agendamentoViewModel.iniciar()
                        nav.irParaAba(rota, Rotas.INICIO)
                    }
                }
                in itensDona.map { it.rota } -> BarraInferior(itensDona, rotaAtual) { rota -> nav.irParaAba(rota, Rotas.DONA_AGENDA) }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Rotas.LOGIN,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            enterTransition = entrar,
            exitTransition = sair,
            popEnterTransition = voltarEntrando,
            popExitTransition = voltarSaindo,
        ) {
            composable(Rotas.LOGIN) {
                LoginScreen(
                    onLogin = authViewModel::entrar,
                    onCriarConta = {
                        authViewModel.limparErro()
                        nav.navigate(Rotas.CADASTRO)
                    },
                    onEsqueciSenha = { email ->
                        if (!email.isEmailValido()) {
                            aviso(context.getString(R.string.senha_informe_email))
                        } else {
                            authViewModel.recuperarSenha(email) { ok ->
                                aviso(context.getString(if (ok) R.string.senha_email_enviado else R.string.erro_generico))
                            }
                        }
                    },
                    onEntrarComCelular = {
                        authViewModel.limparErro()
                        authViewModel.trocarNumero()
                        nav.navigate(Rotas.LOGIN_CELULAR)
                    },
                    carregando = auth.carregando || auth.restaurando,
                    erro = erro,
                )
            }
            composable(Rotas.LOGIN_CELULAR) {
                LoginCelularScreen(
                    etapa = auth.etapaCelular,
                    celularDoCodigo = auth.celularDoCodigo,
                    onEnviarCodigo = { celular ->
                        context.findActivity()?.let { authViewModel.enviarCodigo(celular, it) }
                    },
                    onConfirmarCodigo = authViewModel::confirmarCodigo,
                    onConcluir = authViewModel::concluirCadastroCelular,
                    onTrocarNumero = authViewModel::trocarNumero,
                    onVoltar = {
                        authViewModel.limparErro()
                        nav.popBackStack()
                    },
                    carregando = auth.carregando,
                    erro = erro,
                    codigoTeste = FakeAuthRepository.CODIGO_TESTE.takeIf { !Repositorios.usandoFirebase },
                )
            }
            composable(Rotas.CADASTRO) {
                val voltar = {
                    authViewModel.limparErro()
                    nav.popBackStack()
                    Unit
                }
                CadastroScreen(
                    onCadastrar = authViewModel::cadastrar,
                    onVoltar = voltar,
                    onEntrar = voltar,
                    onAbrirTermos = { aviso(context.getString(R.string.aviso_em_breve)) },
                    onAbrirPrivacidade = { aviso(context.getString(R.string.aviso_em_breve)) },
                    carregando = auth.carregando,
                    erro = erro,
                )
            }

            // ---------- Primeiro acesso (conta criada pela dona) ----------
            composable(Rotas.TROCAR_SENHA) {
                val u = usuario ?: return@composable
                TrocarSenhaScreen(
                    email = u.email,
                    onTrocar = authViewModel::trocarSenhaInicial,
                    onSair = {
                        authViewModel.sair()
                        nav.irLimpandoPilha(Rotas.LOGIN)
                    },
                    carregando = auth.carregando,
                    erro = erro,
                )
            }
            // ---------- Cliente ----------
            composable(Rotas.INICIO) {
                val u = usuario ?: return@composable
                // Ao voltar para o Início, confere sozinho se a cliente já clicou no link do e-mail
                LaunchedEffect(u.uid, u.emailConfirmado) {
                    if (!u.emailConfirmado) authViewModel.conferirEmailConfirmado()
                }
                val agora = LocalDateTime.now()
                val proximo = agendamentos
                    .filter { it.eDe(Cliente(u.nome, u.celular, u.email)) && it.status == br.com.skala.app.data.StatusAgendamento.CONFIRMADO }
                    .filter { LocalDateTime.of(it.data, it.inicio).isAfter(agora) }
                    .minByOrNull { LocalDateTime.of(it.data, it.inicio) }
                InicioScreen(
                    nome = u.nome,
                    proximo = proximo,
                    onAgendar = {
                        if (podeAgendar()) {
                            agendamentoViewModel.iniciar()
                            nav.irParaAba(Rotas.SERVICOS, Rotas.INICIO)
                        }
                    },
                    onAtalho = { servicoId, categoria ->
                        if (podeAgendar()) {
                            agendamentoViewModel.iniciar(repositorio.servicos.firstOrNull { it.id == servicoId }, categoria)
                            nav.irParaAba(Rotas.SERVICOS, Rotas.INICIO)
                        }
                    },
                    onVerHorarios = { nav.irParaAba(Rotas.AGENDAMENTOS, Rotas.INICIO) },
                    onPerfil = { nav.irParaAba(Rotas.PERFIL, Rotas.INICIO) },
                    emailParaConfirmar = u.email.takeIf { !u.emailConfirmado && it.isNotEmpty() },
                    onReenviarConfirmacao = {
                        authViewModel.reenviarConfirmacaoEmail { ok ->
                            aviso(if (ok) "Link enviado para ${u.email}" else context.getString(R.string.erro_generico))
                        }
                    },
                    onJaConfirmei = {
                        authViewModel.conferirEmailConfirmado { ok ->
                            aviso(if (ok) "E-mail confirmado!" else "Ainda não confirmado. Abra o link que enviamos para ${u.email}.")
                        }
                    },
                )
            }
            composable(Rotas.SERVICOS) {
                ServicosScreen(
                    servicos = repositorio.servicos,
                    categoriaInicial = fluxo.categoria,
                    selecionadosIniciais = fluxo.servicos.map { it.id },
                    onVoltar = {
                        if (donaReservando) nav.popBackStack() else nav.irParaAba(Rotas.INICIO, Rotas.INICIO)
                    },
                    onContinuar = { marcados ->
                        agendamentoViewModel.escolherServicos(marcados)
                        nav.navigate(if (marcados.temServicoDeCabelo) Rotas.CABELO else Rotas.HORARIO)
                    },
                    paraCliente = nomeParaCliente,
                )
            }
            composable(Rotas.CABELO) {
                val deCabelo = fluxo.servicos.filter { it.dependeDoCabelo }
                if (deCabelo.isEmpty()) return@composable
                CabeloScreen(
                    servicosDeCabelo = deCabelo,
                    cabelo = fluxo.cabelo,
                    tempoEstimado = textoDuracao(fluxo.duracaoMin),
                    onAlterar = agendamentoViewModel::atualizarCabelo,
                    onVoltar = { nav.popBackStack() },
                    onContinuar = { nav.navigate(Rotas.HORARIO) },
                    paraCliente = nomeParaCliente,
                )
            }
            composable(Rotas.HORARIO) {
                val servicos = fluxo.servicos
                if (servicos.isEmpty()) return@composable
                val comCabelo = servicos.temServicoDeCabelo
                val minutos = fluxo.duracaoMin
                HorarioScreen(
                    resumoServicos = "${servicos.titulo} · ${textoDuracao(minutos)}",
                    passo = if (comCabelo) 3 else 2,
                    totalPassos = if (comCabelo) 4 else 3,
                    dataSelecionada = fluxo.data,
                    horaSelecionada = fluxo.hora,
                    // ler `dias` e `agendamentos` aqui faz a tela atualizar quando a dona muda a agenda
                    statusDia = { d -> dia(d).status },
                    horariosLivres = { d -> agendamentos.size; repositorio.horariosLivres(d, minutos, fluxo.remarcandoId) },
                    onEscolherData = agendamentoViewModel::escolherData,
                    onEscolherHora = agendamentoViewModel::escolherHora,
                    onVoltar = { nav.popBackStack() },
                    onContinuar = { nav.navigate(Rotas.CONFIRMAR) },
                    paraCliente = nomeParaCliente,
                )
            }
            composable(Rotas.CONFIRMAR) {
                val servicos = fluxo.servicos
                val data = fluxo.data
                val hora = fluxo.hora
                val u = usuario
                // Se o cabelo foi editado e o horário deixou de caber, volta para escolher outro
                if (servicos.isNotEmpty() && data != null && hora == null) {
                    LaunchedEffect(Unit) { nav.popBackStack(Rotas.HORARIO, inclusive = false) }
                }
                if (servicos.isEmpty() || data == null || hora == null || u == null) return@composable
                val comCabelo = servicos.temServicoDeCabelo
                ConfirmarScreen(
                    servicos = servicos,
                    data = data,
                    hora = hora,
                    cabelo = fluxo.cabelo,
                    observacao = fluxo.observacao,
                    passo = if (comCabelo) 4 else 3,
                    totalPassos = if (comCabelo) 4 else 3,
                    remarcando = fluxo.remarcandoId != null,
                    onObservacao = agendamentoViewModel::atualizarObservacao,
                    onEditarCabelo = { nav.navigate(Rotas.CABELO) },
                    onAlterarHorario = { nav.popBackStack(Rotas.HORARIO, inclusive = false) },
                    onVoltar = { nav.popBackStack() },
                    confirmando = fluxo.confirmando,
                    motivo = fluxo.motivo.takeIf { donaReservando && fluxo.remarcandoId != null },
                    onMotivo = agendamentoViewModel::atualizarMotivo,
                    onConfirmar = aoConfirmar@{
                        // Última trava: nenhum caminho chega aqui sem o e-mail confirmado
                        if (!donaReservando && !podeAgendar()) return@aoConfirmar
                        val paraCliente = fluxo.paraCliente
                        val remarcou = fluxo.remarcandoId != null
                        agendamentoViewModel.confirmar(u) { resultado ->
                            resultado.onFailure { e ->
                                aviso(
                                    when (e) {
                                        is HorarioIndisponivel -> "Esse horário acabou de ser ocupado. Escolha outro."
                                        is SemConexao -> context.getString(R.string.erro_sem_conexao)
                                        else -> context.getString(R.string.erro_generico)
                                    },
                                )
                            }
                            if (resultado.isFailure) return@confirmar
                            if (donaReservando && paraCliente != null) {
                                aviso(if (remarcou) "Horário de ${paraCliente.nome} remarcado" else "Horário reservado para ${paraCliente.nome}")
                                nav.navigate(Rotas.DONA_AGENDA) {
                                    popUpTo(Rotas.DONA_AGENDA) { inclusive = true }
                                    launchSingleTop = true
                                }
                            } else {
                                aviso("Horário confirmado!")
                                pedirNotificacoesSePreciso()
                                nav.navigate(Rotas.AGENDAMENTOS) {
                                    popUpTo(Rotas.INICIO)
                                    launchSingleTop = true
                                }
                            }
                        }
                    },
                    paraCliente = nomeParaCliente,
                )
            }
            composable(Rotas.AGENDAMENTOS) {
                val u = usuario ?: return@composable
                AgendamentosScreen(
                    agendamentos = agendamentos.filter { it.eDe(Cliente(u.nome, u.celular, u.email)) },
                    onRemarcar = {
                        if (podeAgendar()) {
                            agendamentoViewModel.remarcar(it)
                            nav.navigate(Rotas.HORARIO)
                        }
                    },
                    onCancelar = {
                        agendamentoViewModel.cancelar(it, pelaCliente = true)
                        aviso("Horário cancelado")
                    },
                    onAgendarDeNovo = {
                        if (podeAgendar()) {
                            agendamentoViewModel.repetir(it)
                            nav.navigate(if (it.servicos.temServicoDeCabelo) Rotas.CABELO else Rotas.HORARIO)
                        }
                    },
                )
            }
            composable(Rotas.PERFIL) {
                val u = usuario ?: return@composable
                PerfilScreen(
                    usuario = u,
                    salao = dadosSalao,
                    onHistorico = { nav.irParaAba(Rotas.AGENDAMENTOS, Rotas.INICIO) },
                    onMeusDados = { nav.navigate(Rotas.MEUS_DADOS) },
                    onSair = {
                        authViewModel.sair()
                        agendamentoViewModel.iniciar()
                        nav.irLimpandoPilha(Rotas.LOGIN)
                    },
                )
            }

            // ---------- Dona do salão ----------
            composable(Rotas.DONA_AGENDA) {
                AgendaScreen(
                    dia = ::dia,
                    agendamentos = agendamentos,
                    onAjustarDia = { nav.navigate(Rotas.donaDia(it)) },
                    avisos = avisosDona,
                    onMarcarAvisosLidos = repositorio::marcarAvisosLidos,
                    onRemarcar = { a, motivo ->
                        agendamentoViewModel.remarcarParaCliente(a, motivo)
                        nav.navigate(Rotas.HORARIO)
                    },
                    onCancelar = { a, motivo ->
                        agendamentoViewModel.cancelar(a, pelaCliente = false, motivo = motivo)
                        aviso("Horário de ${a.clienteNome} cancelado")
                    },
                )
            }
            composable(Rotas.DONA_CLIENTES) {
                ClientesScreen(
                    clientes = clientes,
                    agendamentos = agendamentos,
                    onNovaCliente = {
                        erroNovaCliente = null
                        nav.navigate(Rotas.DONA_NOVA_CLIENTE)
                    },
                    onReservar = ::reservarPara,
                )
            }
            composable(Rotas.DONA_NOVA_CLIENTE) {
                NovaClienteScreen(
                    erro = erroNovaCliente,
                    onVoltar = { nav.popBackStack() },
                    onSalvar = { cliente, reservar ->
                        repositorio.cadastrarCliente(cliente)
                            .onSuccess {
                                erroNovaCliente = null
                                aviso("${it.nome} cadastrada")
                                nav.popBackStack()
                                if (reservar) reservarPara(it)
                                // Com e-mail, cria também a conta dela no app (senha inicial padrão)
                                if (it.email.isNotEmpty()) {
                                    authViewModel.criarContaParaCliente(it) { r ->
                                        r.onSuccess {
                                            avisoLongo("Conta criada para ${cliente.email}. Senha inicial: $SENHA_INICIAL_CLIENTE")
                                        }.onFailure { e ->
                                            avisoLongo(
                                                if (e is AuthErro.EmailJaCadastrado) {
                                                    "${cliente.email} já tem conta no app: ela entra com a senha dela."
                                                } else {
                                                    "Cliente salva, mas não foi possível criar a conta no app."
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            .onFailure { e ->
                                erroNovaCliente = if (e is ClienteJaCadastrada) {
                                    "O celular ${formatarCelular(e.existente.celular)} já é de ${e.existente.nome}."
                                } else {
                                    "Não foi possível cadastrar. Tente de novo."
                                }
                            }
                    },
                )
            }
            composable(Rotas.DONA_HORARIOS) {
                HorariosScreen(
                    dia = ::dia,
                    onEditarDia = { nav.navigate(Rotas.donaDia(it)) },
                    onRepetirSemanas = { d ->
                        salvarDias(proximasSemanas(dia(d))) { aviso("Repetido nas próximas 4 semanas") }
                    },
                    onFecharDia = { d ->
                        salvarDias(listOf(dia(d).copy(status = StatusDia.FECHADO))) { aviso("Dia fechado") }
                    },
                    diaCopiado = diaCopiado,
                    onCopiarDia = { d ->
                        diaCopiado = dia(d)
                        aviso("Horário copiado. Escolha o dia e toque em Colar aqui")
                    },
                    onColarDia = { d ->
                        val copia = diaCopiado ?: return@HorariosScreen
                        salvarDias(listOf(copia.copy(data = d))) { aviso("Horários colados") }
                    },
                    onLimparCopia = { diaCopiado = null },
                )
            }
            composable(Rotas.DONA_DIA) { entrada ->
                val data = entrada.arguments?.getString("data")?.let(LocalDate::parse) ?: return@composable
                EditarDiaScreen(
                    diaInicial = dia(data),
                    onVoltar = { nav.popBackStack() },
                    onSalvar = { novo, repetir ->
                        salvarDias(listOf(novo) + if (repetir) proximasSemanas(novo) else emptyList()) {
                            aviso(if (repetir) "Dia salvo e repetido" else "Dia salvo")
                            nav.popBackStack()
                        }
                    },
                )
            }
            composable(Rotas.MEUS_DADOS) {
                val u = usuario ?: return@composable
                MeusDadosScreen(
                    usuario = u,
                    salao = dadosSalao,
                    onVoltar = { nav.popBackStack() },
                    onSalvar = { nome, celular, salao ->
                        authViewModel.atualizarDados(nome, celular) { ok ->
                            aviso(if (ok) "Dados salvos" else context.getString(R.string.erro_generico))
                        }
                        salao?.let(repositorio::salvarDadosSalao)
                        nav.popBackStack()
                    },
                )
            }
            composable(Rotas.DONA_PERFIL) {
                val u = usuario ?: return@composable
                PerfilScreen(
                    usuario = u,
                    salao = dadosSalao,
                    onHistorico = { nav.irParaAba(Rotas.DONA_HORARIOS, Rotas.DONA_AGENDA) },
                    onMeusDados = { nav.navigate(Rotas.MEUS_DADOS) },
                    onSair = {
                        authViewModel.sair()
                        agendamentoViewModel.iniciar()
                        nav.irLimpandoPilha(Rotas.LOGIN)
                    },
                )
            }
        }
    }

    // WhatsApp ainda simulado: a mensagem que a cliente receberia aparece na tela, uma por vez
    val whatsSimulados by WhatsAppSimulado.mensagens.collectAsStateWithLifecycle()
    whatsSimulados.firstOrNull()?.let { m -> WhatsAppSimuladoDialog(m, onOk = WhatsAppSimulado::dispensar) }

    // Cliente tentou agendar sem ter confirmado o e-mail
    if (avisoConfirmarParaAgendar && usuario != null) {
        AlertDialog(
            onDismissRequest = { avisoConfirmarParaAgendar = false },
            title = { Text("Confirme seu e-mail para agendar") },
            text = {
                Text(
                    "Enviamos um link para ${usuario.email}. Toque nele para confirmar e depois em " +
                        "\"Já confirmei\". Se não encontrar, olhe também a caixa de spam.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    authViewModel.conferirEmailConfirmado { ok ->
                        if (ok) {
                            avisoConfirmarParaAgendar = false
                            aviso("E-mail confirmado! Já pode agendar.")
                        } else {
                            aviso("Ainda não confirmado. Abra o link que enviamos para ${usuario.email}.")
                        }
                    }
                }) { Text("Já confirmei") }
            },
            dismissButton = {
                TextButton(onClick = {
                    authViewModel.reenviarConfirmacaoEmail { ok ->
                        aviso(if (ok) "Link enviado para ${usuario.email}" else context.getString(R.string.erro_generico))
                    }
                }) { Text("Reenviar e-mail") }
            },
        )
    }

    mudancaPendente?.let { m ->
        AvisoConflitoDialog(
            conflitos = m.conflitos,
            onAjustar = { mudancaPendente = null },
            onRemarcar = { a ->
                // A mudança do dia fica para depois: primeiro a cliente ganha um horário novo
                mudancaPendente = null
                agendamentoViewModel.remarcarParaCliente(a)
                nav.navigate(Rotas.HORARIO)
            },
            onSalvarMesmoAssim = {
                mudancaPendente = null
                m.salvar()
            },
        )
    }
}

/** A Activity por trás do Context do Compose (o login pelo celular precisa dela para o SMS). */
private tailrec fun android.content.Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
