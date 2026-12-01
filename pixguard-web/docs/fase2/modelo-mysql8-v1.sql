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
