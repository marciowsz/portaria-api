package dev.marciowsz.portaria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.marciowsz.portaria.seguranca.Operador;
import dev.marciowsz.portaria.seguranca.OperadorRepository;
import dev.marciowsz.portaria.seguranca.Papel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Testes de ponta a ponta: HTTP, segurança, regra, banco (H2 local ou PostgreSQL no CI) e auditoria. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FluxoPortariaTest {

    private static final String CHAVE_CAMERA = "chave-camera-teste";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired OperadorRepository operadores;
    @Autowired PasswordEncoder senhas;

    private String admin;
    private String operador;

    @BeforeEach
    void preparar() throws Exception {
        jdbc.update("delete from registro_auditoria");
        jdbc.update("delete from passagem");
        jdbc.update("delete from veiculo");
        if (operadores.findByUsuario("joana").isEmpty()) {
            operadores.save(new Operador("joana", senhas.encode("senha-da-joana"), "Joana", Papel.OPERADOR));
        }
        admin = login("admin", "senha-admin-teste");
        operador = login("joana", "senha-da-joana");
    }

    // ---------- auxiliares ----------

    private String login(String usuario, String senha) throws Exception {
        String resposta = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"" + usuario + "\",\"senha\":\"" + senha + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(resposta, "$.token");
    }

    private static String evento(String placa, String confianca, String horario, String status) {
        return """
                {"placa":"%s","confianca":%s,"horario":"%s","status":"%s",
                 "caminho_frame":"frames/p1.jpg","caminho_recorte":"recortes/p1.jpg","basculante":null}
                """.formatted(placa, confianca, horario, status);
    }

    private ResultActions enviar(String json) throws Exception {
        return mvc.perform(post("/eventos").header("X-API-Key", CHAVE_CAMERA)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long enviarERetornarId(String json) throws Exception {
        String r = enviar(json).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(r, "$.id")).longValue();
    }

    private void cadastrar(String placa) throws Exception {
        mvc.perform(post("/veiculos").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"placa\":\"" + placa + "\",\"descricao\":\"Caminhão da frota\"}"))
                .andExpect(status().isCreated());
    }

    private ResultActions acao(long id, String caminho, String json) throws Exception {
        return mvc.perform(post("/conferencias/" + id + "/" + caminho).header("Authorization", operador)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    // ---------- câmera ----------

    @Nested
    class Eventos {

        @Test
        void semChaveOuComChaveErradaRecebe401() throws Exception {
            String json = evento("ABC1D23", "0.91", "2026-10-27T08:14:03-03:00", "auto");
            mvc.perform(post("/eventos").contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isUnauthorized());
            mvc.perform(post("/eventos").header("X-API-Key", "errada").contentType(MediaType.APPLICATION_JSON)
                    .content(json)).andExpect(status().isUnauthorized());
        }

        @Test
        void tokenDeOperadorNaoServeParaEnviarEvento() throws Exception {
            mvc.perform(post("/eventos").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                            .content(evento("ABC1D23", "0.91", "2026-10-27T08:14:03-03:00", "auto")))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void veiculoCadastradoComLeituraConfiavelEhLiberado() throws Exception {
            cadastrar("ABC1D23");
            enviar(evento("abc-1d23", "0.91", "2026-10-27T08:14:03-03:00", "auto"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.decisao").value("LIBERADO"))
                    .andExpect(jsonPath("$.placaFinal").value("ABC1D23"))
                    .andExpect(jsonPath("$.pendente").value(false));
        }

        @Test
        void reenvioDoMesmoEventoNaoDuplica() throws Exception {
            String json = evento("ABC1D23", "0.91", "2026-10-27T08:14:03-03:00", "auto");
            long primeiro = enviarERetornarId(json);
            enviar(json).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(primeiro));
            assertThat(jdbc.queryForObject("select count(*) from passagem", Long.class)).isEqualTo(1L);
        }

        @Test
        void veiculoBloqueadoEhNegado() throws Exception {
            cadastrar("ABC1D23");
            mvc.perform(post("/veiculos/ABC1D23/bloqueio").header("Authorization", admin)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Contrato encerrado\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.situacao").value("BLOQUEADO"));
            enviar(evento("ABC1D23", "0.95", "2026-10-27T09:00:00-03:00", "auto"))
                    .andExpect(jsonPath("$.decisao").value("NEGADO"))
                    .andExpect(jsonPath("$.motivo").value("Veículo bloqueado: Contrato encerrado"));
        }

        @Test
        void confiancaLogoAbaixoDoMinimoNaoEhArredondadaParaCima() throws Exception {
            cadastrar("ABC1D23");
            enviar(evento("ABC1D23", "0.6999", "2026-10-27T08:20:00-03:00", "auto"))
                    .andExpect(jsonPath("$.decisao").value("CONFERENCIA"))
                    .andExpect(jsonPath("$.confianca").value(0.699));
        }

        @Test
        void bloqueioComMotivoLongoNaoDerrubaOEvento() throws Exception {
            cadastrar("ABC1D23");
            String motivo = "x".repeat(200);
            mvc.perform(post("/veiculos/ABC1D23/bloqueio").header("Authorization", admin)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"" + motivo + "\"}"))
                    .andExpect(status().isOk());
            enviar(evento("ABC1D23", "0.95", "2026-10-27T15:00:00-03:00", "auto"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.decisao").value("NEGADO"))
                    .andExpect(jsonPath("$.motivo").value(org.hamcrest.Matchers.hasLength(200)));
        }

        @Test
        void reenvioComNanossegundosContinuaIdempotente() throws Exception {
            String json = evento("ABC1D23", "0.91", "2026-10-27T08:14:03.123456789-03:00", "auto");
            long primeiro = enviarERetornarId(json);
            enviar(json).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(primeiro));
        }

        @Test
        void placaSemLetrasNemNumerosRecebe422() throws Exception {
            enviar(evento("---", "0.91", "2026-10-27T08:14:03-03:00", "auto"))
                    .andExpect(status().isUnprocessableContent());
        }

        @Test
        void eventoInvalidoRecebe400ComOsCampos() throws Exception {
            enviar("{\"placa\":\"ABC1D23\",\"confianca\":1.5,\"horario\":\"2026-10-27T08:14:03-03:00\",\"status\":\"talvez\"}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.campos.confianca").value("a confiança vai de 0 a 1"))
                    .andExpect(jsonPath("$.campos.status").exists());
        }

        @Test
        void historicoRegistraADecisaoAutomatica() throws Exception {
            long id = enviarERetornarId(evento("ABC1D23", "0.91", "2026-10-27T08:14:03-03:00", "auto"));
            mvc.perform(get("/passagens/" + id + "/historico").header("Authorization", operador))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].acao").value("DECISAO_AUTOMATICA"))
                    .andExpect(jsonPath("$[0].usuario").value("camera:portaria-1"));
        }
    }

    // ---------- conferência ----------

    @Nested
    class Conferencia {

        @Test
        void veiculoDesconhecidoEntraNaFilaEOperadorAprova() throws Exception {
            long id = enviarERetornarId(evento("XYZ9A88", "0.93", "2026-10-27T10:00:00-03:00", "auto"));

            mvc.perform(get("/conferencias").header("Authorization", operador))
                    .andExpect(jsonPath("$.content[*].id").value(hasItem((int) id)));

            acao(id, "aprovacao", "{\"observacao\":\"Visitante com agendamento\"}")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.decisao").value("LIBERADO"))
                    .andExpect(jsonPath("$.pendente").value(false))
                    .andExpect(jsonPath("$.resolvidoPor").value("joana"));

            // resolver de novo não é permitido
            acao(id, "aprovacao", "{}").andExpect(status().isConflict());
        }

        @Test
        void operadorCorrigePlacaELiberaPeloCadastro() throws Exception {
            cadastrar("OIX3C12");
            long id = enviarERetornarId(evento("PIX0B14", "0.62", "2026-10-27T11:00:00-03:00", "auto"));

            acao(id, "correcao", "{\"placa\":\"oix-3c12\"}")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.placaLida").value("PIX0B14"))
                    .andExpect(jsonPath("$.placaFinal").value("OIX3C12"))
                    .andExpect(jsonPath("$.decisao").value("LIBERADO"));

            mvc.perform(get("/passagens/" + id + "/historico").header("Authorization", operador))
                    .andExpect(jsonPath("$[1].acao").value("PLACA_CORRIGIDA"))
                    .andExpect(jsonPath("$[1].detalhe").value(org.hamcrest.Matchers.startsWith("PIX0B14 -> OIX3C12")));
        }

        @Test
        void correcaoParaPlacaSemCadastroContinuaPendenteAteNegar() throws Exception {
            long id = enviarERetornarId(evento("ABC1D2", "0.95", "2026-10-27T12:00:00-03:00", "auto"));

            acao(id, "correcao", "{\"placa\":\"ABC1D23\"}")
                    .andExpect(jsonPath("$.decisao").value("CONFERENCIA"))
                    .andExpect(jsonPath("$.pendente").value(true));

            acao(id, "negativa", "{\"motivo\":\"Sem agendamento\"}")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.decisao").value("NEGADO"));
        }

        @Test
        void naoLiberaVeiculoBloqueadoNaConferencia() throws Exception {
            cadastrar("ABC1D23");
            mvc.perform(post("/veiculos/ABC1D23/bloqueio").header("Authorization", admin)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Roubo\"}"));
            long id = enviarERetornarId(evento("ABC1D23", "0.40", "2026-10-27T13:00:00-03:00", "auto"));

            acao(id, "aprovacao", "{}").andExpect(status().isConflict());
        }

        @Test
        void correcaoComPlacaInvalidaRecebe422() throws Exception {
            long id = enviarERetornarId(evento("ABC1D2", "0.95", "2026-10-27T14:00:00-03:00", "auto"));
            acao(id, "correcao", "{\"placa\":\"123\"}").andExpect(status().isUnprocessableContent());
        }

        @Test
        void passagemInexistenteRecebe404() throws Exception {
            acao(999_999, "aprovacao", "{}").andExpect(status().isNotFound());
        }
    }

    // ---------- acesso ----------

    @Nested
    class Acesso {

        @Test
        void semTokenRecebe401() throws Exception {
            mvc.perform(get("/passagens")).andExpect(status().isUnauthorized());
        }

        @Test
        void senhaErradaRecebe401() throws Exception {
            mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"usuario\":\"admin\",\"senha\":\"errada\"}")).andExpect(status().isUnauthorized());
            mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"usuario\":\"ninguem\",\"senha\":\"errada\"}")).andExpect(status().isUnauthorized());
        }

        @Test
        void operadorConsultaMasNaoCadastraVeiculo() throws Exception {
            mvc.perform(get("/veiculos").header("Authorization", operador)).andExpect(status().isOk());
            mvc.perform(post("/veiculos").header("Authorization", operador).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"placa\":\"ABC1D23\",\"descricao\":\"x\"}")).andExpect(status().isForbidden());
        }

        @Test
        void placaRepetidaOuForaDoPadraoNoCadastro() throws Exception {
            cadastrar("ABC1D23");
            mvc.perform(post("/veiculos").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"placa\":\"abc1d23\",\"descricao\":\"de novo\"}")).andExpect(status().isConflict());
            mvc.perform(post("/veiculos").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"placa\":\"12345\",\"descricao\":\"x\"}")).andExpect(status().isUnprocessableContent());
        }

        @Test
        void ordenacaoPorCampoInexistenteRecebe400() throws Exception {
            mvc.perform(get("/passagens?sort=xyz").header("Authorization", operador))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void swaggerEHealthSaoPublicos() throws Exception {
            mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
            mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        }
    }
}
