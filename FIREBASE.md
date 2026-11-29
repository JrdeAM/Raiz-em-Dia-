# Banco de dados (Firebase)

O Skala usa o **Firebase Authentication** (contas) e o **Cloud Firestore** (dados).

## Situação atual (projeto `skala-a38ca`)

- [x] App Android `br.com.skala.app` registrado, com SHA-1 e SHA-256 da chave de **debug** desta máquina.
- [x] `app/google-services.json` no projeto.
- [x] Login por **e-mail/senha** ativo.
- [x] Firestore em `southamerica-east1` com as regras de [`firestore.rules`](firestore.rules) publicadas.
- [ ] Login por **telefone**: desligado (ativar no passo 2 abaixo; até lá o botão de celular dá erro).
- [ ] **TTL de 60 dias**: exige o plano Blaze. Enquanto isso, quem apaga é o próprio app (passo 5, item 2).
- [x] **Conta da dona**: `donaskala@gmail.com`, já definida em `config/salao.donaUid`. O endereço e o
  WhatsApp ainda são os de exemplo: a dona corrige em "Meus dados" no app.
- [ ] Para gerar o APK de **release**, cadastrar também o SHA-1/SHA-256 da chave de release.
- [ ] **Publicar as regras novas** de [`firestore.rules`](firestore.rules) (veja a seção 6).
- [ ] **App Check**: registrar o app e o token de depuração, depois exigir (seção 7).
- [ ] **Restringir a chave de API** ao app Android (seção 8).

- **Sem** o arquivo `app/google-services.json`, o app continua funcionando só com os dados de teste
  guardados no celular (contas `cliente@skala.com` e `dona@skala.com`, senha `skala123`; no login
  pelo celular o código é sempre `123456`).
- **Com** o arquivo, o app passa a usar o Firebase sozinho (veja `Repositorios.kt`).

## 1. Criar o projeto

1. Em <https://console.firebase.google.com>, crie um projeto.
2. Adicione um app Android com o pacote **`br.com.skala.app`**.
3. Cadastre as impressões digitais **SHA-1 e SHA-256** do app (elas são obrigatórias para o login
   pelo celular). Para a chave de debug:
   ```bash
   keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android
   ```
4. Baixe o `google-services.json` e coloque em `app/google-services.json`.

## 2. Ligar o login

Em **Authentication > Método de login**, ative:

- **E-mail/senha**
- **Telefone**: o envio de SMS é cobrado por mensagem e exige o plano **Blaze** (pago conforme o uso).
  Para testar sem gastar, cadastre **números de teste** (ex.: `+55 11 91234-5678` com o código
  `123456`) na mesma tela: eles não enviam SMS.

Em **Authentication > Modelos**, dá para traduzir o e-mail de "Esqueci minha senha" para português.

## 3. Criar o banco

1. Em **Firestore Database**, crie o banco (região `southamerica-east1`, São Paulo).
2. Publique as regras de acesso: copie o conteúdo de [`firestore.rules`](firestore.rules) para a aba
   **Regras**, ou use a CLI: `firebase deploy --only firestore:rules`.

## 4. Definir a conta da dona

1. Abra o app e crie a conta da dona normalmente (Criar conta).
2. Em **Authentication > Usuários**, copie o **UID** dela.
3. Em **Firestore**, crie a coleção `config` com o documento `salao` e os campos:

   | campo      | tipo   | valor                         |
   |------------|--------|-------------------------------|
   | `donaUid`  | string | o UID copiado                 |
   | `nome`     | string | nome do salão                 |
   | `endereco` | string | endereço                      |
   | `whatsapp` | string | só dígitos, ex.: `11934567890` |

4. Saia e entre de novo no app com a conta da dona: o painel dela abre.

O `donaUid` só pode ser alterado pelo console (as regras impedem que alguém se torne dona pelo app).

## 5. Apagar automaticamente depois de 60 dias

Agendamentos, avisos, horários ocupados e dias de funcionamento têm o campo **`apagarEm`**: a data
(60 dias depois do dia do horário) em que podem ser apagados. Há duas proteções:

1. **TTL do Firestore** (recomendado): o próprio Firebase apaga os documentos vencidos, sem depender
   do app. Em **Firestore > Time-to-live (TTL)**, crie uma política com o campo `apagarEm` para cada
   grupo de coleções: `agendamentos`, `avisos`, `ocupacoes` e `dias`. Ou pela linha de comando:
   ```bash
   for c in agendamentos avisos ocupacoes dias; do
     gcloud firestore fields ttls update apagarEm --collection-group=$c --enable-ttl
   done
   ```
   O Firebase apaga em até ~24 h depois do vencimento.
2. **Limpeza pelo app**: sempre que a dona entra, o app apaga o que já venceu
   (`FirebaseSalaoRepository.apagarAntigos`). Funciona mesmo sem a política de TTL.

Para mudar o prazo, altere `DIAS_GUARDADOS` em `data/Salao.kt`.

## 6. Regras de segurança e confirmação de e-mail

As regras em [`firestore.rules`](firestore.rules) só valem depois de publicadas (Firestore > Regras,
ou `firebase deploy --only firestore:rules`). Antes de publicar, dá para testar no **Rules Playground**
da mesma aba.

- Horários marcados pela dona usando o **e-mail** da cliente só aparecem para contas com o e-mail
  **confirmado**. O app manda o link no cadastro e mostra um aviso no Início com "Reenviar e-mail"
  e "Já confirmei".
- Para traduzir o e-mail de confirmação: **Authentication > Modelos > Verificação de endereço de e-mail**.
- **Agendar exige e-mail confirmado:** a cliente que entrou por e-mail (cadastro pelo app ou conta criada
  pela dona) só marca ou remarca horário depois de confirmar o e-mail. O app mostra um aviso com
  "Reenviar e-mail" e "Já confirmei", e a regra de `agendamentos` recusa no servidor. Quem entrou pelo
  celular (SMS) e a dona não são afetadas.
- **Conta criada pela dona:** na tela **Nova cliente**, se a dona informar o e-mail, o app cria a conta
  da cliente com a senha inicial `SENHA_INICIAL_CLIENTE` (em `data/AuthRepository.kt`) e grava
  `contasCriadasPelaDona/{uid}` com `trocarSenha: true`. No primeiro acesso a cliente é levada para
  **Crie sua senha**; depois entra no app e vê no Início o mesmo aviso de confirmação de e-mail de
  quem se cadastra pelo app (com "Reenviar e-mail" e "Já confirmei"). A conta é criada
  numa segunda instância do Firebase (`criarContasDeClientes`) para a dona não perder o login dela.

## 7. App Check (só o app oficial acessa o banco)

O app já envia o token do App Check (`data/AppCheck.kt`: Play Integrity no release, token de teste no debug).

1. Em **App Check > Apps**, registre o app Android com o provedor **Play Integrity** (precisa do
   SHA-256 da chave de release, e o app publicado no Google Play, mesmo que em teste interno).
2. Rode o app de **debug** uma vez e procure no Logcat a linha
   `Enter this debug secret into the allow list in the Firebase Console`. Copie o token e cadastre em
   **App Check > Apps > (menu ⋮) > Gerenciar tokens de depuração**. Não compartilhe esse token.
   Quando a dona criar a primeira conta de cliente, o Logcat pode mostrar **um segundo token** (da
   instância `criarContasDeClientes`): cadastre esse também.
3. Acompanhe as métricas em **App Check > APIs** por alguns dias. Quando quase todas as chamadas
   estiverem "verificadas", clique em **Aplicar** para o **Cloud Firestore** e o **Authentication**.

Com o App Check exigido, scripts e apps modificados não conseguem mais ler nem gravar no banco, nem
burlar a conferência de horário livre. A proteção total contra duas reservas no mesmo horário, mesmo
vinda de alguém usando o app oficial de forma maliciosa, exige uma Cloud Function (plano Blaze).

## 8. Restringir a chave de API

A chave do `google-services.json` vai dentro do app (isso é normal), mas deve funcionar só nele:

1. Em <https://console.cloud.google.com/apis/credentials> (mesmo projeto), abra a chave
   **Android key (auto created by Firebase)**.
2. Em **Restrições do aplicativo**, escolha **Apps Android** e adicione o pacote `br.com.skala.app`
   com o SHA-1 da chave de **debug** e o da de **release**.
3. Em **Restrições de API**, deixe só as APIs que o app usa: Identity Toolkit API, Token Service API,
   Cloud Firestore API, Firebase App Check API e Firebase Installations API. Depois, teste o login
   e um agendamento; se algo parar, o Logcat mostra qual API foi bloqueada.

## Como os dados ficam organizados

| coleção            | o que guarda                                             | quem lê            |
|--------------------|----------------------------------------------------------|--------------------|
| `usuarios/{uid}`   | nome, e-mail e celular de cada conta                      | a própria pessoa e a dona |
| `config/salao`     | dados do salão e `donaUid`                                | todos logados      |
| `clientes/{celular}` | lista de clientes da dona                               | só a dona          |
| `contasCriadasPelaDona/{uid}` | contas que a dona criou e se a cliente já trocou a senha inicial | a própria cliente e a dona |
| `dias/{data}`      | funcionamento do dia (aberto/fechado, faixas, bloqueios)  | todos logados      |
| `agendamentos/{id}`| os horários marcados                                      | a dona e a cliente dona do horário |
| `ocupacoes/{data}` | só início e fim dos horários ocupados (sem dados pessoais) | todos logados      |
| `avisos/{id}`      | avisos de "marcou / desmarcou / remarcou" para a dona     | só a dona          |

Ao confirmar um horário, o app usa uma **transação**: confere no servidor se o horário ainda está
livre e só então grava. Se duas clientes confirmarem o mesmo horário ao mesmo tempo, só uma consegue;
a outra recebe "Esse horário acabou de ser ocupado".
