package dev.marciowsz.portaria;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** O perfil da versão online: dados de exemplo, operadores públicos e limite de volume. */
@SpringBootTest(properties = "portaria.camera.api-key=demo-camera-key")
@AutoConfigureMockMvc(addFilters = true)
@ActiveProfiles({"test", "demo"})
class DemoTest {

    @Autowired MockMvc mvc;

    private String login(String usuario) throws Exception {
        String r = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"" + usuario + "\",\"senha\":\"demo12345\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(r, "$.token");
    }

    @Test
    void sobeComDadosDeExemploEOperadoresPublicos() throws Exception {
        mvc.perform(get("/conferencias").header("Authorization", login("demo")))
                .andExpect(jsonPath("$.page.totalElements").value(3));
        mvc.perform(get("/veiculos").header("Authorization", login("demoadmin")))
                .andExpect(jsonPath("$.page.totalElements").value(4));
    }

    @Test
    void limitaOsEnviosDeEventosPorIp() throws Exception {
        int ultimo = 0;
        for (int i = 0; i <= 30; i++) {
            ultimo = mvc.perform(post("/eventos").header("X-API-Key", "demo-camera-key")
                            .header("X-Forwarded-For", "203.0.113.7")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"placa\":\"ABC1D23\",\"confianca\":0.9,\"horario\":\"2026-11-30T10:%02d:00-03:00\",\"status\":\"auto\"}"
                                    .formatted(i)))
                    .andReturn().getResponse().getStatus();
        }
        org.assertj.core.api.Assertions.assertThat(ultimo).isEqualTo(429);
    }
}
