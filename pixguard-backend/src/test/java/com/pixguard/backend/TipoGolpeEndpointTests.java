package com.pixguard.backend;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "spring.jpa.hibernate.ddl-auto=validate",
    "spring.jpa.open-in-view=false",
    "spring.datasource.hikari.read-only=true"
})
@AutoConfigureMockMvc
class TipoGolpeEndpointTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void publicCatalogMatchesActiveMysqlRowsAndOrderedCollections() throws Exception {
        // Compare JPA's response with independent SQL reads; never modify the existing database.
        List<Map<String, Object>> expected = jdbc.query(
            "SELECT * FROM tipos_golpe WHERE ativo = TRUE ORDER BY id",
            (row, index) -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", row.getLong("id"));
                for (String field : List.of("slug", "nome", "categoria", "resumo", "descricao", "icon")) {
                    item.put(field, row.getString(field));
                }
                item.put("nivelPericulosidade", row.getString("nivel_periculosidade"));
                return item;
            }
        );
        for (Map<String, Object> item : expected) {
            item.put("sinais", jdbc.queryForList(
                "SELECT texto FROM tipo_golpe_sinais WHERE tipo_golpe_id = ? ORDER BY ordem",
                String.class, item.get("id")
            ));
            item.put("recomendacoes", jdbc.queryForList(
                "SELECT texto FROM tipo_golpe_orientacoes WHERE tipo_golpe_id = ? ORDER BY ordem",
                String.class, item.get("id")
            ));
        }

        mockMvc.perform(get("/api/public/tipos-golpe"))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(content().json(objectMapper.writeValueAsString(expected), JsonCompareMode.STRICT))
            .andExpect(header().doesNotExist("WWW-Authenticate"))
            .andExpect(header().doesNotExist("Location"));
    }
}
