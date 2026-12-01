package com.pixguard.backend;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;

import com.pixguard.backend.entity.AnaliseRisco;
import com.pixguard.backend.entity.Ocorrencia;
import com.pixguard.backend.entity.PerguntaRisco;
import com.pixguard.backend.entity.RespostaRisco;
import com.pixguard.backend.entity.TextoOrdenado;
import com.pixguard.backend.entity.Usuario;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
    "spring.jpa.hibernate.ddl-auto=validate",
    "spring.jpa.open-in-view=false",
    "spring.datasource.hikari.read-only=true"
})
@Transactional(readOnly = true)
class EntityMappingTests {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void allSixEntitiesMatchExistingTableCounts() {
        Map.of(
            "Usuario", "usuarios",
            "TipoGolpe", "tipos_golpe",
            "Ocorrencia", "ocorrencias",
            "PerguntaRisco", "perguntas_risco",
            "AnaliseRisco", "analises_risco",
            "RespostaRisco", "respostas_risco"
        ).forEach((entity, table) -> {
            Long actual = entityManager.createQuery("select count(e) from " + entity + " e", Long.class)
                .getSingleResult();
            assertThat(actual).as(entity)
                .isEqualTo(jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Long.class));
        });
    }

    @Test
    void usuariosPreserveProfileUtcTimestampAndOwnedRecords() {
        jdbc.query("SELECT id, nome, email, ativo, perfil, data_cadastro, senha_hash IS NULL AS sem_senha FROM usuarios", row -> {
            Usuario usuario = entityManager.find(Usuario.class, row.getLong("id"));
            assertThat(usuario.getNome()).isEqualTo(row.getString("nome"));
            assertThat(usuario.getEmail()).isEqualTo(row.getString("email"));
            assertThat(usuario.isAtivo()).isEqualTo(row.getBoolean("ativo"));
            assertThat(usuario.getPerfil().name()).isEqualTo(row.getString("perfil"));
            assertThat(usuario.getSenhaHash() == null).isEqualTo(row.getBoolean("sem_senha"));
            assertThat(usuario.getDataCadastro()).isEqualTo(
                row.getObject("data_cadastro", LocalDateTime.class).toInstant(ZoneOffset.UTC)
            );
            assertThat(usuario.getOcorrencias()).extracting(Ocorrencia::getId).containsExactlyElementsOf(
                jdbc.queryForList("SELECT id FROM ocorrencias WHERE usuario_id = ? ORDER BY id", Long.class, usuario.getId())
            );
            assertThat(usuario.getAnalises()).extracting(AnaliseRisco::getId).containsExactlyElementsOf(
                jdbc.queryForList("SELECT id FROM analises_risco WHERE usuario_id = ? ORDER BY id", Long.class, usuario.getId())
            );
        });
    }

    @Test
    void ocorrenciasPreserveMoneyDatesEnumsAndBothRelationships() {
        jdbc.query("SELECT * FROM ocorrencias", row -> {
            Ocorrencia ocorrencia = entityManager.find(Ocorrencia.class, row.getLong("id"));
            assertThat(ocorrencia.getUsuario().getId()).isEqualTo(row.getLong("usuario_id"));
            assertThat(ocorrencia.getTipoGolpe().getId()).isEqualTo(row.getLong("tipo_golpe_id"));
            assertThat(ocorrencia.getDescricao()).isEqualTo(row.getString("descricao"));
            assertThat(ocorrencia.getValorEnvolvido()).isEqualByComparingTo(row.getBigDecimal("valor_envolvido"));
            assertThat(ocorrencia.getDataOcorrencia()).isEqualTo(row.getObject("data_ocorrencia", LocalDate.class));
            assertThat(ocorrencia.getStatus().name()).isEqualTo(row.getString("status"));
            assertThat(ocorrencia.getDataRegistro()).isEqualTo(
                row.getObject("data_registro", LocalDateTime.class).toInstant(ZoneOffset.UTC)
            );
            assertThat(ocorrencia.getTipoGolpe().getOcorrencias()).extracting(Ocorrencia::getId)
                .containsExactlyElementsOf(jdbc.queryForList(
                    "SELECT id FROM ocorrencias WHERE tipo_golpe_id = ? ORDER BY id",
                    Long.class, ocorrencia.getTipoGolpe().getId()
                ));
        });
    }

    @Test
    void perguntasPreserveSmallintFieldsContentVersionAndResponses() {
        jdbc.query("SELECT * FROM perguntas_risco", row -> {
            PerguntaRisco pergunta = entityManager.find(PerguntaRisco.class, row.getLong("id"));
            assertThat(pergunta.getPergunta()).isEqualTo(row.getString("pergunta"));
            assertThat(pergunta.getPeso()).isEqualTo(row.getShort("peso"));
            assertThat(pergunta.getOrdem()).isEqualTo(row.getShort("ordem"));
            assertThat(pergunta.getVersao()).isEqualTo(row.getInt("versao"));
            assertThat(pergunta.isAtivo()).isEqualTo(row.getBoolean("ativo"));
            assertThat(pergunta.getRespostas()).extracting(RespostaRisco::getId).containsExactlyElementsOf(
                jdbc.queryForList("SELECT id FROM respostas_risco WHERE pergunta_id = ? ORDER BY id", Long.class, pergunta.getId())
            );
        });
    }

    @Test
    void analisesPreserveResultsVersionsAndOrderedHistory() {
        jdbc.query("SELECT * FROM analises_risco", row -> {
            AnaliseRisco analise = entityManager.find(AnaliseRisco.class, row.getLong("id"));
            assertThat(analise.getUsuario().getId()).isEqualTo(row.getLong("usuario_id"));
            assertThat(analise.getSituacao().name()).isEqualTo(row.getString("situacao"));
            assertThat(analise.getPontuacao()).isEqualTo(row.getObject("pontuacao", Integer.class));
            assertThat(analise.getClassificacao() == null ? null : analise.getClassificacao().name())
                .isEqualTo(row.getString("classificacao"));
            assertThat(analise.getPesoTotal()).isEqualTo(row.getInt("peso_total"));
            assertThat(analise.getPesoObtido()).isEqualTo(row.getInt("peso_obtido"));
            assertThat(analise.getVersaoModelo()).isEqualTo(row.getString("versao_modelo"));
            assertThat(analise.getVersaoLock()).isEqualTo(row.getLong("versao_lock"));
            assertThat(analise.getDataAnalise()).isEqualTo(
                row.getObject("data_analise", LocalDateTime.class).toInstant(ZoneOffset.UTC)
            );
            assertThat(analise.getRespostas()).extracting(RespostaRisco::getId).containsExactlyElementsOf(
                jdbc.queryForList("SELECT id FROM respostas_risco WHERE analise_id = ? ORDER BY ordem_snapshot, id",
                    Long.class, analise.getId())
            );
            assertThat(analise.getOrientacoes()).extracting(TextoOrdenado::getTexto).containsExactlyElementsOf(
                jdbc.queryForList("SELECT texto FROM analise_risco_orientacoes WHERE analise_id = ? ORDER BY ordem",
                    String.class, analise.getId())
            );
            assertThat(analise.getOrientacoes()).extracting(TextoOrdenado::getOrdem).containsExactlyElementsOf(
                jdbc.queryForList("SELECT ordem FROM analise_risco_orientacoes WHERE analise_id = ? ORDER BY ordem",
                    Short.class, analise.getId())
            );
        });
    }

    @Test
    void respostasReadTheirHistoricalSnapshotsAndRelationships() {
        jdbc.query("SELECT * FROM respostas_risco", row -> {
            RespostaRisco resposta = entityManager.find(RespostaRisco.class, row.getLong("id"));
            assertThat(resposta.getAnalise().getId()).isEqualTo(row.getLong("analise_id"));
            assertThat(resposta.getPergunta().getId()).isEqualTo(row.getLong("pergunta_id"));
            assertThat(resposta.isResposta()).isEqualTo(row.getBoolean("resposta"));
            assertThat(resposta.getPerguntaSnapshot()).isEqualTo(row.getString("pergunta_snapshot"));
            assertThat(resposta.getPesoSnapshot()).isEqualTo(row.getShort("peso_snapshot"));
            assertThat(resposta.getOrdemSnapshot()).isEqualTo(row.getShort("ordem_snapshot"));
            assertThat(resposta.getVersaoPergunta()).isEqualTo(row.getInt("versao_pergunta"));
        });
    }
}
