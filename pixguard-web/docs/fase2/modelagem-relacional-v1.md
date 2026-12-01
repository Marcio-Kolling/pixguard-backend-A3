# PixGuard — Fase 2: modelagem relacional e contrato preliminar

**Versão:** 1.0 · **Data:** 28/11/2026 (UTC) · **Destino:** revisão externa pela equipe Java/MySQL.

**Status:** proposta documental. Nenhuma tabela, banco, migração, autenticação ou backend foi criado ou conectado; as funcionalidades do frontend foram preservadas. O script integral está na Parte 4, incluindo todos os inserts da Parte 5. O arquivo SQL acompanhante contém exatamente o mesmo script.

## PARTE 1 — Diagnóstico do frontend

### 1.1 O que existe, e o que ainda é simulação

O projeto usa React 19, TypeScript, Tailwind v4 e TanStack Router. Todas as telas leem dados de `src/demo/provider.tsx`; os métodos de `src/services/api.ts` não são chamados por elas. O provider mantém um usuário fictício, seis tipos de golpe, doze ocorrências, cinco perguntas e vinte e oito análises. Os dados são descartados ao recarregar. Não há persistência compartilhada, sessão real ou verificação de propriedade.

| Tela / fonte | Campos e informações atuais | Operações atuais | Persistência necessária na fase real |
|---|---|---|---|
| Dashboard — `src/routes/index.tsx:31–99, 321–411` | Nome, período 7/30, contagens de ocorrências/análises/alto risco, soma de valores, distribuição por tipo, gráfico e atividades recentes | Consulta e filtros locais; navegação | Consultas sobre ocorrências, análises finalizadas e tipos, sempre filtradas pelo usuário autenticado |
| Analisador — `src/routes/analisador.tsx:29–52, 74–105, 125–207` | Cinco respostas Sim/Não; ID e data da análise; pontuação, risco e orientações | Criação e consulta de análise demonstrativa; histórico; reinício do formulário | Perguntas e pesos no catálogo; análise e respostas gravadas atomicamente; orientações históricas |
| Ocorrências — `src/routes/ocorrencias.tsx:44–66, 275–350, 359–478` | Tipo, descrição obrigatória (mínimo 10 caracteres), data, valor >=0 com duas casas, status; ID gerado e usuário atribuído | CRUD completo temporário; busca por ID/descrição/nome do tipo; filtros tipo/status; seis itens por página | Ocorrência vinculada a usuário e tipo; consulta paginada e validação no backend |
| Biblioteca — `src/routes/biblioteca.tsx:36–47, 54–157` e `src/components/pixguard/scam-editor.tsx:21–46, 65–121` | Título, resumo, categoria, descrição, lista de sinais e recomendações; slug gerado; ícone preservado ou `phone` | Consulta por categoria/busca; CRUD demonstrativo após botão Gerenciar | Catálogo global; slug único; listas ordenadas; administração autorizada pelo servidor |
| Detalhe da biblioteca — `src/routes/biblioteca_.$slug.tsx:10–53` | Nome, resumo, categoria, descrição, sinais, recomendações | Consulta por slug; navegação | Mesmo catálogo, sem tabela adicional para a página |
| Orientação pós-golpe — `src/routes/orientacoes.tsx:27–74, 94–131` | Checklist de cinco medidas e FAQ sobre MED; progresso | Marcação local e expansão de perguntas | Não exige persistência no escopo atual: textos estáticos e marcações temporárias |
| Perfil — `src/routes/perfil.tsx:33–55, 82–121, 146–260` | Nome e email; iniciais; cadastro simulado; senha apenas no campo visual; histórico de análises/ocorrências | Leitura/edição do único usuário fictício; entrar/sair simulados; cadastro altera o mesmo usuário | Usuário, email único, hash de senha, estado de conta e autorização; históricos derivados de relações |
| Projeto — `src/routes/projeto.tsx` | Proposta anterior de arquitetura/API | Somente leitura de documentação | Nenhuma tabela para esta página |

### 1.2 Distinções importantes

- **Análise não é um cálculo real:** todo novo envio recebe a fixture fixa `85/100, Alto`, independentemente das respostas (`src/demo/data.ts:167–176`). As 28 análises pré-carregadas têm respostas vazias. Não importá-las como análises válidas do futuro banco.
- **Login/cadastro não existem no servidor:** `signedIn` começa verdadeiro; sair só muda esse booleano. A senha não tem `name` e não é lida pelo handler. Cadastro muda nome/email do usuário existente; não cria uma segunda conta (`src/routes/perfil.tsx:46–55, 110–121`).
- **Administração não verifica papéis:** o botão da biblioteca apenas alterna estado visual. Autorizações e papéis reais são pendências, não funcionalidades implementadas.
- **Exclusão de tipos hoje pode deixar referências ausentes:** o provider remove o tipo sem verificar ocorrências; a tela exibe “Tipo removido”. A proposta usa FK RESTRICT, em vez de reproduzir esse comportamento.
- **Propriedade é apenas simulada:** perfil filtra por `usuarioId`, mas dashboard, listagem e histórico do analisador leem coleções sem esse filtro. Toda consulta futura deve usar o usuário autenticado no backend, nunca confiar no `usuarioId` do cliente.
- **Períodos do dashboard são demonstrativos:** as datas estão fixas em novembro de 2026, sem limite superior; “30 dias” agrupa apenas dias 1–28. “Recentes” usa ordem do array, não ordenação formal. A API proposta usa intervalo real e ordenação determinística; isso está documentado, não alterado nas telas.
- **Serviços são scaffolding:** seis recursos têm GET/POST/PUT/DELETE genéricos; PUT atualmente aceita `Partial`. `VITE_API_BASE_URL` é configurável, mas o token não está conectado e definir a variável não remove o modo demo (`src/services/api.ts:13–30`, `src/services/http.ts:11–61`).
- `src/types/pixguard.ts` define o contrato visual; IDs são strings e dinheiro é `number`. `useDemo` só acessa contexto; `src/hooks/use-mobile.tsx` não participa de persistência.

### 1.3 Necessidades de persistência e limites

**Privados por usuário:** perfil, ocorrências, análises, respostas e orientações produzidas para cada análise. **Compartilhados:** catálogo de tipos, sinais, recomendações e catálogo de perguntas. **Derivados:** métricas, históricos e atividades — não precisam de tabelas duplicadas de dashboard ou histórico.

As seis entidades acadêmicas são suficientes: Usuario, TipoGolpe, Ocorrencia, PerguntaRisco, AnaliseRisco e RespostaRisco. Três tabelas auxiliares normalizam as listas já presentes na UI; não são novas funcionalidades nem três entidades de negócio obrigatórias. Total: **6 entidades JPA principais e 9 tabelas físicas**.

Campos novos justificados: hash/ativo/perfil para acesso seguro; pesos e versão para cálculo; snapshots de pergunta/peso/ordem para preservar o histórico; versão do modelo, totais e situação de análise para consistência; data de registro para ordenar eventos; slug, resumo e categoria para manter compatibilidade com a biblioteca.

**Somente sugestões/pêndencias, não implementadas:** CRUD visual de usuários/perguntas/respostas e edição/exclusão de análises; autorização administrativa; login seguro; recuperar senha; persistir checklist por ocorrência; anexos e protocolos de MED. Os últimos itens não entram no DDL. Não incluir chaves Pix, credenciais bancárias, contas, CPF ou outros dados não exigidos pelas telas.

## PARTE 2 — Dicionário de dados completo

### Convenções e decisões

- Dialeto **MySQL 8.0.16+**, InnoDB, `utf8mb4_0900_ai_ci`. Versões 8.0 anteriores a 8.0.16 não aplicam os CHECKs; não são o alvo desta proposta.
- Todas as seis entidades principais usam `BIGINT` assinado, `AUTO_INCREMENT`, mapeado a Java `Long`. Tabelas de coleção usam PK composta (pai, ordem).
- `BOOLEAN` em MySQL é alias de `TINYINT(1)`; CHECK limita 0/1. Dinheiro: `DECIMAL(15,2)`, Java `BigDecimal`; teto de 9.999.999.999.999,99 reais.
- `DATE` representa o dia relatado, sem fuso. `DATETIME(6)` armazena instante convencionado em UTC: configurar conexão e aplicação em UTC. Não há fuso embutido em DATETIME.
- `VARCHAR` + CHECK para enums: facilita `@Enumerated(STRING)` e evita depender de ENUM nativo do MySQL.
- Email deve ser normalizado com trim/lowercase pela Service. A unicidade usa collation sem distinção de maiúsculas e acentos; essa política deve ser revisada para as necessidades reais. UNIQUE não valida formato de email.
- **Hash nullable é uma exceção deliberada:** permite fixtures sem senhas e contas inativas sem credencial. Conta ativa exige hash não nulo de pelo menos 60 caracteres. Esse CHECK não prova que o hash é criptograficamente válido: somente PasswordEncoder gera/valida BCrypt ou Argon2. Não é permitido usar senha em texto puro.
- `perfil` propõe USUARIO/ADMIN para a administração já mostrada na biblioteca; não implementar uma tabela complexa de permissões nesta etapa. Nunca aceitar perfil administrativo em cadastro público.
- `nivel_periculosidade` é opcional e desconhecido nos dados atuais. Não confundir periculosidade editorial do tipo com o resultado individual de uma análise. Não atribuir classificação científica aos tipos sem validação.
- Cada lista tem ordem positiva, única por pai, mantida como posição iniciando em 1; a API omite essa ordem e serializa em array.
- O modelo didático de risco V1 e suas faixas são propostas de teste, não regras aprovadas pelo usuário nem método antifraude validado.

### Tabela `usuarios`

| Coluna | Tipo SQL | Obrigatória | Chave | Padrão / geração | Finalidade |
|---|---|---|---|---|---|
| `id` | `BIGINT` | Sim | PK | `AUTO_INCREMENT` | Identificador numérico gerado pelo banco. |
| `nome` | `VARCHAR(120)` | Sim | — | `—` | Nome exibido no perfil e saudação. |
| `email` | `VARCHAR(254)` | Sim | UNIQUE | `—` | Identificação de login; normalizada e única. |
| `senha_hash` | `VARCHAR(255)` | Condicional: conta ativa exige hash | — | `NULL` | Hash real BCrypt/Argon2; NULL apenas para conta inativa sem credencial. Nunca retornado pela API. |
| `data_cadastro` | `DATETIME(6)` | Sim | — | `CURRENT_TIMESTAMP(6)` | Instante UTC de criação da conta. |
| `ativo` | `BOOLEAN (TINYINT(1))` | Sim | — | `TRUE` | Permite acesso quando há credencial válida; inativa preserva histórico. |
| `perfil` | `VARCHAR(10)` | Sim | — | `'USUARIO'` | Papel simples para administração do catálogo, atribuído pelo servidor. |

### Tabela `tipos_golpe`

| Coluna | Tipo SQL | Obrigatória | Chave | Padrão / geração | Finalidade |
|---|---|---|---|---|---|
| `id` | `BIGINT` | Sim | PK | `AUTO_INCREMENT` | Identificador numérico do catálogo. |
| `slug` | `VARCHAR(160)` | Sim | UNIQUE | `—` | Identificador legível e único para a URL de detalhe. |
| `nome` | `VARCHAR(120)` | Sim | — | `—` | Título educativo. |
| `categoria` | `VARCHAR(80)` | Sim | — | `—` | Filtro de categoria da biblioteca. |
| `resumo` | `VARCHAR(300)` | Sim | — | `—` | Texto curto apresentado nos cards. |
| `descricao` | `TEXT` | Sim | — | `—` | Explicação detalhada da modalidade. |
| `icon` | `VARCHAR(16)` | Sim | — | `'phone'` | Nome simbólico do ícone usado pela UI. |
| `nivel_periculosidade` | `VARCHAR(10)` | Não | — | `NULL` | Classificação editorial opcional; desconhecida nos dados atuais. |
| `ativo` | `BOOLEAN (TINYINT(1))` | Sim | — | `TRUE` | Controla disponibilidade para novos usos sem apagar histórico. |

### Tabela `tipo_golpe_sinais`

| Coluna | Tipo SQL | Obrigatória | Chave | Padrão / geração | Finalidade |
|---|---|---|---|---|---|
| `tipo_golpe_id` | `BIGINT` | Sim | PK composta; FK → tipos_golpe.id | `—` | Tipo ao qual pertence o sinal. |
| `ordem` | `SMALLINT` | Sim | PK composta | `—` | Posição iniciada em 1, única por tipo. |
| `texto` | `VARCHAR(500)` | Sim | — | `—` | Texto do sinal de alerta. |

### Tabela `tipo_golpe_orientacoes`

| Coluna | Tipo SQL | Obrigatória | Chave | Padrão / geração | Finalidade |
|---|---|---|---|---|---|
| `tipo_golpe_id` | `BIGINT` | Sim | PK composta; FK → tipos_golpe.id | `—` | Tipo ao qual pertence a recomendação. |
| `ordem` | `SMALLINT` | Sim | PK composta | `—` | Posição iniciada em 1, única por tipo. |
| `texto` | `VARCHAR(500)` | Sim | — | `—` | Texto da recomendação educativa; serializa como recomendacoes[]. |

### Tabela `ocorrencias`

| Coluna | Tipo SQL | Obrigatória | Chave | Padrão / geração | Finalidade |
|---|---|---|---|---|---|
| `id` | `BIGINT` | Sim | PK | `AUTO_INCREMENT` | Identificador do registro; código visual pode ser derivado. |
| `usuario_id` | `BIGINT` | Sim | FK → usuarios.id | `—` | Proprietário atribuído a partir da sessão autenticada. |
| `tipo_golpe_id` | `BIGINT` | Sim | FK → tipos_golpe.id | `—` | Modalidade associada, exatamente um tipo por ocorrência. |
| `descricao` | `TEXT` | Sim | — | `—` | Relato livre, mínimo 10 caracteres após trim. |
| `valor_envolvido` | `DECIMAL(15, 2)` | Sim | — | `0.00` | Valor informado em reais; não é prejuízo confirmado. |
| `data_ocorrencia` | `DATE` | Sim | — | `—` | Dia relatado, sem fuso horário. |
| `status` | `VARCHAR(16)` | Sim | — | `'EM_ANALISE'` | Anotação de andamento: EM_ANALISE, PENDENTE, CONCLUIDA. |
| `data_registro` | `DATETIME(6)` | Sim | — | `CURRENT_TIMESTAMP(6)` | Instante UTC de cadastro, separado da data relatada. |

### Tabela `perguntas_risco`

| Coluna | Tipo SQL | Obrigatória | Chave | Padrão / geração | Finalidade |
|---|---|---|---|---|---|
| `id` | `BIGINT` | Sim | PK | `AUTO_INCREMENT` | Identificador da pergunta; referenciado por respostas. |
| `pergunta` | `VARCHAR(500)` | Sim | — | `—` | Texto da questão Sim/Não. |
| `peso` | `SMALLINT` | Sim | — | `—` | Peso positivo do modelo didático; definido no backend. |
| `ordem` | `SMALLINT` | Sim | — | `—` | Posição de apresentação, com desempate por id. |
| `versao` | `INT` | Sim | — | `1` | Versão incrementada ao editar o significado/peso/ordem. |
| `ativo` | `BOOLEAN (TINYINT(1))` | Sim | — | `TRUE` | Disponibilidade no conjunto de perguntas do formulário. |

### Tabela `analises_risco`

| Coluna | Tipo SQL | Obrigatória | Chave | Padrão / geração | Finalidade |
|---|---|---|---|---|---|
| `id` | `BIGINT` | Sim | PK | `AUTO_INCREMENT` | Identificador da avaliação. |
| `usuario_id` | `BIGINT` | Sim | FK → usuarios.id | `—` | Proprietário autenticado. |
| `situacao` | `VARCHAR(12)` | Sim | — | `'RASCUNHO'` | RASCUNHO ou FINALIZADA; rascunho não entra nos indicadores. |
| `pontuacao` | `TINYINT UNSIGNED` | Condicional: obrigatória se FINALIZADA | — | `NULL` | Inteiro de 0 a 100, NULL no rascunho, obrigatório na finalizada. |
| `classificacao` | `VARCHAR(10)` | Condicional: obrigatória se FINALIZADA | — | `NULL` | BAIXO/MODERADO/ALTO; NULL no rascunho, consistente com score na finalizada. |
| `peso_total` | `INT` | Sim | — | `0` | Soma dos pesos snapshots de todas as respostas do conjunto. |
| `peso_obtido` | `INT` | Sim | — | `0` | Soma dos pesos snapshots das respostas Sim. |
| `versao_modelo` | `VARCHAR(40)` | Sim | — | `—` | Versão da regra de cálculo; proposta DIDATICO_V1. |
| `data_analise` | `DATETIME(6)` | Sim | — | `CURRENT_TIMESTAMP(6)` | Instante UTC: criação no rascunho; atualizado para a finalização pela Service. |
| `versao_lock` | `BIGINT` | Sim | — | `0` | Versão técnica para optimistic locking com @Version. |

### Tabela `respostas_risco`

| Coluna | Tipo SQL | Obrigatória | Chave | Padrão / geração | Finalidade |
|---|---|---|---|---|---|
| `id` | `BIGINT` | Sim | PK | `AUTO_INCREMENT` | Identificador numérico da resposta individual. |
| `analise_id` | `BIGINT` | Sim | FK → analises_risco.id; UNIQUE composta | `—` | Análise à qual a resposta pertence. |
| `pergunta_id` | `BIGINT` | Sim | FK → perguntas_risco.id; UNIQUE composta | `—` | Pergunta respondida; UNIQUE com analise_id. |
| `resposta` | `BOOLEAN (TINYINT(1))` | Sim | — | `—` | Booleano Sim=true/Não=false. |
| `pergunta_snapshot` | `VARCHAR(500)` | Sim | — | `—` | Texto da pergunta usado nessa avaliação, capturado no servidor. |
| `peso_snapshot` | `SMALLINT` | Sim | — | `—` | Peso usado nessa avaliação; preserva resultados históricos. |
| `ordem_snapshot` | `SMALLINT` | Sim | — | `—` | Posição da pergunta nesta avaliação. |
| `versao_pergunta` | `INT` | Sim | — | `—` | Versão da pergunta usada ao capturar os snapshots. |

### Tabela `analise_risco_orientacoes`

| Coluna | Tipo SQL | Obrigatória | Chave | Padrão / geração | Finalidade |
|---|---|---|---|---|---|
| `analise_id` | `BIGINT` | Sim | PK composta; FK → analises_risco.id | `—` | Análise que produziu a orientação. |
| `ordem` | `SMALLINT` | Sim | PK composta | `—` | Posição iniciada em 1, única por análise. |
| `texto` | `VARCHAR(500)` | Sim | — | `—` | Snapshot de orientação educativa retornado em orientacoes[]. |

### Índices e restrições adicionais

- Todos os PKs e UNIQUEs criam índices automaticamente. FKs têm índices explícitos ou prefixos de índices compostos compatíveis com InnoDB.
- usuarios: UNIQUE email; tipos_golpe: UNIQUE slug e índice categoria/ativo.
- ocorrencias: índices usuario/data/id, usuario/status/data, usuario/tipo/data e tipo.
- perguntas_risco: índice ativo/ordem/id.
- analises_risco: índices usuario/situacao/data/id e usuario/situacao/classificacao/data.
- respostas_risco: UNIQUE analise/pergunta e índice pergunta. Coleções: PK (pai,ordem) atende leitura ordenada.
- Domínios de enums, booleanos, scores, pesos, texto não vazio e valores monetários são protegidos por CHECKs no SQL integral. Campos descritivos adicionais e regras de formato/tamanho das listas devem ser validados pela Service.
- O dicionário contém todas as **57 colunas** das nove tabelas; as regras condicionais de hash/resultado estão explícitas. Nada disso é uma tabela criada no ambiente atual.

## PARTE 3 — Modelo entidade-relacionamento

### Cardinalidades obrigatórias

| Pai | Relação | Filho | Regra |
|---|---|---|---|
| Usuario | 1 : 0..N | Ocorrencia | Toda ocorrência tem exatamente um usuário |
| TipoGolpe | 1 : 0..N | Ocorrencia | Toda ocorrência tem exatamente um tipo |
| Usuario | 1 : 0..N | AnaliseRisco | Toda análise tem exatamente um usuário |
| AnaliseRisco | 1 : 0..N | RespostaRisco | Rascunho pode ter zero respostas; finalizada deve ter todas as selecionadas |
| PerguntaRisco | 1 : 0..N | RespostaRisco | Cada resposta se refere a exatamente uma pergunta |
| TipoGolpe | 1 : 0..N | Sinal / Orientação do tipo | Coleções ordenadas, dependentes do catálogo |
| AnaliseRisco | 1 : 0..N | Orientação da análise | Snapshot educativo ordenado, dependente da análise |

Análise–Pergunta é uma relação N:N resolvida por RespostaRisco, que também contém a resposta e snapshots; portanto é uma entidade associativa, não uma ManyToMany direta. Não há relação entre ocorrência e análise na UI atual; não inventar FK entre elas. Categoria é um campo do catálogo, não uma nova entidade sem necessidade demonstrada.

```mermaid
erDiagram
    USUARIOS ||--o{ OCORRENCIAS : registra
    TIPOS_GOLPE ||--o{ OCORRENCIAS : classifica
    USUARIOS ||--o{ ANALISES_RISCO : realiza
    ANALISES_RISCO ||--o{ RESPOSTAS_RISCO : possui
    PERGUNTAS_RISCO ||--o{ RESPOSTAS_RISCO : referencia
    TIPOS_GOLPE ||--o{ TIPO_GOLPE_SINAIS : apresenta
    TIPOS_GOLPE ||--o{ TIPO_GOLPE_ORIENTACOES : recomenda
    ANALISES_RISCO ||--o{ ANALISE_RISCO_ORIENTACOES : produz
    USUARIOS {
        bigint id PK
        varchar email UK
        varchar senha_hash
        boolean ativo
        varchar perfil
    }
    TIPOS_GOLPE {
        bigint id PK
        varchar slug UK
        varchar nome
        varchar categoria
    }
    OCORRENCIAS {
        bigint id PK
        bigint usuario_id FK
        bigint tipo_golpe_id FK
        decimal valor_envolvido
        date data_ocorrencia
        varchar status
    }
    PERGUNTAS_RISCO {
        bigint id PK
        varchar pergunta
        smallint peso
        smallint ordem
        int versao
    }
    ANALISES_RISCO {
        bigint id PK
        bigint usuario_id FK
        varchar situacao
        int peso_total
        int peso_obtido
        tinyint pontuacao
        varchar classificacao
        varchar versao_modelo
        bigint versao_lock
    }
    RESPOSTAS_RISCO {
        bigint id PK
        bigint analise_id FK
        bigint pergunta_id FK
        boolean resposta
        varchar pergunta_snapshot
        smallint peso_snapshot
        int versao_pergunta
    }
    TIPO_GOLPE_SINAIS {
        bigint tipo_golpe_id PK,FK
        smallint ordem PK
        varchar texto
    }
    TIPO_GOLPE_ORIENTACOES {
        bigint tipo_golpe_id PK,FK
        smallint ordem PK
        varchar texto
    }
    ANALISE_RISCO_ORIENTACOES {
        bigint analise_id PK,FK
        smallint ordem PK
        varchar texto
    }
```

### Política de exclusão e integridade

- FKs de ocorrências para usuário/tipo, análises para usuário e respostas para análise/pergunta usam **RESTRICT**; IDs não são renomeados (`ON UPDATE RESTRICT`).
- Excluir usuário com histórico ou tipo/pergunta referenciados resulta em conflito. Preferir `ativo=false` via PUT: não apaga o histórico e não permite novos usos. Uma ocorrência mantém seu tipo mesmo que ele fique inativo.
- DELETE de ocorrência é físico e exige confirmação explícita e propriedade. Não equivale a concluir nem a registrar ocorrência policial.
- DELETE de análise é uma operação explícita sobre o agregado: verificar propriedade, excluir respostas na transação e então a análise. A FK não deixa apagar a análise silenciosamente. Não usar cascade genérico usuário→histórico.
- CASCADE é limitado às coleções de sinais/orientações que não têm vida independente. Um tipo referenciado por ocorrência continua protegido por RESTRICT, mesmo que suas coleções tenham CASCADE.
- UNIQUE `(analise_id, pergunta_id)` impede respostas repetidas por análise. A ordem do catálogo não é globalmente UNIQUE: o backend deve ordenar por `ordem,id` e pode validar reordenação, sem impedir versão/rascunho futuros.
- CHECK assegura domínios, faixas, positividade e coerência **dentro da linha**. **Não assegura a soma das respostas de outra tabela.** A Service deve calcular/gravar/responder atomicamente e ser o único caminho de escrita normal.

## PARTE 4 — Script SQL integral (DDL + INSERTs)

O bloco abaixo é o script completo, sem omissões, para copiar e revisar. Não foi executado. Escolha um schema de teste vazio externamente; o arquivo não cria banco, não apaga tabelas, não desliga FKs e não usa migrações. Revisar MySQL >=8.0.16, permissões, charset e fuso antes de executar. DDL tem commit implícito; apenas os inserts estão agrupados em transação.

```sql
-- PIXGUARD — FASE 2 — PROPOSTA PARA REVISAO, NAO EXECUTADA
-- Dialeto: MySQL 8.0.16+ (CHECK passa a ser efetivamente aplicado nessa versao).
-- Selecionar previamente um schema vazio de testes. Nao ha CREATE DATABASE,
-- DROP TABLE, desativacao de FKs, migracao automatica ou acesso a um banco aqui.
-- DATETIME e defaults devem ser usados com sessao/conexao em UTC.
-- DDL MySQL causa commit implicito: revisar antes de executar externamente.

CREATE TABLE usuarios (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nome VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    senha_hash VARCHAR(255) CHARACTER SET ascii COLLATE ascii_bin NULL,
    data_cadastro DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    perfil VARCHAR(10) NOT NULL DEFAULT 'USUARIO',
    PRIMARY KEY (id),
    CONSTRAINT uq_usuarios_email UNIQUE (email),
    CONSTRAINT ck_usuarios_nome CHECK (CHAR_LENGTH(TRIM(nome)) > 0),
    CONSTRAINT ck_usuarios_email CHECK (CHAR_LENGTH(TRIM(email)) > 0),
    CONSTRAINT ck_usuarios_ativo CHECK (ativo IN (0, 1)),
    CONSTRAINT ck_usuarios_perfil CHECK (perfil IN ('USUARIO', 'ADMIN')),
    CONSTRAINT ck_usuarios_hash CHECK (
        (senha_hash IS NULL AND ativo = FALSE)
        OR (senha_hash IS NOT NULL AND CHAR_LENGTH(senha_hash) >= 60)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE tipos_golpe (
    id BIGINT NOT NULL AUTO_INCREMENT,
    slug VARCHAR(160) NOT NULL,
    nome VARCHAR(120) NOT NULL,
    categoria VARCHAR(80) NOT NULL,
    resumo VARCHAR(300) NOT NULL,
    descricao TEXT NOT NULL,
    icon VARCHAR(16) NOT NULL DEFAULT 'phone',
    nivel_periculosidade VARCHAR(10) NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uq_tipos_golpe_slug UNIQUE (slug),
    CONSTRAINT ck_tipos_golpe_nome CHECK (CHAR_LENGTH(TRIM(nome)) > 0),
    CONSTRAINT ck_tipos_golpe_slug CHECK (CHAR_LENGTH(TRIM(slug)) > 0),
    CONSTRAINT ck_tipos_golpe_ativo CHECK (ativo IN (0, 1)),
    CONSTRAINT ck_tipos_golpe_icon CHECK (icon IN ('phone','shopping','user','qr','gift','bank')),
    CONSTRAINT ck_tipos_golpe_nivel CHECK (
        nivel_periculosidade IS NULL OR nivel_periculosidade IN ('BAIXO','MODERADO','ALTO')
    ),
    INDEX ix_tipos_golpe_categoria_ativo (categoria, ativo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE tipo_golpe_sinais (
    tipo_golpe_id BIGINT NOT NULL,
    ordem SMALLINT NOT NULL,
    texto VARCHAR(500) NOT NULL,
    PRIMARY KEY (tipo_golpe_id, ordem),
    CONSTRAINT fk_sinais_tipo FOREIGN KEY (tipo_golpe_id)
        REFERENCES tipos_golpe (id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT ck_sinais_ordem CHECK (ordem > 0),
    CONSTRAINT ck_sinais_texto CHECK (CHAR_LENGTH(TRIM(texto)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE tipo_golpe_orientacoes (
    tipo_golpe_id BIGINT NOT NULL,
    ordem SMALLINT NOT NULL,
    texto VARCHAR(500) NOT NULL,
    PRIMARY KEY (tipo_golpe_id, ordem),
    CONSTRAINT fk_orientacoes_tipo FOREIGN KEY (tipo_golpe_id)
        REFERENCES tipos_golpe (id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT ck_tipo_orientacoes_ordem CHECK (ordem > 0),
    CONSTRAINT ck_tipo_orientacoes_texto CHECK (CHAR_LENGTH(TRIM(texto)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE ocorrencias (
    id BIGINT NOT NULL AUTO_INCREMENT,
    usuario_id BIGINT NOT NULL,
    tipo_golpe_id BIGINT NOT NULL,
    descricao TEXT NOT NULL,
    valor_envolvido DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    data_ocorrencia DATE NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'EM_ANALISE',
    data_registro DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_ocorrencias_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuarios (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_ocorrencias_tipo FOREIGN KEY (tipo_golpe_id)
        REFERENCES tipos_golpe (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT ck_ocorrencias_descricao CHECK (CHAR_LENGTH(TRIM(descricao)) >= 10),
    CONSTRAINT ck_ocorrencias_valor CHECK (valor_envolvido >= 0),
    CONSTRAINT ck_ocorrencias_status CHECK (status IN ('EM_ANALISE','PENDENTE','CONCLUIDA')),
    INDEX ix_ocorrencias_usuario_data (usuario_id, data_ocorrencia, id),
    INDEX ix_ocorrencias_usuario_status_data (usuario_id, status, data_ocorrencia),
    INDEX ix_ocorrencias_usuario_tipo_data (usuario_id, tipo_golpe_id, data_ocorrencia),
    INDEX ix_ocorrencias_tipo (tipo_golpe_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE perguntas_risco (
    id BIGINT NOT NULL AUTO_INCREMENT,
    pergunta VARCHAR(500) NOT NULL,
    peso SMALLINT NOT NULL,
    ordem SMALLINT NOT NULL,
    versao INT NOT NULL DEFAULT 1,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT ck_perguntas_texto CHECK (CHAR_LENGTH(TRIM(pergunta)) > 0),
    CONSTRAINT ck_perguntas_peso CHECK (peso > 0),
    CONSTRAINT ck_perguntas_ordem CHECK (ordem > 0),
    CONSTRAINT ck_perguntas_versao CHECK (versao > 0),
    CONSTRAINT ck_perguntas_ativo CHECK (ativo IN (0, 1)),
    INDEX ix_perguntas_ativo_ordem (ativo, ordem, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE analises_risco (
    id BIGINT NOT NULL AUTO_INCREMENT,
    usuario_id BIGINT NOT NULL,
    situacao VARCHAR(12) NOT NULL DEFAULT 'RASCUNHO',
    pontuacao TINYINT UNSIGNED NULL,
    classificacao VARCHAR(10) NULL,
    peso_total INT NOT NULL DEFAULT 0,
    peso_obtido INT NOT NULL DEFAULT 0,
    versao_modelo VARCHAR(40) NOT NULL,
    data_analise DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    versao_lock BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT fk_analises_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuarios (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT ck_analises_situacao CHECK (situacao IN ('RASCUNHO','FINALIZADA')),
    CONSTRAINT ck_analises_pesos CHECK (
        peso_total >= 0 AND peso_obtido >= 0 AND peso_obtido <= peso_total
    ),
    CONSTRAINT ck_analises_modelo CHECK (CHAR_LENGTH(TRIM(versao_modelo)) > 0),
    CONSTRAINT ck_analises_lock CHECK (versao_lock >= 0),
    CONSTRAINT ck_analises_resultado CHECK (
        (situacao = 'RASCUNHO' AND pontuacao IS NULL AND classificacao IS NULL)
        OR
        (situacao = 'FINALIZADA' AND peso_total > 0
            AND pontuacao IS NOT NULL AND classificacao IS NOT NULL
            AND pontuacao BETWEEN 0 AND 100
            AND pontuacao = ROUND(100.0 * peso_obtido / NULLIF(peso_total, 0), 0)
            AND (
                (pontuacao < 30 AND classificacao = 'BAIXO')
                OR (pontuacao BETWEEN 30 AND 69 AND classificacao = 'MODERADO')
                OR (pontuacao >= 70 AND classificacao = 'ALTO')
            )
        )
    ),
    INDEX ix_analises_usuario_data (usuario_id, situacao, data_analise, id),
    INDEX ix_analises_usuario_risco (usuario_id, situacao, classificacao, data_analise)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE respostas_risco (
    id BIGINT NOT NULL AUTO_INCREMENT,
    analise_id BIGINT NOT NULL,
    pergunta_id BIGINT NOT NULL,
    resposta BOOLEAN NOT NULL,
    pergunta_snapshot VARCHAR(500) NOT NULL,
    peso_snapshot SMALLINT NOT NULL,
    ordem_snapshot SMALLINT NOT NULL,
    versao_pergunta INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_resposta_analise_pergunta UNIQUE (analise_id, pergunta_id),
    CONSTRAINT fk_respostas_analise FOREIGN KEY (analise_id)
        REFERENCES analises_risco (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_respostas_pergunta FOREIGN KEY (pergunta_id)
        REFERENCES perguntas_risco (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT ck_respostas_boolean CHECK (resposta IN (0, 1)),
    CONSTRAINT ck_respostas_texto CHECK (CHAR_LENGTH(TRIM(pergunta_snapshot)) > 0),
    CONSTRAINT ck_respostas_peso CHECK (peso_snapshot > 0),
    CONSTRAINT ck_respostas_ordem CHECK (ordem_snapshot > 0),
    CONSTRAINT ck_respostas_versao CHECK (versao_pergunta > 0),
    INDEX ix_respostas_pergunta (pergunta_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE analise_risco_orientacoes (
    analise_id BIGINT NOT NULL,
    ordem SMALLINT NOT NULL,
    texto VARCHAR(500) NOT NULL,
    PRIMARY KEY (analise_id, ordem),
    CONSTRAINT fk_orientacoes_analise FOREIGN KEY (analise_id)
        REFERENCES analises_risco (id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT ck_analise_orientacoes_ordem CHECK (ordem > 0),
    CONSTRAINT ck_analise_orientacoes_texto CHECK (CHAR_LENGTH(TRIM(texto)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- INTEGRIDADE ENTRE LINHAS:
-- CHECK nao consulta outras tabelas no MySQL. A Service Java deve garantir,
-- numa unica transacao, que peso_total/peso_obtido correspondem as respostas,
-- snapshots correspondem as perguntas selecionadas e uma FINALIZADA contem
-- o conjunto completo de perguntas selecionado no inicio da avaliacao.
-- RASCUNHOS nao sao resultados e nao entram no dashboard/historico comum.
-- POST/PUT/DELETE independentes de respostas sao restritos a RASCUNHOS.
-- DELETE de analise exige exclusao explicita de respostas na mesma transacao.
-- Os limiares 30/70 e pesos sao uma PROPOSTA DIDATICA, nao modelo validado.

-- DADOS FICTICIOS — APENAS EM SCHEMA DE TESTES VAZIO, APOS REVISAO EXTERNA.
-- IDs explicitados para tornar as FKs verificaveis. Em CRUD normal usa-se AUTO_INCREMENT.
-- Contas inativas, sem hash e sem senha: NAO sao contas prontas para login.
-- Nenhum hash inventado. Ativar somente apos gerar BCrypt/Argon2 na Service Java.
-- Inatividade nao impede FKs para historico; novas operacoes exigem usuario ativo na Service.
START TRANSACTION;

INSERT INTO usuarios (id, nome, email, senha_hash, data_cadastro, ativo, perfil) VALUES
(1, 'Pessoa Teste A', 'pessoa.a@example.test', NULL, '2026-11-01 10:00:00', FALSE, 'USUARIO'),
(2, 'Pessoa Teste B', 'pessoa.b@example.test', NULL, '2026-11-01 11:00:00', FALSE, 'USUARIO');

INSERT INTO tipos_golpe (id, slug, nome, categoria, resumo, descricao, icon, nivel_periculosidade) VALUES
(1, 'falso-familiar', 'Falso familiar', 'Engenharia social',
 'Uma mensagem de alguém conhecido. Um número que não é dele.',
 'O golpista usa a foto e o nome de uma pessoa próxima, diz que trocou de número e pede uma transferência urgente.', 'phone', NULL),
(2, 'falsa-compra', 'Falsa compra', 'Compras online',
 'Ofertas irresistíveis podem esconder lojas que não existem.',
 'Uma loja falsa anuncia produtos com preços abaixo do mercado e solicita Pix sem entregar o produto.', 'shopping', NULL),
(3, 'falsa-central', 'Falsa central bancária', 'Engenharia social',
 'Seu banco não pede uma transferência para proteger sua conta.',
 'Criminosos fingem ser funcionários do banco e pedem transferência para uma suposta conta segura.', 'bank', NULL),
(4, 'qr-code-falso', 'QR Code adulterado', 'Pagamentos',
 'O código parece certo, mas o dinheiro vai para outra pessoa.',
 'Um QR Code legítimo pode ser substituído por outro que direciona o pagamento a um destinatário diferente.', 'qr', NULL),
(5, 'premio-falso', 'Prêmio falso', 'Engenharia social',
 'Pagar uma taxa para receber um prêmio é um sinal de alerta.',
 'A vítima recebe mensagem sobre um prêmio e é instruída a pagar taxa via Pix para liberá-lo.', 'gift', NULL),
(6, 'comprovante-falso', 'Comprovante falso', 'Pagamentos',
 'Uma imagem de comprovante não confirma o recebimento.',
 'Um comprovante adulterado ou de agendamento é apresentado como se a transferência já tivesse ocorrido.', 'user', NULL);

INSERT INTO tipo_golpe_sinais (tipo_golpe_id, ordem, texto) VALUES
(1,1,'Número de telefone desconhecido'), (1,2,'Pedido de dinheiro com urgência'), (1,3,'Recusa em atender uma chamada de voz'),
(2,1,'Preço muito abaixo do mercado'), (2,2,'Pagamento exclusivo por Pix'), (2,3,'Informações da empresa não verificáveis'),
(3,1,'Pedido de senha ou código'), (3,2,'Transferência para uma conta de segurança'), (3,3,'Ligação que provoca medo e urgência'),
(4,1,'Nome do recebedor diferente do esperado'), (4,2,'Adesivo por cima do código original'), (4,3,'Código enviado por fonte desconhecida'),
(5,1,'Sorteio do qual você não participou'), (5,2,'Cobrança antecipada para liberar prêmio'), (5,3,'Links desconhecidos'),
(6,1,'Valor não aparece no saldo'), (6,2,'Comprovante com dados inconsistentes'), (6,3,'Pressão para entregar o produto');

INSERT INTO tipo_golpe_orientacoes (tipo_golpe_id, ordem, texto) VALUES
(1,1,'Ligue para o número que você já conhece.'), (1,2,'Confirme a identidade por outro canal.'), (1,3,'Não transfira antes de verificar.'),
(2,1,'Pesquise a reputação da loja.'), (2,2,'Confira o destinatário antes de pagar.'), (2,3,'Desconfie de promoções com prazo muito curto.'),
(3,1,'Encerre a ligação.'), (3,2,'Use o aplicativo oficial do banco.'), (3,3,'Nunca compartilhe senhas ou códigos.'),
(4,1,'Confira o nome do destinatário.'), (4,2,'Confirme o código com o estabelecimento.'), (4,3,'Não pague se houver divergência.'),
(5,1,'Não pague taxas para resgatar prêmios.'), (5,2,'Verifique a promoção nos canais oficiais.'), (5,3,'Não forneça seus dados.'),
(6,1,'Confira o saldo no aplicativo do banco.'), (6,2,'Não confie apenas em imagens.'), (6,3,'Entregue somente após confirmar o crédito.');

INSERT INTO perguntas_risco (id, pergunta, peso, ordem, versao, ativo) VALUES
(1,'Alguém pediu que você fizesse um Pix com urgência?',3,1,1,TRUE),
(2,'O contato veio de um número ou perfil desconhecido?',2,2,1,TRUE),
(3,'A pessoa pediu para manter a transferência em segredo?',3,3,1,TRUE),
(4,'O nome do destinatário é diferente do nome informado?',4,4,1,TRUE),
(5,'Você recebeu uma oferta ou promessa de retorno muito acima do normal?',2,5,1,TRUE);

INSERT INTO ocorrencias (id, usuario_id, tipo_golpe_id, descricao, valor_envolvido, data_ocorrencia, status, data_registro) VALUES
(1,1,1,'Um contato desconhecido pediu uma transferência urgente fingindo ser um familiar.',850.00,'2026-11-27','EM_ANALISE','2026-11-27 10:00:00'),
(2,1,2,'Uma compra em uma loja fictícia não teve confirmação de envio do produto.',1200.00,'2026-11-25','PENDENTE','2026-11-25 11:00:00'),
(3,1,3,'Uma suposta central bancária solicitou transferência para uma conta segura.',2500.00,'2026-11-23','CONCLUIDA','2026-11-23 12:00:00'),
(4,2,4,'O QR Code apresentado tinha um destinatário diferente do estabelecimento.',350.00,'2026-11-26','EM_ANALISE','2026-11-26 13:00:00');

-- Pesos propostos: 3+2+3+4+2=14.
-- Analise 1: Sim,Sim,Nao,Sim,Sim -> 11/14 -> 79 -> ALTO.
-- Analise 2: todos Nao -> 0/14 -> 0 -> BAIXO.
-- Analise 3: Sim,Sim,Nao,Nao,Nao -> 5/14 -> 36 -> MODERADO.
INSERT INTO analises_risco (id, usuario_id, situacao, pontuacao, classificacao, peso_total, peso_obtido, versao_modelo, data_analise) VALUES
(1,1,'FINALIZADA',79,'ALTO',14,11,'DIDATICO_V1','2026-11-28 10:00:00'),
(2,1,'FINALIZADA',0,'BAIXO',14,0,'DIDATICO_V1','2026-11-26 10:00:00'),
(3,2,'FINALIZADA',36,'MODERADO',14,5,'DIDATICO_V1','2026-11-27 10:00:00');

INSERT INTO respostas_risco (id, analise_id, pergunta_id, resposta, pergunta_snapshot, peso_snapshot, ordem_snapshot, versao_pergunta) VALUES
(1,1,1,TRUE,'Alguém pediu que você fizesse um Pix com urgência?',3,1,1),
(2,1,2,TRUE,'O contato veio de um número ou perfil desconhecido?',2,2,1),
(3,1,3,FALSE,'A pessoa pediu para manter a transferência em segredo?',3,3,1),
(4,1,4,TRUE,'O nome do destinatário é diferente do nome informado?',4,4,1),
(5,1,5,TRUE,'Você recebeu uma oferta ou promessa de retorno muito acima do normal?',2,5,1),
(6,2,1,FALSE,'Alguém pediu que você fizesse um Pix com urgência?',3,1,1),
(7,2,2,FALSE,'O contato veio de um número ou perfil desconhecido?',2,2,1),
(8,2,3,FALSE,'A pessoa pediu para manter a transferência em segredo?',3,3,1),
(9,2,4,FALSE,'O nome do destinatário é diferente do nome informado?',4,4,1),
(10,2,5,FALSE,'Você recebeu uma oferta ou promessa de retorno muito acima do normal?',2,5,1),
(11,3,1,TRUE,'Alguém pediu que você fizesse um Pix com urgência?',3,1,1),
(12,3,2,TRUE,'O contato veio de um número ou perfil desconhecido?',2,2,1),
(13,3,3,FALSE,'A pessoa pediu para manter a transferência em segredo?',3,3,1),
(14,3,4,FALSE,'O nome do destinatário é diferente do nome informado?',4,4,1),
(15,3,5,FALSE,'Você recebeu uma oferta ou promessa de retorno muito acima do normal?',2,5,1);

INSERT INTO analise_risco_orientacoes (analise_id, ordem, texto) VALUES
(1,1,'Não realize a transferência antes de confirmar a identidade do contato.'),
(1,2,'Entre em contato por um canal oficial.'),
(1,3,'Se já transferiu, avise seu banco e preserve as evidências.'),
(2,1,'Continue conferindo a identidade e o nome do recebedor antes de pagar.'),
(2,2,'Risco baixo não é garantia de segurança.'),
(3,1,'Há sinais que precisam ser verificados antes de continuar.'),
(3,2,'Confirme o pedido por um canal conhecido e não ceda à pressão.');

COMMIT;
```

## PARTE 5 — Dados iniciais para testes

**Todos os INSERT INTO estão integralmente no bloco da Parte 4 e no arquivo SQL acompanhante**, na ordem das FKs. Eles não são executados pela aplicação nem por esta entrega.

| Tabela | Linhas | Propósito |
|---|---:|---|
| usuarios | 2 | Pessoas fictícias A/B, emails `example.test`, inativas e sem credenciais |
| tipos_golpe | 6 | Mesmas modalidades da biblioteca atual, com periculosidade desconhecida (NULL) |
| tipo_golpe_sinais | 18 | Três sinais ordenados por tipo |
| tipo_golpe_orientacoes | 18 | Três recomendações ordenadas por tipo |
| perguntas_risco | 5 | Mesmas perguntas da tela; pesos didáticos 3,2,3,4,2 |
| ocorrencias | 4 | Três da pessoa A, uma da pessoa B; valores e status variados |
| analises_risco | 3 | Um exemplo de cada classe, com totais coerentes |
| respostas_risco | 15 | Cinco respostas por análise, sem duplicidades |
| analise_risco_orientacoes | 7 | Orientações históricas exemplificativas |
| **Total** | **78** | Dados fictícios e coerentes para revisão |

### 5.1 Contas de teste sem senha inventada

`senha_hash=NULL, ativo=FALSE` é permitido pelo CHECK somente para contas sem possibilidade de login. Não há senha padrão nem hash inventado. Esses usuários permitem testar relações via SQL após execução externa, mas não um fluxo de usuário ativo via API. Para testar login/CRUD autenticado, a equipe Java deverá gerar um hash real com PasswordEncoder para uma senha fictícia fornecida naquele ambiente, gravá-lo e ativar a conta. A Service deve negar autenticação se ativo=false ou hash ausente. Nunca ativar uma conta com hash nulo nem colocar senha em texto puro nos inserts. O campo é nullable por essa razão documentada, não para liberar acesso sem senha.

### 5.2 Proposta didática de cálculo V1

**Não é o algoritmo de produção nem uma inferência do resultado 85 da UI.** Não há pesos nem faixas aprovados no frontend. Para demonstrar integridade, propõe-se:

- Peso de cada pergunta: 3,2,3,4,2; total 14. Sim soma o peso; Não soma zero. Somente pesos positivos.
- Pontuação: `ROUND(100 × peso_obtido / peso_total, 0)`, com aritmética decimal e arredondamento HALF_UP.
- Faixas: 0–29 BAIXO; 30–69 MODERADO; 70–100 ALTO. Limiares 30/70 ficam espelhados no CHECK desta proposta.
- Versão: `DIDATICO_V1`. O CHECK atual representa somente essa fórmula/faixas; trocar fórmula ou faixas exige revisar DDL e migração futura. Não alterar o significado de uma versão já persistida.
- Todos os pesos, snapshots e orientações são definidos pelo servidor; cliente só envia IDs de perguntas e booleanos.

| Análise | Usuário | Respostas Q1…Q5 | Peso obtido / total | Pontuação | Classe |
|---|---|---|---|---:|---|
| 1 | 1 | Sim, Sim, Não, Sim, Sim | 11/14 | 79 | ALTO |
| 2 | 1 | Não, Não, Não, Não, Não | 0/14 | 0 | BAIXO |
| 3 | 2 | Sim, Sim, Não, Não, Não | 5/14 | 36 | MODERADO |

Resultados referem-se a sinais educativos, não comprovação de fraude ou garantia de segurança. As análises finais são inseridas antes das respostas apenas no seed de teste, dentro da mesma transação; a ordem não significa que a API possa finalizar sem respostas.

### 5.3 Critérios de verificação futura pela equipe Java/MySQL

1. Email duplicado deve falhar em UNIQUE; validar ainda formato e normalização na Service.
2. Ocorrência com usuário/tipo inexistente deve falhar em FK; valor negativo e status fora do domínio devem falhar em CHECK.
3. Resposta repetida à mesma pergunta na mesma análise deve falhar em UNIQUE.
4. Exclusão direta de usuário/tipo/pergunta/ análise com dependentes deve falhar em RESTRICT.
5. Tentativa de gravar conta ativa com hash NULL deve falhar; um texto de 60 caracteres ainda não é prova de hash válido, que deve ser validado na aplicação.
6. Pontuação 101, score divergente dos totais ou classe divergente da faixa deve falhar em CHECK.
7. Totais divergentes das respostas, conjuntos incompletos, snapshots adulterados e mudança independente de resposta finalizada devem ser rejeitados pela Service — não pelo CHECK entre linhas.
8. Duas respostas simultâneas sobre o mesmo rascunho devem usar lock/versão e não produzir resultado inconsistente.
9. As consultas da pessoa A jamais devem retornar os registros da pessoa B.
10. Desativar/alterar peso de uma pergunta não deve mudar as análises existentes, graças aos snapshots e à versão.

### 5.4 Dashboard sem tabelas duplicadas

Consultas sempre aplicam `usuario_id` vindo do principal autenticado. Para análises, filtrar `situacao='FINALIZADA'`; rascunhos não são resultados. Períodos propostos são dias de calendário: últimas N datas incluindo hoje, definidos no fuso de exibição; converter os limites para UTC nas análises. Para 30 dias, usar `inicio=hoje-29`, `fim=amanhã`, nunca comparar somente o dia do mês. A implementação futura precisa substituir as datas fixas e declarar o fuso.

As consultas abaixo são **ilustrações não executadas** com parâmetros nomeados, adequadas a SQL nativo parametrizado/JPA após adaptação; não são um script standalone de MySQL CLI:

```sql
-- Número e soma dos registros (valor informado não é perda confirmada).
SELECT COUNT(*) AS total, COALESCE(SUM(valor_envolvido),0) AS valor_total
FROM ocorrencias
WHERE usuario_id = :usuarioId
  AND data_ocorrencia >= :inicioDia AND data_ocorrencia < :fimDia;

-- Total de análises e indicador de alto risco.
SELECT COUNT(*) AS total,
       COALESCE(SUM(CASE WHEN classificacao='ALTO' THEN 1 ELSE 0 END),0) AS alto_risco
FROM analises_risco
WHERE usuario_id = :usuarioId AND situacao='FINALIZADA'
  AND data_analise >= :inicioUtc AND data_analise < :fimUtc;

-- Distribuição por tipo; API separa os três maiores e agrega o resto como Outros.
SELECT t.id, t.nome, COUNT(*) AS quantidade
FROM ocorrencias o JOIN tipos_golpe t ON t.id=o.tipo_golpe_id
WHERE o.usuario_id=:usuarioId
  AND o.data_ocorrencia >= :inicioDia AND o.data_ocorrencia < :fimDia
GROUP BY t.id,t.nome ORDER BY quantidade DESC,t.id ASC;

-- Histórico e recentes usam ordenação determinística, não ordem de inserção do array.
SELECT id,tipo_golpe_id,descricao,valor_envolvido,data_ocorrencia,status,data_registro
FROM ocorrencias WHERE usuario_id=:usuarioId
ORDER BY data_ocorrencia DESC,id DESC LIMIT 5;
```

Gráfico de análises agrupa por dia de exibição; gráfico monetário soma `valor_envolvido` por `data_ocorrencia`. Datas sem registros recebem zero na resposta da Service. Atividades recentes podem ser um UNION das datas de registro e análise, ordenado por instante e ID, sem tabela de eventos. Indicadores e resumos da tela de ocorrências consideram todos os registros do usuário, separadamente dos filtros da listagem. Índices propostos privilegiam propriedade, status/tipo, data e ordenação; validar com EXPLAIN e volumes reais. Busca por descrição com `%termo%` não aproveita um índice B-tree de texto; usar busca paginada e limitada no escopo acadêmico, sem prometer performance de full-text não implementado.

## PARTE 6 — Planejamento da API REST

### 6.1 Padrões, IDs e limites de acesso

**Contrato proposto, não conectado e sujeito à revisão da equipe Java.** Preservar os recursos existentes `/api/usuarios`, `/api/tipos-golpe`, `/api/ocorrencias`, `/api/analises`, `/api/perguntas` e `/api/respostas`. As tabelas podem ter nomes diferentes dos caminhos REST.

- IDs são numéricos no banco e em Java (`Long`), porém o DTO Web/Android pode transportar **strings decimais**, por exemplo `"123"`, para compatibilidade com os tipos atuais e precisão além do limite de inteiro seguro do JavaScript. Isso não muda o requisito de PK numérica. Não conservar `s1`, `q1`, `demo-user`, `PG-...` como PKs reais. Códigos visuais podem ser derivados de ID sem outra coluna.
- Entradas usam camelCase e nomes do frontend. JSON não expõe `senha_hash`, pesos internos/snapshots editáveis, perfil aceito do cliente ou usuário arbitrário.
- Dinheiro permanece número JSON para compatibilidade atual, arredondado/validado como BigDecimal com duas casas; JavaScript pode perder precisão em valores extremos. A UI financeira real deverá limitar valores a uma faixa segura ou adotar dinheiro como string decimal numa revisão contratual, não incluída nesta etapa.
- API mapeia enums internos para rótulos existentes: EM_ANALISE → `Em análise`, PENDENTE → `Pendente`, CONCLUIDA → `Concluída`; BAIXO/MODERADO/ALTO → `Baixo`/`Moderado`/`Alto`.
- GET listas: `page=0&size=20`, tamanho máximo proposto 100, parâmetros de ordenação permitidos por lista, jamais concatenação SQL do cliente. A tela usa página 1; adapter futuro converte para base 0.
- PUT representa o corpo completo dos campos editáveis, não um `Partial` silencioso. Os wrappers atuais precisarão de DTOs específicos e semântica alinhada na próxima fase; não foram alterados agora.
- 201 + Location na criação; 200 na consulta/edição; 204 na exclusão. Erros 400 validação, 401 não autenticado, 403 sem permissão, 404 indisponível, 409 conflito/integridade/versão, 412 versão do formulário divergente, 428 pré-condição de versão ausente, 500 falha inesperada sem detalhes internos.
- Ocorrências/análises/respostas só são consultadas ou alteradas pelo proprietário autenticado. Consultar por `(id,usuario_id)`; nunca aceitar usuarioId para definir propriedade. Administração do catálogo é do perfil ADMIN. Cadastros públicos sempre atribuem USUARIO.
- Os papéis são apenas a **matriz proposta**, sem implementar autenticação. O administrador do catálogo não ganha automaticamente acesso a descrições privadas de fraudes. Endpoints de gestão de contas devem devolver apenas DTOs mínimos e exigir finalidade/autorização explícitas.

Paginação e erros compatíveis com o transporte atual:
```json
{"content":[],"totalElements":0,"totalPages":0,"number":0,"size":20}
```
```json
{"code":"VALIDATION_ERROR","message":"Dados inválidos.","fieldErrors":{"descricao":"Informe pelo menos 10 caracteres."}}
```

### 6.2 CRUD para as seis entidades

| Entidade | GET | POST | PUT | DELETE | Regras propostas |
|---|---|---|---|---|---|
| Usuario | `/api/usuarios` (admin, metadados mínimos); `/api/usuarios/{id}` (próprio perfil) | `/api/usuarios` (cadastro, nome/email/senha; hash gerado no servidor) | `/api/usuarios/{id}` (nome/email; próprio perfil). Desativação/perfil somente por fluxo administrativo autorizado | `/api/usuarios/{id}` (próprio usuário reautenticado, sem dependentes; 409 se houver histórico) | Preservar histórico por desativação; senha/hash nunca em GET; alterar perfil não é campo do cadastro |
| TipoGolpe | `/api/tipos-golpe`; `/api/tipos-golpe/{id}`; `/api/tipos-golpe/por-slug/{slug}` | `/api/tipos-golpe` (ADMIN) | `/api/tipos-golpe/{id}` (ADMIN, catálogo e listas) | `/api/tipos-golpe/{id}` (ADMIN; 409 quando referenciado) | Listagem comum só ativos; administração pode filtrar inativos |
| Ocorrencia | `/api/ocorrencias`; `/api/ocorrencias/{id}` | `/api/ocorrencias` | `/api/ocorrencias/{id}` | `/api/ocorrencias/{id}` | Somente proprietário; tipo ativo para novo registro; edição sem troca pode conservar tipo inativo |
| PerguntaRisco | `/api/perguntas`; `/api/perguntas/{id}` | `/api/perguntas` (ADMIN) | `/api/perguntas/{id}` (ADMIN, versão aumenta) | `/api/perguntas/{id}` (ADMIN; 409 se já respondida) | Leituras do formulário mostram apenas texto/ordem/versão de ativas; pesos somente gestão interna |
| AnaliseRisco | `/api/analises`; `/api/analises/{id}` | `/api/analises` cria **rascunho**, sem pontuação. `/api/analises/calcular` calcula e persiste **finalizada** | `/api/analises/{id}` substitui respostas de rascunho; finalizada retorna 409 e exige nova análise | `/api/analises/{id}` exclui agregado explicitamente, respostas primeiro e análise depois na transação | CRUD completo de rascunhos; resultados finais imutáveis; histórico comum só finalizadas |
| RespostaRisco | `/api/respostas?analiseId={id}`; `/api/respostas/{id}` | `/api/respostas` com analiseId/perguntaId/valor | `/api/respostas/{id}` com valor | `/api/respostas/{id}` | Escritas apenas no rascunho do proprietário; não aceitam peso/snapshot; finalizada 409, salvo remoção interna do agregado |

CRUD acadêmico não significa poder editar livremente um resultado calculado ou suas respostas após finalização. O caminho de rascunho permite os quatro métodos em análise/resposta sem comprometer resultados históricos. Caso a avaliação exija alterar finalizadas, revisar essa política para recalcular atomicamente todo o agregado, nunca editar apenas a pontuação. Essas telas de gestão de rascunhos e perguntas ainda não existem no frontend.

### 6.3 JSON de usuário

POST `/api/usuarios` — **exemplo documental, não dado SQL**; senha fictícia transitória enviada somente por HTTPS para o PasswordEncoder:
```json
{"nome":"Pessoa Teste C","email":"pessoa.c@example.test","senha":"SenhaFicticiaParaCadastro!2026"}
```
Resposta 201 e GET/PUT de perfil, sem hash e sem senha:
```json
{"id":"3","nome":"Pessoa Teste C","email":"pessoa.c@example.test","criadoEm":"2026-11-28T10:00:00Z"}
```
PUT do próprio perfil:
```json
{"nome":"Pessoa Teste C Atualizada","email":"pessoa.c@example.test"}
```
`ativo` e `perfil` devem ser campos de DTO administrativo separado, não mass assignment. Senha recebida na requisição não deve ir a logs, auditoria ou resposta. DELETE não é usado para contornar retenção nem apagar históricos relacionados automaticamente. Regras de retenção/eliminação de dados precisam de revisão antes da produção.

### 6.4 JSON de tipo de golpe

POST/PUT administrativos, com listas completas; em criação slug pode ser gerado no servidor e UNIQUE resolve concorrência:
```json
{
  "nome":"Falso familiar",
  "categoria":"Engenharia social",
  "resumo":"Uma mensagem de alguém conhecido. Um número que não é dele.",
  "descricao":"Um contato se apresenta como familiar e solicita um Pix urgente.",
  "sinais":["Número desconhecido","Pedido urgente"],
  "recomendacoes":["Confirme por outro canal."],
  "icon":"phone",
  "ativo":true,
  "nivelPericulosidade":null
}
```
Resposta comum compatível com o DTO visual:
```json
{
  "id":"1","slug":"falso-familiar","nome":"Falso familiar",
  "categoria":"Engenharia social",
  "resumo":"Uma mensagem de alguém conhecido. Um número que não é dele.",
  "descricao":"Um contato se apresenta como familiar e solicita um Pix urgente.",
  "sinais":["Número desconhecido","Pedido urgente"],
  "recomendacoes":["Confirme por outro canal."],"icon":"phone"
}
```
DTO de administração acrescenta ativo/nivelPericulosidade. Editar título preserva slug, como a tela atual; alterações de slug devem ser uma decisão explícita para não quebrar URLs. Sinais/recomendações são salvos como parte do agregado TipoGolpe, não requerem endpoints independentes.

### 6.5 JSON de ocorrência

POST e PUT dos campos editáveis:
```json
{"tipoGolpeId":"1","descricao":"Um contato desconhecido pediu um Pix urgente como se fosse um familiar.","data":"2026-11-27","valor":850.00,"status":"Em análise"}
```
Resposta:
```json
{"id":"1","usuarioId":"1","tipoGolpeId":"1","descricao":"Um contato desconhecido pediu um Pix urgente como se fosse um familiar.","data":"2026-11-27","valor":850.00,"status":"Em análise","criadoEm":"2026-11-27T10:00:00Z"}
```
`data` mapeia data_ocorrencia, `valor` mapeia valor_envolvido, `criadoEm` adicional mapeia data_registro. `status` organiza anotações pessoais, não situação oficial de MED ou investigação. Query: `search`, `status`, `tipoGolpeId`, `page`, `size`; filtros validados e propriedade obrigatória.

### 6.6 JSON de pergunta

POST/PUT administrativo:
```json
{"texto":"Alguém pediu que você fizesse um Pix com urgência?","peso":3,"ordem":1,"ativo":true}
```
GET do formulário:
```json
{"id":"1","texto":"Alguém pediu que você fizesse um Pix com urgência?","ordem":1,"versao":1}
```
GET administrativo pode acrescentar peso/ativo. Não receber `versao` como autoridade do cliente: edição incrementa a versão na Service. Não alterar análises passadas nem apagar perguntas usadas. Ordenar por ordem/id e manter a lista do formulário consistente com a submissão.

### 6.7 JSON de rascunho e resposta

POST `/api/analises` para criar rascunho:
```json
{"respostas":[]}
```
Resposta em DTO separado do resultado completo:
```json
{"id":"10","usuarioId":"1","situacao":"RASCUNHO","criadoEm":"2026-11-28T10:00:00Z","respostas":[]}
```
PUT `/api/analises/10` pode substituir a lista completa de respostas do rascunho. Propriedade, versão e conjuntos válidos são verificados; pontuação/classificação não são campos editáveis. Rascunho não cabe no tipo Analysis atual (pontuacao/risco obrigatórios), portanto requer DTO separado **na fase de integração**, sem mudanças nesta entrega.

POST `/api/respostas`:
```json
{"analiseId":"10","perguntaId":"1","valor":true}
```
GET/POST resposta individual:
```json
{"id":"16","analiseId":"10","perguntaId":"1","valor":true}
```
PUT `/api/respostas/16`:
```json
{"valor":false}
```
Backend carrega pergunta autorizada, deriva snapshots e bloqueia o agregado pai. A unicidade impede segundo POST para a mesma pergunta/análise. Resposta não muda de pai/pergunta via PUT.

### 6.8 Endpoint específico de cálculo e persistência

POST `/api/analises/calcular` cria diretamente uma finalizada. Corpo compatível com as respostas do formulário atual (IDs reais substituem q1…q5):
```json
{
  "respostas":[
    {"perguntaId":"1","valor":true},
    {"perguntaId":"2","valor":true},
    {"perguntaId":"3","valor":false},
    {"perguntaId":"4","valor":true},
    {"perguntaId":"5","valor":true}
  ]
}
```
Para finalizar um rascunho existente, propõe-se POST `/api/analises/{id}/calcular` com a lista completa; usa as mesmas validações e locks. A Service deve revalidar o conjunto atual de perguntas e retornar conflito se houver mudanças que exijam reapresentar o formulário; não usar snapshots fornecidos pelo cliente.

Resposta 201 para nova análise, 200 para finalização de rascunho:
```json
{
  "id":"1","usuarioId":"1","criadoEm":"2026-11-28T10:00:00Z",
  "pontuacao":79,"risco":"Alto","versaoModelo":"DIDATICO_V1",
  "orientacoes":[
    "Não realize a transferência antes de confirmar a identidade do contato.",
    "Entre em contato por um canal oficial.",
    "Se já transferiu, avise seu banco e preserve as evidências."
  ],
  "respostas":[
    {"perguntaId":"1","valor":true},
    {"perguntaId":"2","valor":true},
    {"perguntaId":"3","valor":false},
    {"perguntaId":"4","valor":true},
    {"perguntaId":"5","valor":true}
  ]
}
```
Para evitar que uma alteração de peso/texto entre a leitura e o envio mude silenciosamente a avaliação, GET /api/perguntas deverá incluir um ETag do conjunto ativo (IDs, versões e versão do modelo), e POST de cálculo deverá exigir If-Match com esse valor. A Service verifica a igualdade dentro da transação sob os mesmos locks do catálogo. Token ausente: 428; divergente: 412, pedindo nova leitura do formulário. Isso exige implementação futura no backend e envio do cabeçalho pelo Web/Android, sem alterar o corpo existente.

O backend rejeita perguntas inexistentes/inativas, faltantes, repetidas, respostas não booleanas e campos de score/proprietário injetados. A análise, todas as respostas e as orientações são persistidas numa única transação. `versaoModelo` é adicional; a UI atual lê os demais campos. O método genérico `api.analises.create` aponta para `/api/analises`, portanto **não estará integrado ao cálculo só por configurar a URL**: adicionar método dedicado e DTOs na fase seguinte.

### 6.9 Histórico, dashboard e autenticação — extensões necessárias

- `GET /api/analises?page=0&size=20&risco=Alto` para histórico de finalizadas do usuário.
- `GET /api/dashboard?dias=30` é uma **proposta de endpoint agregado**, não uma entidade nova. Resposta sugerida:
```json
{
  "periodo":{"inicio":"2026-10-30","fimExclusivo":"2026-11-29","fuso":"America/Sao_Paulo"},
  "ocorrencias":3,"analises":2,"altoRisco":1,"valorInformado":4550.00,
  "tipos":[{"tipoGolpeId":"1","nome":"Falso familiar","quantidade":1}],
  "atividade":[{"data":"2026-11-28","analises":1,"valorInformado":0.00}],
  "recentes":[]
}
```
Exemplo de estrutura, não resposta completa de todos os buckets/tipos. Usar os totais coerentes do seed para pessoa A; preencher todas as datas e tipos na execução real. Não somar pessoa B. Não chamar valor informado de prejuízo confirmado.
- `/api/usuarios` é CRUD/cadastro, não um endpoint de login. Propor `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me`; refresh e recuperação dependem da estratégia de sessão que a equipe Java escolher. Nenhum deles existe nem foi ativado. Escolher Spring Security e contrato comum Web/Android, HTTPS, expiração, rate limiting e tratamento de credenciais. Token/cookie e CORS/CSRF exigem decisão técnica própria; não armazenar tokens em código nem presumir autenticação pela UI.

## PARTE 7 — Compatibilidade com Spring Boot, JPA/Hibernate

### 7.1 Mapeamento recomendado

Usar Spring Boot com Hibernate/JPA e driver MySQL compatível com MySQL 8. Em Spring Boot 3+, imports `jakarta.persistence.*` e `jakarta.validation.*`. Backend segue MVC: entidades/modelo + repositories; Controllers REST entregam DTOs às Views Web/Android; regras de negócio na camada Service, não em Controller, entidade serializada ou frontend.

| SQL | Entidade/propriedade Java | Mapeamento |
|---|---|---|
| usuarios | Usuario | @Entity, @Table; Long id; nome/email; senhaHash não serializável; boolean ativo; Perfil enum |
| tipos_golpe | TipoGolpe | @Entity; slug/categoria/resumo/descricao/icon; NivelPericulosidade nullable; ativo |
| ocorrencias | Ocorrencia | @Entity; usuario/tipoGolpe ManyToOne; BigDecimal valor; LocalDate data; StatusOcorrencia |
| perguntas_risco | PerguntaRisco | @Entity; texto; short/int peso/ordem; int versao; boolean ativo |
| analises_risco | AnaliseRisco | @Entity; usuario ManyToOne; Integer pontuacao nullable no rascunho; ClassificacaoRisco nullable; SituacaoAnalise; totais; versaoModelo; @Version Long versaoLock |
| respostas_risco | RespostaRisco | @Entity; analise/pergunta ManyToOne; boolean resposta; snapshots e versaoPergunta |
| tipo_golpe_sinais | TipoGolpe.sinais | @ElementCollection List<String>, tabela de coleção, índice base 1 |
| tipo_golpe_orientacoes | TipoGolpe.recomendacoes | @ElementCollection List<String>, tabela de coleção, índice base 1 |
| analise_risco_orientacoes | AnaliseRisco.orientacoes | @ElementCollection List<String>, tabela de coleção, índice base 1 |

Valores de enum Java: `Perfil { USUARIO, ADMIN }`, `StatusOcorrencia { EM_ANALISE, PENDENTE, CONCLUIDA }`, `ClassificacaoRisco { BAIXO, MODERADO, ALTO }`, `SituacaoAnalise { RASCUNHO, FINALIZADA }`. Usar `@Enumerated(EnumType.STRING)`, nunca ORDINAL. Texto da UI é mapeado no DTO, não em enum com acentos/espaços. `icon` pode ser enum com conversor para os valores minúsculos ou string validada.

### 7.2 Relações e identidade

- `Usuario.ocorrencias`: `@OneToMany(mappedBy="usuario")`; `Ocorrencia.usuario`: `@ManyToOne(fetch=LAZY, optional=false)` e `@JoinColumn(name="usuario_id", nullable=false)`.
- `TipoGolpe.ocorrencias`: `@OneToMany(mappedBy="tipoGolpe")`; `Ocorrencia.tipoGolpe`: `@ManyToOne(fetch=LAZY, optional=false)` com tipo_golpe_id.
- `Usuario.analises`: `@OneToMany(mappedBy="usuario")`; `AnaliseRisco.usuario`: `@ManyToOne(fetch=LAZY, optional=false)` com usuario_id.
- `AnaliseRisco.respostas`: `@OneToMany(mappedBy="analise")`; `RespostaRisco.analise`: `@ManyToOne(fetch=LAZY, optional=false)` com analise_id.
- `PerguntaRisco.respostas`: `@OneToMany(mappedBy="pergunta")`; `RespostaRisco.pergunta`: `@ManyToOne(fetch=LAZY, optional=false)` com pergunta_id.
- Nas seis entidades, `@Id @GeneratedValue(strategy=GenerationType.IDENTITY)` com Long corresponde a AUTO_INCREMENT. Não gerar PG/AN/UUID no cliente para o banco.
- Não usar CascadeType.REMOVE/ALL indiscriminadamente em usuário/tipo/pergunta ou `orphanRemoval=true` em respostas finalizadas. Repositories/Service fazem exclusões explícitas com confirmação e transação. Relações inversas OneToMany podem ser omitidas se não forem necessárias, sem mudar as FKs.
- Relacionamentos bidirecionais devem ter helpers para manter as duas pontas em memória, quando usados. Evitar Lombok `@Data` em entidades com relações: equals/hashCode/toString podem disparar ciclos e carregamento lazy.

Trecho **apenas ilustrativo**, não backend implementado nem classe completa:
```java
@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
private Long id;

@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "usuario_id", nullable = false)
private Usuario usuario;

@Column(name = "valor_envolvido", nullable = false, precision = 15, scale = 2)
private BigDecimal valorEnvolvido;

@Enumerated(EnumType.STRING)
@Column(nullable = false, length = 16)
private StatusOcorrencia status;
```

### 7.3 Coleções normalizadas e ordem

As três tabelas auxiliares representam listas de strings existentes. O parent é a entidade agregada; a lista não precisa de um repository/CRUD próprio. Mapeamento exemplificativo para sinais:
```java
@ElementCollection(fetch = FetchType.LAZY)
@CollectionTable(name = "tipo_golpe_sinais",
    joinColumns = @JoinColumn(name = "tipo_golpe_id"))
@Column(name = "texto", nullable = false, length = 500)
@OrderColumn(name = "ordem", nullable = false)
@org.hibernate.annotations.ListIndexBase(1)
private List<String> sinais = new ArrayList<>();
```
`@OrderColumn` padrão JPA começa em zero, mas o SQL proposto usa ordem >0. A anotação Hibernate `@ListIndexBase(1)` é necessária neste modelo; confirmar suporte na versão escolhida. Alternativa: revisar o SQL para permitir zero e atualizar os seeds/dicionário, ou mapear linhas com @Embeddable/@EmbeddedId e ordem explícita. Não ignorar essa diferença. Mapear recomendações e orientações da análise da mesma forma, com os nomes de tabela e FK adequados. Substituição das listas deve ser transacional para evitar conflitos temporários de PK durante reordenação.

### 7.4 Datas, dinheiro, JSON e validação

- `LocalDate` para data_ocorrencia. `LocalDateTime` normalizado a UTC ou `Instant` com mapeamento/configuração explícita para DATETIME UTC; `spring.jpa.properties.hibernate.jdbc.time_zone=UTC` e conexão em UTC. DTO serializa instantes ISO 8601 com Z. Definir fuso de apresentação sem somar/remover horas manualmente.
- `BigDecimal` para valores; `@DecimalMin("0.00")`, `@Digits(integer=13,fraction=2)` e @NotNull. Não criar BigDecimal a partir de double. Bean Validation complementa, não substitui CHECKs/FKs.
- DTOs de entrada usam @NotBlank/@Size, @Email e validação dos IDs; descricao de ocorrência deve ter >=10 caracteres após trim. Listas precisam de limite de itens e textos não vazios. Senha recebe validação e PasswordEncoder; não persistir seu texto puro.
- Não expor entidades JPA diretamente. DTOs de saída preservam o contrato camelCase, traduzem enums e IDs. Hash não consta no DTO e pode ter `@JsonIgnore` defensivo. Não retornar usuário completo dentro da ocorrência/ análise; retornar IDs ou resumos mínimos.
- Evitar ciclos Usuario→Analise→Usuario e Analise→Resposta→Analise por DTOs. `@JsonManagedReference`/`@JsonBackReference` ou identity são alternativas, não substituem desenho do contrato. Não depender de Open Session In View para serialização; carregar DTOs na Service.
- Usar projeções, fetch joins/EntityGraph planejados ou consultas separadas para evitar N+1. Não paginar diretamente um fetch join de coleção multiplicadora; paginar IDs e buscar os detalhes depois.

### 7.5 Service de análise: consistência transacional

**CHECK não valida agregações entre tabelas; esta é a responsabilidade central do backend.** Nenhum cliente Web/Android pode enviar pontuação, classificação, usuário, pesos obtidos ou snapshots como valores autoritativos.

Fluxo recomendado, sempre com `@Transactional`:
1. Obter o usuário do principal autenticado, validar ativo e acesso ao agregado. Rejeitar mass assignment.
2. Carregar/bloquear o conjunto de perguntas ativas com ordem, pesos e versão. Na criação direta, validar IDs enviados contra exatamente esse conjunto. Em rascunho, revalidar perguntas antes da finalização; alterações de versão/conjunto que afetem respostas anteriores exigem conflito e reapresentação, nunca mudança silenciosa de significado.
3. Validar uma resposta booleana por pergunta, nenhuma repetida, faltante, inativa ou extra. Verificar limites de tamanho e total de pesos positivo, com limite de catálogo suficiente para impedir overflow de INT.
4. Criar/bloquear a análise rascunho. Capturar texto, peso, ordem e versão da pergunta no servidor, não na requisição. Todas as rotas de mutação de resposta bloqueiam o mesmo pai; combinar lock pessimista na transação e @Version em AnaliseRisco para concorrência. Alteração de catálogo deve respeitar locks/versionamento equivalentes.
5. Persistir/reconciliar as respostas do conjunto completo; calcular peso_total e peso_obtido a partir dos snapshots **efetivamente persistidos**. Em V1, arredondar `100 × obtido / total` com BigDecimal/HALF_UP.
6. Classificar pelas faixas didáticas acordadas, gerar orientações e armazenar seu snapshot. Atualizar totais, score, classe e data_analise para o instante UTC da finalização ao marcar FINALIZADA. Não deixar uma finalizada com respostas parciais em outra transação.
7. Flush/commit; se houver erro, rollback de todo o agregado. Só retornar resultado após sucesso. Resultado não deve ser produzido pelo frontend em caso de falha; não retornar demo como fallback.
8. Leituras e métricas consideram apenas finalizadas. PUT/DELETE independente de respostas rejeita finalizadas (409). Correção de resultado é nova análise; DELETE de análise remove o agregado explicitamente na mesma transação.

Snapshots protegem resultados contra futuras alterações de perguntas/pesos e orientações. O campo versaoModelo permite identificar regras; alterar faixas/formula exige nova versão e revisão dos CHECKs, preservando validação das versões históricas. SQL não determina a validade científica do modelo: pesos/limiares devem ser revisados externamente antes de uso real.

### 7.6 Service das demais entidades e integração futura

- UsuarioService normaliza email, trata UNIQUE concorrente, gera hash BCrypt/Argon2 com configuração segura, valida ativo e controle de perfil. Nunca comparar senhas com string nem gerar um hash em SQL com SHA2/MD5 como substituto de PasswordEncoder.
- TipoGolpeService valida slug, listas e catálogo ativo; recusa DELETE referenciado. PerguntaRiscoService mantém versão e preserva referências. Não ativar/desativar/editar pesos por ação do usuário comum.
- OcorrenciaService valida proprietário, tipo, dinheiro, texto e datas, atribui data_registro no servidor e interpreta status como anotação educativa. Descrições podem conter dados sensíveis voluntariamente: orientar minimização e não gravá-las em logs de rotina.
- DashboardService usa consultas agregadas parametrizadas, usuário autenticado, limites de data/fuso e ordenação. Não retornar métricas globais que revelem dados de outras pessoas.
- ControllerAdvice traduz violações para erros de domínio sem stacktrace/SQL/hash. Não depender da UI para permissões, validação ou confirmação de propriedade.
- Em implantação real, schema versionado por Flyway/Liquibase após revisão externa; `spring.jpa.hibernate.ddl-auto=validate`, não create/create-drop/update automático. **Nenhuma migração foi criada ou executada nesta fase.** Validar utf8mb4, CHECKs, índices, lock e comportamento de rollback com MySQL real, não confiar somente em H2.
- Web e Android compartilham caminhos, DTOs, enums e regras. OpenAPI deve descrever contrato revisado. Adaptar wrappers e loaders do frontend somente na próxima etapa, mantendo demo separado e sem fallback silencioso.

### 7.7 Pendências explícitas para a revisão externa

1. Aprovar pesos, faixas e versão do modelo; são exemplos didáticos, não política validada.
2. Confirmar se os CRUDs de rascunho atendem à avaliação acadêmica e à política de imutabilidade de resultados.
3. Confirmar o campo hash nullable para contas inativas de teste; se exigir NOT NULL, produzir hashes reais em Java e atualizar os seeds sem hashes fictícios.
4. Validar compatibilidade de MySQL 8.0.16+, collation, ListIndexBase e mapeamento de datas na versão Hibernate adotada.
5. Definir autenticação, sessão, autorização administrativa, recuperação de senha e política de retenção; não há integração ativa.
6. Ajustar DTOs/adapters para IDs numéricos serializados em strings, PUT completo, rascunho e endpoint calcular. Isso não foi implementado nas telas.
7. Executar testes de integridade/concorrência no ambiente externo antes de considerar o SQL pronto para produção.

**Verificação desta entrega:** sintaxe analisada estaticamente em dialeto MySQL; tabelas, colunas, inserts, FKs, unicidade, pesos e scores dos exemplos conferidos sem executar SQL. Isso não substitui validação no MySQL/JPA real. Nenhuma funcionalidade Web foi alterada.
