package com.pixguard.backend;

import java.util.List;
import com.pixguard.backend.service.TipoGolpeService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest(controllers = {
    com.pixguard.backend.controller.HealthController.class,
    com.pixguard.backend.controller.TipoGolpeController.class
})
@org.springframework.context.annotation.Import(com.pixguard.backend.config.SecurityConfig.class)
class HealthEndpointTests {
    @MockitoBean
    private com.pixguard.backend.repository.UsuarioRepository users;


    @MockitoBean
    private TipoGolpeService tipoGolpeService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthIsPublicAndHealthy() throws Exception {
        mockMvc.perform(get("/api/public/health"))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value("healthy"))
            .andExpect(header().doesNotExist("WWW-Authenticate"))
            .andExpect(header().doesNotExist("Location"));
    }

    @Test
    void browserCanReadHealthWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/public/health").accept(MediaType.TEXT_HTML, MediaType.ALL))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("healthy"))
            .andExpect(header().doesNotExist("WWW-Authenticate"))
            .andExpect(header().doesNotExist("Location"));
    }

    @Test
    void otherEndpointsRemainBlocked() throws Exception {
        mockMvc.perform(get("/api/private/test"))
            .andExpect(status().isUnauthorized())
            .andExpect(header().doesNotExist("WWW-Authenticate"));
    }
    @Test
    void emptyCatalogIsPublicAndReturnsAnEmptyArray() throws Exception {
        org.mockito.Mockito.when(tipoGolpeService.listarAtivos()).thenReturn(List.of());
        mockMvc.perform(get("/api/public/tipos-golpe"))
            .andExpect(status().isOk())
            .andExpect(content().json("[]"))
            .andExpect(header().doesNotExist("WWW-Authenticate"));
    }

    @Test
    void catalogWritesRemainForbiddenEvenWithCsrfToken() throws Exception {
        for (org.springframework.http.HttpMethod method : List.of(
                org.springframework.http.HttpMethod.POST,
                org.springframework.http.HttpMethod.PUT,
                org.springframework.http.HttpMethod.DELETE)) {
            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                    .request(method, "/api/public/tipos-golpe")
                    .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void mappedPrivateResourcesRemainBlocked() throws Exception {
        for (String path : List.of("/api/usuarios", "/api/ocorrencias", "/api/analises", "/api/respostas")) {
            mockMvc.perform(get(path))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"));
        }
    }
}
