# PixGuard Android
Aplicativo **nativo Kotlin**, com Views Android, Activity, ViewModel e camada HTTP separada. Consome a mesma API Spring Boot/MySQL do Web. Não usa WebView nem dados demonstrativos.

## Abrir e executar
1. Android Studio > Open > selecione esta pasta inteira (não somente app).
2. Aguarde o Gradle Sync. Em Settings > Build, Execution, Deployment > Build Tools > Gradle, selecione JDK 21 em Gradle JDK. Nesta máquina: `C:/Users/marcio.kolling/Downloads/jdk-21.0.12.1_windows-x64_bin/jdk-21.0.12.1`. O JBR 25 do Android Studio instalado não é compatível com este Gradle.
3. Mantenha o Spring Boot funcionando na porta 8081.
4. Selecione o emulador Medium Phone e clique Run.
5. Toque em Criar conta para cadastrar nome, e-mail e senha, ou entre com uma conta já cadastrada pelo Web.

A URL de desenvolvimento é `http://10.0.2.2:8081`: esse endereço permite ao emulador acessar o servidor no computador. Não use localhost do emulador para acessar o PC.

## Implementado
- Cadastro com confirmação de senha, login real, cookie de sessão em memória, CSRF antes de cada escrita e logout.
- Meu perfil: consulta dos dados da sessão e edição de nome e e-mail na API.
- Página inicial autenticada e catálogo real de golpes.
- Operações fora da thread de interface, estado mantido pelo ViewModel em rotação, indicador de progresso e mensagens de erro.
- Não salva senha nem cookies em disco. Ao encerrar o processo, entre novamente.

## Build
`gradlew.bat assembleDebug testDebugUnitTest lintDebug`
APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Configuração
`local.properties` aponta para o SDK desta máquina e não deve ser versionado.
A URL fica em `app/build.gradle.kts`. HTTP é permitido somente no debug para o emulador/localhost. Release exige configurar uma URL HTTPS real; o endereço de exemplo não funciona.

Referências: https://developer.android.com/build/releases/agp-8-9-0-release-notes e https://developer.android.com/studio/run/emulator-networking-address

## Validar as funcionalidades integradas
1. Entre na mesma conta do Web.
2. Abra Minhas ocorrências > Registrar ocorrência. Selecione tipo, descrição (10 a 10000 caracteres), data não futura e valor com até duas casas decimais.
3. Após salvar, a lista é consultada automaticamente. Mantenha a tela de ocorrências Web aberta na mesma conta: a atualização ocorre em até aproximadamente 5 segundos, além do tempo da requisição.
4. Abra Ver registro para consultar os detalhes, editar ou excluir com confirmação.
5. No analisador, responda todas as perguntas. A pontuação é recebida do backend; não existe cálculo ou resultado fixo local.
6. Confira Histórico. As listas têm controles de página e atualização manual.
7. Caso as perguntas mudem (HTTP 412), atualize o questionário e responda novamente. Uma sessão expirada volta ao login.

As telas de ocorrências consultam automaticamente a API a cada 5 segundos enquanto ativas. O Android também consulta ao retomar o app e após salvar/excluir. O Web consulta ao voltar à aba. Os botões de atualização manual continuam disponíveis. Formulários em edição não são substituídos por consultas automáticas. Falha na consulta após salvar não repete a escrita: exibe sucesso com aviso de atualização pendente.

## Revisão de login e navegação
- Senha completamente mascarada, inclusive o último caractere digitado; o texto original continua sendo enviado à API.
- Campo de senha não é salvo ao recriar a tela. Aprendizado personalizado do teclado é desabilitado nesse campo.
- Voltar retorna dos detalhes à lista, pede confirmação ao sair da edição e permite sair da tela inicial.
- Questionário preserva a posição de rolagem ao marcar respostas.

## Cadastro e perfil
Na tela de login, toque em **Criar conta**. Informe nome, e-mail, senha (mínimo de 12 caracteres, máximo de 72 bytes UTF-8) e confirmação. Após sucesso, o app volta ao login; a senha não é salva nem reutilizada automaticamente. Todos os campos de senha ficam mascarados. Mensagens de validação e conflito de e-mail retornadas pelo backend aparecem na tela. Não há atribuição de perfil administrativo pelo app.

Após entrar, **Meu perfil** permite atualizar nome e e-mail. A mesma alteração aparece no Web ao consultar novamente o perfil.

## Evidências e roteiro para a apresentação acadêmica
Validação automatizada atual: 12 testes locais e 1 teste de integração com a API real aprovados; build e Android Lint sem erros. O teste real usa duas sessões independentes: uma acessa o Spring Boot diretamente e a outra passa pelo proxy Web. Isso verifica comunicação e persistência, mas não substitui a conferência visual das duas interfaces.

Roteiro para demonstrar ao professor:
1. No Android, criar uma conta e entrar. Confirmar máscara da senha e mensagem de sucesso.
2. Entrar com a mesma conta no Web.
3. Criar uma ocorrência pelo Android e atualizar a listagem Web: comparar ID, descrição e valor.
4. Editar valor/status no Web e atualizar a lista/detalhes Android.
5. No Android, abrir detalhes, cancelar uma exclusão e confirmar que o registro continua existindo; depois excluir um registro reservado para a demonstração e atualizar o Web.
6. Fazer análise de risco, conferir resultado e histórico nas duas plataformas.
7. Editar Meu perfil no Android e conferir o nome no Web após atualizar a sessão.
8. Demonstrar validação de e-mail já cadastrado, senhas diferentes e campos inválidos. Interromper somente o backend de teste para demonstrar indisponibilidade sem dados fictícios.
9. Explicar Activity, ViewModel, camada HTTP, sessão/CSRF e as entidades JPA; apresentar os repositórios e integrantes.

Para repetir o teste real (cria e remove somente os próprios dados sintéticos), com backend e Web funcionando:
```powershell
$env:PIXGUARD_TEST_API = 'http://localhost:8081'
$env:PIXGUARD_TEST_WEB = 'http://localhost:8080'
.\gradlew.bat testDebugUnitTest --rerun-tasks
```
Sem essas duas variáveis, o teste real é ignorado e os demais testes usam servidor HTTP simulado. Nunca aponte esse teste para produção.



## Identidade visual Android
- Paleta compartilhada com a referência Web: verde-petróleo, fundo claro, cartões brancos, texto azul-escuro e cores semânticas de risco/erro.
- Fonte DM Sans incluída no APK (funciona sem internet); licença em FONT-LICENSE.txt.
- Marca no cabeçalho, formulários com borda de foco, botões com área de toque mínima de 48 dp, tipografia em sp e espaçamento em dp.
- Navegação inferior nas telas autenticadas: Início, Analisar, Registros e Perfil. Acesso à biblioteca e ao histórico pela tela inicial.
- Listas e resultados em cartões; datas em dd/MM/yyyy e valores em reais.
- Login e cadastro conferidos visualmente no emulador; máscara da senha também observada. Ainda conferir visualmente todas as telas autenticadas, rotação e fontes ampliadas na apresentação.
- Build e Lint concluídos sem erros. Nesta revisão, os 12 testes locais passaram; o teste real é opt-in e não foi repetido para uma alteração visual.

## Sincronização entre plataformas
- Use exatamente a mesma conta (e-mail) em Android e Web: o backend mantém os registros privados por usuário.
- Desenvolvimento: Android aponta para 10.0.2.2:8081 e Web encaminha /api para localhost:8081, no mesmo computador.
- Sincronização por consulta periódica de 5 segundos, não por WebSocket; depende de conexão e da disponibilidade do backend.
- Android pausa ao sair do primeiro plano, ao executar outra operação ou ao editar; respostas antigas não substituem uma navegação/edição recente.
- A lista Web mostra os registros mais recentes primeiro. Filtros podem esconder registros: limpe-os ao conferir a sincronização.

## Repositórios e entrega

- Android: https://github.com/Marcio-Kolling/pixguard-backend-A3/tree/main/pixguard-android
- Web: https://github.com/Marcio-Kolling/pixguard-backend-A3/tree/main/pixguard-web
- Backend: https://github.com/Marcio-Kolling/pixguard-backend-A3

A biblioteca Web já consulta o catálogo real. O roteiro unificado para quatro pessoas, sem alterações de código ao vivo, está em `docs/roteiro-apresentacao.md` no repositório Web. Preencher os quatro nomes completos e contribuições reais antes da entrega.

O projeto está configurado para demonstração local em debug. A distribuição release depende de um endpoint HTTPS real. As evidências automatizadas não substituem o ensaio das telas autenticadas, rotação e fontes ampliadas no dispositivo escolhido.
