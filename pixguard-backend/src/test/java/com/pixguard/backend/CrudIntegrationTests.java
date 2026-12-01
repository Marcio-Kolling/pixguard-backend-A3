package com.pixguard.backend;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import com.pixguard.backend.entity.Usuario;
import com.pixguard.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={
    "spring.datasource.url=${PIXGUARD_CRUD_TEST_URL}",
    "spring.jpa.hibernate.ddl-auto=validate",
    "spring.jpa.open-in-view=false"
})
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named="PIXGUARD_CRUD_TEST_URL",matches="jdbc:mysql://localhost:3306/pixguard_crud_test_[a-z0-9]+.*")
class CrudIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired UsuarioRepository users;
    @Autowired PasswordEncoder encoder;
    static final String PASSWORD="Senha-Ficticia-CRUD-2026!";
    static String hash;
    MockHttpSession admin,user,other;
    Long userId,otherId;

    @BeforeEach
    void fixturesInIsolatedDatabaseOnly() throws Exception {
        String schema=jdbc.queryForObject("SELECT DATABASE()",String.class);
        if(schema==null || !schema.matches("pixguard_crud_test_[a-z0-9]+")) throw new IllegalStateException("Banco de teste isolado obrigatório.");
        // These deletes run ONLY in the disposable schema. Requests commit normally, allowing rollback tests.
        for(String table:List.of("respostas_risco","analise_risco_orientacoes","analises_risco","ocorrencias",
                "tipo_golpe_sinais","tipo_golpe_orientacoes","perguntas_risco","tipos_golpe","usuarios")) jdbc.update("DELETE FROM "+table);
        if(hash==null) hash=encoder.encode(PASSWORD);
        var administrator=users.saveAndFlush(Usuario.cadastrar("Admin teste","admin@example.test",hash));
        userId=users.saveAndFlush(Usuario.cadastrar("Usuário teste","user@example.test",hash)).getId();
        otherId=users.saveAndFlush(Usuario.cadastrar("Outro teste","other@example.test",hash)).getId();
        jdbc.update("UPDATE usuarios SET perfil='ADMIN' WHERE id=?",administrator.getId());
        admin=login("admin@example.test");user=login("user@example.test");other=login("other@example.test");
    }
    MockHttpSession login(String email) throws Exception {
        return (MockHttpSession)mvc.perform(post("/api/auth/login").with(csrf()).param("email",email).param("senha",PASSWORD))
            .andExpect(status().isNoContent()).andExpect(header().doesNotExist("WWW-Authenticate"))
            .andReturn().getRequest().getSession(false);
    }
    ResultActions write(MockHttpServletRequestBuilder request,MockHttpSession session,Object body) throws Exception {
        if(session!=null)request.session(session);
        return mvc.perform(request.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }
    JsonNode body(ResultActions result) throws Exception { return json.readTree(result.andReturn().getResponse().getContentAsString()); }
    Map<String,Object> tipoInput(boolean ativo) {
        return Map.of("slug","golpe-teste","nome","Golpe de teste","categoria","Teste","resumo","Resumo de teste",
            "descricao","Descrição educativa de teste.","icon","phone","ativo",ativo,
            "sinais",List.of("Sinal A","Sinal B"),"recomendacoes",List.of("Confirme pelo canal oficial."));
    }
    long tipo() throws Exception { return body(write(post("/api/tipos-golpe"),admin,tipoInput(true)).andExpect(status().isCreated())).get("id").asLong(); }
    Map<String,Object> perguntaInput(String texto,int peso,boolean ativo) { return Map.of("texto",texto,"peso",peso,"ordem",1,"ativo",ativo); }
    long pergunta() throws Exception { return body(write(post("/api/perguntas"),admin,perguntaInput("Houve pedido urgente?",3,true)).andExpect(status().isCreated())).get("id").asLong(); }
    Map<String,Object> ocorrenciaInput(long tipo) { return Map.of("tipoGolpeId",tipo,"descricao","Contato desconhecido pediu uma transferência.","valor",new BigDecimal("125.50"),"data",LocalDate.now().toString(),"status","EM_ANALISE"); }
    long analise() throws Exception { return body(write(post("/api/analises"),user,Map.of("respostas",List.of())).andExpect(status().isCreated())).get("id").asLong(); }

    @Test void usuarioCrudHashesPasswordsAndRestrictsOwnership() throws Exception {
        var created=body(write(post("/api/usuarios"),null,Map.of("nome","Nova pessoa","email","NOVA@example.test","senha",PASSWORD))
            .andExpect(status().isCreated()).andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.senha").doesNotExist()).andExpect(jsonPath("$.senhaHash").doesNotExist())
            .andExpect(jsonPath("$.perfil").value("USUARIO")));
        long id=created.get("id").asLong();
        assertThat(encoder.matches(PASSWORD,users.findById(id).orElseThrow().getSenhaHash())).isTrue();
        MockHttpSession nova=login("nova@example.test");
        mvc.perform(get("/api/usuarios/"+id).session(nova)).andExpect(status().isOk());
        mvc.perform(get("/api/usuarios/"+id).session(user)).andExpect(status().isNotFound());
        mvc.perform(get("/api/usuarios").session(user)).andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios").session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(4));
        write(put("/api/usuarios/"+id),nova,Map.of("nome","Nome atualizado","email","novo@example.test"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Nome atualizado"));
        write(delete("/api/usuarios/"+id),nova,Map.of("senha","senha-incorreta")).andExpect(status().isForbidden());
        write(delete("/api/usuarios/"+id),nova,Map.of("senha",PASSWORD)).andExpect(status().isNoContent());
        assertThat(users.existsById(id)).isFalse();
    }

    @Test void catalogoCrudOrdersCollectionsAndHandlesInactiveRecords() throws Exception {
        long id=tipo();
        mvc.perform(get("/api/tipos-golpe/"+id)).andExpect(status().isOk());
        mvc.perform(get("/api/tipos-golpe/por-slug/golpe-teste")).andExpect(status().isOk());
        var changed=new HashMap<>(tipoInput(true));changed.put("sinais",List.of("Sinal B","Sinal C","Sinal A"));changed.put("nivelPericulosidade","ALTO");
        write(put("/api/tipos-golpe/"+id),admin,changed).andExpect(status().isOk())
            .andExpect(jsonPath("$.sinais[0]").value("Sinal B")).andExpect(jsonPath("$.nivelPericulosidade").value("ALTO"));
        assertThat(jdbc.queryForObject("SELECT MIN(ordem) FROM tipo_golpe_sinais WHERE tipo_golpe_id=?",Integer.class,id)).isEqualTo(1);
        changed.put("ativo",false);
        write(put("/api/tipos-golpe/"+id),admin,changed).andExpect(status().isOk());
        mvc.perform(get("/api/tipos-golpe")).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/tipos-golpe/"+id)).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/tipos-golpe/"+id).session(admin)).andExpect(status().isOk());
        mvc.perform(get("/api/tipos-golpe?incluirInativos=true").session(user)).andExpect(status().isForbidden());
        mvc.perform(get("/api/tipos-golpe?incluirInativos=true").session(admin)).andExpect(jsonPath("$.totalElements").value(1));
        write(delete("/api/tipos-golpe/"+id),admin,Map.of()).andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tipo_golpe_sinais",Long.class)).isZero();
    }

    @Test void perguntaCrudKeepsWeightsPrivateAndIncrementsVersion() throws Exception {
        long id=pergunta();
        mvc.perform(get("/api/perguntas/"+id)).andExpect(status().isOk()).andExpect(jsonPath("$.peso").doesNotExist());
        write(put("/api/perguntas/"+id),admin,perguntaInput("Texto atualizado?",5,true))
            .andExpect(status().isOk()).andExpect(jsonPath("$.versao").value(2));
        mvc.perform(get("/api/admin/perguntas").session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].peso").value(5));
        write(put("/api/perguntas/"+id),admin,perguntaInput("Texto atualizado?",5,false)).andExpect(status().isOk());
        mvc.perform(get("/api/perguntas")).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/perguntas/"+id)).andExpect(status().isNotFound());
        write(delete("/api/perguntas/"+id),admin,Map.of()).andExpect(status().isNoContent());
    }

    @Test void ocorrenciaCrudEnforcesOwnerAndProtectsReferences() throws Exception {
        long tipo=tipo();
        long id=body(write(post("/api/ocorrencias"),user,ocorrenciaInput(tipo)).andExpect(status().isCreated())).get("id").asLong();
        mvc.perform(get("/api/ocorrencias/"+id).session(user)).andExpect(status().isOk()).andExpect(jsonPath("$.usuarioId").value(userId));
        mvc.perform(get("/api/ocorrencias/"+id).session(other)).andExpect(status().isNotFound());
        mvc.perform(get("/api/ocorrencias/"+id).session(admin)).andExpect(status().isNotFound());
        mvc.perform(get("/api/ocorrencias").session(other)).andExpect(jsonPath("$.totalElements").value(0));
        write(put("/api/ocorrencias/"+id),other,ocorrenciaInput(tipo)).andExpect(status().isNotFound());
        write(delete("/api/ocorrencias/"+id),other,Map.of()).andExpect(status().isNotFound());
        write(delete("/api/tipos-golpe/"+tipo),admin,Map.of()).andExpect(status().isConflict());
        write(delete("/api/usuarios/"+userId),user,Map.of("senha",PASSWORD)).andExpect(status().isConflict());
        write(put("/api/tipos-golpe/"+tipo),admin,tipoInput(false)).andExpect(status().isOk());
        var changed=new HashMap<>(ocorrenciaInput(tipo));changed.put("status","CONCLUIDA");changed.put("valor",new BigDecimal("99.99"));
        write(put("/api/ocorrencias/"+id),user,changed).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONCLUIDA"));
        write(post("/api/ocorrencias"),user,ocorrenciaInput(tipo)).andExpect(status().isBadRequest());
        write(delete("/api/ocorrencias/"+id),user,Map.of()).andExpect(status().isNoContent());
        mvc.perform(get("/api/ocorrencias/"+id).session(user)).andExpect(status().isNotFound());
    }

    @Test void analiseAndRespostaCrudPreservesSnapshotsAndRejectsStaleVersions() throws Exception {
        long pergunta=pergunta(),analise=analise();
        long resposta=body(write(post("/api/respostas"),user,Map.of("analiseId",analise,"perguntaId",pergunta,"valor",true))
            .andExpect(status().isCreated())).get("id").asLong();
        mvc.perform(get("/api/respostas/"+resposta).session(user)).andExpect(status().isOk());
        mvc.perform(get("/api/respostas?analiseId="+analise).session(user)).andExpect(jsonPath("$.totalElements").value(1));
        write(post("/api/respostas"),user,Map.of("analiseId",analise,"perguntaId",pergunta,"valor",true)).andExpect(status().isConflict());
        write(put("/api/perguntas/"+pergunta),admin,perguntaInput("Conteúdo novo?",9,true)).andExpect(status().isOk());
        write(put("/api/respostas/"+resposta),user,Map.of("valor",false)).andExpect(status().isOk()).andExpect(jsonPath("$.valor").value(false));
        assertThat(jdbc.queryForObject("SELECT peso_snapshot FROM respostas_risco WHERE id=?",Integer.class,resposta)).isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT versao_pergunta FROM respostas_risco WHERE id=?",Integer.class,resposta)).isEqualTo(1);
        write(delete("/api/perguntas/"+pergunta),admin,Map.of()).andExpect(status().isConflict());
        var before=body(mvc.perform(get("/api/analises/"+analise).session(user)).andExpect(status().isOk()));
        long version=before.get("versao").asLong();
        write(put("/api/analises/"+analise),user,Map.of("versao",version,"respostas",List.of(Map.of("perguntaId",pergunta,"valor",true))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.pesoTotal").value(3));
        write(put("/api/analises/"+analise),user,Map.of("versao",version,"respostas",List.of())).andExpect(status().isConflict());
        write(delete("/api/respostas/"+resposta),user,Map.of()).andExpect(status().isNoContent());
        mvc.perform(get("/api/analises/"+analise).session(user)).andExpect(jsonPath("$.pesoTotal").value(0));
        write(delete("/api/analises/"+analise),user,Map.of()).andExpect(status().isNoContent());
        mvc.perform(get("/api/analises/"+analise).session(user)).andExpect(status().isNotFound());
    }

    @Test void analysesAndAnswersNeverLeakAcrossUsersOrAdmin() throws Exception {
        long question=pergunta(),analysis=analise();
        long answer=body(write(post("/api/respostas"),user,Map.of("analiseId",analysis,"perguntaId",question,"valor",true)).andExpect(status().isCreated())).get("id").asLong();
        for(MockHttpSession stranger:List.of(other,admin)) {
            mvc.perform(get("/api/analises/"+analysis).session(stranger)).andExpect(status().isNotFound());
            mvc.perform(get("/api/analises").session(stranger)).andExpect(jsonPath("$.totalElements").value(0));
            mvc.perform(get("/api/respostas/"+answer).session(stranger)).andExpect(status().isNotFound());
            mvc.perform(get("/api/respostas?analiseId="+analysis).session(stranger)).andExpect(status().isNotFound());
            write(put("/api/respostas/"+answer),stranger,Map.of("valor",false)).andExpect(status().isNotFound());
            write(delete("/api/respostas/"+answer),stranger,Map.of()).andExpect(status().isNotFound());
            write(delete("/api/analises/"+analysis),stranger,Map.of()).andExpect(status().isNotFound());
        }
    }

    @Test void finalizedResultsAreImmutableButOwnerCanDeleteAggregate() throws Exception {
        long question=pergunta();
        var analysis=body(write(post("/api/analises"),user,Map.of("respostas",List.of(Map.of("perguntaId",question,"valor",true)))).andExpect(status().isCreated()));
        long id=analysis.get("id").asLong(),answer=analysis.get("respostas").get(0).get("id").asLong();
        jdbc.update("UPDATE analises_risco SET situacao='FINALIZADA',pontuacao=100,classificacao='ALTO' WHERE id=?",id);
        jdbc.update("INSERT INTO analise_risco_orientacoes(analise_id,ordem,texto) VALUES (?,1,'Orientação histórica de teste')",id);
        write(put("/api/analises/"+id),user,Map.of("versao",analysis.get("versao").asLong(),"respostas",List.of())).andExpect(status().isConflict());
        write(put("/api/respostas/"+answer),user,Map.of("valor",false)).andExpect(status().isConflict());
        write(delete("/api/respostas/"+answer),user,Map.of()).andExpect(status().isConflict());
        write(post("/api/respostas"),user,Map.of("analiseId",id,"perguntaId",question,"valor",true)).andExpect(status().isConflict());
        write(delete("/api/analises/"+id),user,Map.of()).andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM respostas_risco WHERE analise_id=?",Long.class,id)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM analise_risco_orientacoes WHERE analise_id=?",Long.class,id)).isZero();
    }

    @Test void failedAnalysisCreationRollsBackAndDuplicateQuestionsAreRejected() throws Exception {
        long question=pergunta();
        write(post("/api/analises"),user,Map.of("respostas",List.of(Map.of("perguntaId",question,"valor",true),Map.of("perguntaId",Long.MAX_VALUE,"valor",true))))
            .andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM analises_risco",Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM respostas_risco",Long.class)).isZero();
        write(post("/api/analises"),user,Map.of("respostas",List.of(Map.of("perguntaId",question,"valor",true),Map.of("perguntaId",question,"valor",false))))
            .andExpect(status().isBadRequest());
        write(put("/api/perguntas/"+question),admin,perguntaInput("Inativa?",3,false)).andExpect(status().isOk());
        write(post("/api/analises"),user,Map.of("respostas",List.of(Map.of("perguntaId",question,"valor",true)))).andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM analises_risco",Long.class)).isZero();
    }

    @Test void validationAndUnknownFieldsPreventMassAssignment() throws Exception {
        var cadastro=new HashMap<String,Object>(Map.of("nome","Nova","email","new@example.test","senha",PASSWORD));cadastro.put("perfil","ADMIN");
        write(post("/api/usuarios"),null,cadastro).andExpect(status().isBadRequest());
        write(post("/api/usuarios"),null,Map.of("nome","","email","inválido","senha","curta")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.email").exists());
        long tipo=tipo();var occurrence=new HashMap<>(ocorrenciaInput(tipo));occurrence.put("usuarioId",otherId);
        write(post("/api/ocorrencias"),user,occurrence).andExpect(status().isBadRequest());
        occurrence.remove("usuarioId");occurrence.put("valor",new BigDecimal("-1.00"));
        write(post("/api/ocorrencias"),user,occurrence).andExpect(status().isBadRequest());
        occurrence.put("valor",new BigDecimal("1.001"));write(post("/api/ocorrencias"),user,occurrence).andExpect(status().isBadRequest());
        occurrence.put("valor",BigDecimal.ONE);occurrence.put("descricao","         x         ");
        write(post("/api/ocorrencias"),user,occurrence).andExpect(status().isBadRequest());
        write(post("/api/analises"),user,Map.of("respostas",List.of(),"pontuacao",100)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/tipos-golpe?size=101")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/ocorrencias?page=-1").session(user)).andExpect(status().isBadRequest());
    }

    @Test void duplicateEmailAndSlugReturnSafeConflictErrors() throws Exception {
        write(post("/api/usuarios"),null,Map.of("nome","Duplicado","email","USER@example.test","senha",PASSWORD))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONFLICT"));
        tipo();
        var result=write(post("/api/tipos-golpe"),admin,tipoInput(true)).andExpect(status().isConflict());
        assertThat(result.andReturn().getResponse().getContentAsString()).doesNotContain("INSERT","SQL","Exception","senha_hash");
    }

    @Test void adminRightsAndActiveAccountAreRechecked() throws Exception {
        write(post("/api/tipos-golpe"),user,tipoInput(true)).andExpect(status().isForbidden());
        write(post("/api/perguntas"),user,perguntaInput("Pergunta?",1,true)).andExpect(status().isForbidden());
        jdbc.update("UPDATE usuarios SET perfil='USUARIO' WHERE email='admin@example.test'");
        write(post("/api/tipos-golpe"),admin,tipoInput(true)).andExpect(status().isForbidden());
        jdbc.update("UPDATE usuarios SET ativo=FALSE WHERE id=?",userId);
        mvc.perform(get("/api/ocorrencias").session(user)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").with(csrf()).param("email","user@example.test").param("senha",PASSWORD)).andExpect(status().isUnauthorized());
    }

    @Test void realCsrfLoginLogoutFlowHasNoBrowserChallenge() throws Exception {
        var csrfResult=mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk()).andReturn();
        var session=(MockHttpSession)csrfResult.getRequest().getSession(false);
        var token=json.readTree(csrfResult.getResponse().getContentAsString());
        mvc.perform(post("/api/auth/login").session(session).param("email","user@example.test").param("senha",PASSWORD))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/login").session(session).header(token.get("headerName").asText(),token.get("token").asText())
            .param("email","user@example.test").param("senha",PASSWORD)).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(userId));
        mvc.perform(post("/api/analises").session(session).header(token.get("headerName").asText(),token.get("token").asText())
            .contentType(MediaType.APPLICATION_JSON).content("{\"respostas\":[]}")).andExpect(status().isForbidden());
        var renewed=body(mvc.perform(get("/api/auth/csrf").session(session)).andExpect(status().isOk()));
        mvc.perform(post("/api/auth/logout").session(session).header(renewed.get("headerName").asText(),renewed.get("token").asText()))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/ocorrencias")).andExpect(status().isUnauthorized()).andExpect(header().doesNotExist("WWW-Authenticate"));
        mvc.perform(get("/api/public/health")).andExpect(status().isOk());
    }

    String questionnaireTag() throws Exception {
        return mvc.perform(get("/api/perguntas/formulario")).andExpect(status().isOk())
            .andExpect(jsonPath("$.perguntas[0].peso").doesNotExist()).andReturn().getResponse().getHeader("ETag");
    }
    @Test void calculationPersistsAllThreeRiskLevelsAndSnapshots() throws Exception {
        int[] weights={3,2,3,4,2};List<Long> ids=new ArrayList<>();
        for(int n=0;n<weights.length;n++) ids.add(body(write(post("/api/perguntas"),admin,
            Map.of("texto","Pergunta "+n+"?","peso",weights[n],"ordem",n+1,"ativo",true))
            .andExpect(status().isCreated())).get("id").asLong());
        String tag=questionnaireTag();
        boolean[][] scenarios={{false,false,false,false,false},{true,true,false,false,false},{true,true,false,true,true},{true,true,true,true,true}};
        int[] expected={0,36,79,100};String[] risks={"BAIXO","MODERADO","ALTO","ALTO"};
        for(int scenario=0;scenario<scenarios.length;scenario++) {
            List<Map<String,Object>> answers=new ArrayList<>();
            for(int n=0;n<ids.size();n++) answers.add(Map.of("perguntaId",ids.get(n),"valor",scenarios[scenario][n]));
            var result=body(write(post("/api/analises/calcular").header("If-Match",tag),user,Map.of("respostas",answers))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.situacao").value("FINALIZADA")).andExpect(jsonPath("$.pontuacao").value(expected[scenario]))
                .andExpect(jsonPath("$.classificacao").value(risks[scenario])).andExpect(jsonPath("$.pesoTotal").value(14)));
            long id=result.get("id").asLong();
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM respostas_risco WHERE analise_id=?",Integer.class,id)).isEqualTo(5);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM analise_risco_orientacoes WHERE analise_id=?",Integer.class,id)).isGreaterThan(0);
            mvc.perform(get("/api/analises/"+id).session(other)).andExpect(status().isNotFound());
            write(put("/api/analises/"+id),user,Map.of("versao",result.get("versao").asLong(),"respostas",answers)).andExpect(status().isConflict());
        }
        write(put("/api/perguntas/"+ids.get(0)),admin,perguntaInput("Pergunta nova?",8,true)).andExpect(status().isOk());
        assertThat(jdbc.queryForList("SELECT peso_snapshot FROM respostas_risco WHERE pergunta_id=?",Integer.class,ids.get(0))).containsOnly(3);
        assertThat(jdbc.queryForList("SELECT pergunta_snapshot FROM respostas_risco WHERE pergunta_id=?",String.class,ids.get(0))).containsOnly("Pergunta 0?");
    }
    @Test void calculationRequiresExactCompleteAndCurrentQuestionnaire() throws Exception {
        long id=pergunta();String tag=questionnaireTag();
        var input=Map.of("respostas",List.of(Map.of("perguntaId",id,"valor",true)));
        write(post("/api/analises/calcular"),user,input).andExpect(status().is(428));
        write(post("/api/analises/calcular").header("If-Match","*"),user,input).andExpect(status().is(412));
        write(post("/api/analises/calcular").header("If-Match",tag),user,Map.of("respostas",List.of())).andExpect(status().isBadRequest());
        write(post("/api/analises/calcular").header("If-Match",tag),user,Map.of("respostas",List.of(Map.of("perguntaId",Long.MAX_VALUE,"valor",true)))).andExpect(status().isBadRequest());
        write(post("/api/analises/calcular").header("If-Match",tag),user,Map.of("respostas",List.of(Map.of("perguntaId",id,"valor",true),Map.of("perguntaId",id,"valor",false)))).andExpect(status().isBadRequest());
        write(post("/api/analises/calcular").header("If-Match",tag),user,Map.of("respostas",List.of(Map.of("perguntaId",id,"valor",true)),"pontuacao",100)).andExpect(status().isBadRequest());
        write(put("/api/perguntas/"+id),admin,perguntaInput("Mudou?",7,true)).andExpect(status().isOk());
        assertThat(questionnaireTag()).isNotEqualTo(tag);
        write(post("/api/analises/calcular").header("If-Match",tag),user,input).andExpect(status().is(412));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM analises_risco",Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM respostas_risco",Integer.class)).isZero();
    }
    @Test void draftFinalizationChecksOwnerVersionAndFinalState() throws Exception {
        long question=pergunta(),id=analise();String tag=questionnaireTag();
        var draft=body(mvc.perform(get("/api/analises/"+id).session(user)));
        var input=Map.of("versao",draft.get("versao").asLong(),"respostas",List.of(Map.of("perguntaId",question,"valor",false)));
        write(post("/api/analises/"+id+"/calcular").header("If-Match",tag),other,input).andExpect(status().isNotFound());
        write(post("/api/analises/"+id+"/calcular").header("If-Match",tag),user,
            Map.of("versao",999,"respostas",List.of(Map.of("perguntaId",question,"valor",false)))).andExpect(status().isConflict());
        write(post("/api/analises/"+id+"/calcular").header("If-Match",tag),user,input)
            .andExpect(status().isOk()).andExpect(jsonPath("$.pontuacao").value(0)).andExpect(jsonPath("$.situacao").value("FINALIZADA"));
        write(post("/api/analises/"+id+"/calcular").header("If-Match",tag),user,input).andExpect(status().isConflict());
    }
    @Test void staleDraftSnapshotsCannotBeSilentlyReinterpreted() throws Exception {
        long question=pergunta();
        var draft=body(write(post("/api/analises"),user,Map.of("respostas",List.of(Map.of("perguntaId",question,"valor",true)))).andExpect(status().isCreated()));
        long id=draft.get("id").asLong();
        write(put("/api/perguntas/"+question),admin,perguntaInput("Pergunta alterada?",8,true)).andExpect(status().isOk());
        write(post("/api/analises/"+id+"/calcular").header("If-Match",questionnaireTag()),user,
            Map.of("versao",draft.get("versao").asLong(),"respostas",List.of(Map.of("perguntaId",question,"valor",true)))).andExpect(status().isConflict());
        mvc.perform(get("/api/analises/"+id).session(user)).andExpect(jsonPath("$.situacao").value("RASCUNHO"))
            .andExpect(jsonPath("$.pesoTotal").value(3));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM analise_risco_orientacoes",Integer.class)).isZero();
    }
    @Test void questionnaireSetChangesInvalidateTokenAndEmptyCatalogIsRejected() throws Exception {
        mvc.perform(get("/api/perguntas/formulario")).andExpect(status().isConflict());
        long id=pergunta();String tag=questionnaireTag();
        long second=pergunta();assertThat(questionnaireTag()).isNotEqualTo(tag);
        write(post("/api/analises/calcular").header("If-Match",tag),user,
            Map.of("respostas",List.of(Map.of("perguntaId",id,"valor",true)))).andExpect(status().is(412));
        write(put("/api/perguntas/"+second),admin,perguntaInput("Inativa?",3,false)).andExpect(status().isOk());
        write(post("/api/analises/calcular").header("If-Match",questionnaireTag()),user,
            Map.of("respostas",List.of(Map.of("perguntaId",second,"valor",true)))).andExpect(status().isBadRequest());
        write(post("/api/analises/calcular").header("If-Match",questionnaireTag()),null,
            Map.of("respostas",List.of(Map.of("perguntaId",id,"valor",true)))).andExpect(status().isUnauthorized());
    }
}
