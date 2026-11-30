package dev.marciowsz.portaria.passagem;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

/** Um veículo passando pela câmera, com a leitura recebida e a decisão tomada. */
@Entity
public class Passagem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String camera;
    private String placaLida;
    private String placaFinal;

    @Column(precision = 4, scale = 3)
    private BigDecimal confianca;

    private OffsetDateTime horario;

    @Enumerated(EnumType.STRING)
    private StatusPipeline statusPipeline;

    private String caminhoFrame;
    private String caminhoRecorte;

    @Enumerated(EnumType.STRING)
    private Decisao decisao;

    private String motivo;
    private boolean pendente;
    private Instant recebidoEm;
    private String resolvidoPor;
    private Instant resolvidoEm;

    /** Trava otimista: dois operadores resolvendo a mesma conferência não sobrescrevem um ao outro. */
    @Version
    private Long versao;

    protected Passagem() {}

    Passagem(String camera, String placaLida, String placaFinal, BigDecimal confianca, OffsetDateTime horario,
             StatusPipeline statusPipeline, String caminhoFrame, String caminhoRecorte,
             RegraDeDecisao.Resultado resultado, Instant recebidoEm) {
        this.camera = camera;
        this.placaLida = placaLida;
        this.placaFinal = placaFinal;
        this.confianca = confianca;
        this.horario = horario;
        this.statusPipeline = statusPipeline;
        this.caminhoFrame = caminhoFrame;
        this.caminhoRecorte = caminhoRecorte;
        this.decisao = resultado.decisao();
        this.motivo = limitar(resultado.motivo());
        this.pendente = resultado.decisao() == Decisao.CONFERENCIA;
        this.recebidoEm = recebidoEm;
    }

    /** Resolve a conferência com uma decisão final, tomada por um operador. */
    public void resolver(Decisao decisaoFinal, String motivo, String operador, Instant agora) {
        if (decisaoFinal == Decisao.CONFERENCIA) {
            throw new IllegalArgumentException("Uma resolução precisa liberar ou negar.");
        }
        this.decisao = decisaoFinal;
        this.motivo = limitar(motivo);
        this.pendente = false;
        this.resolvidoPor = operador;
        this.resolvidoEm = agora;
    }

    /** O operador corrigiu a leitura; a passagem pode continuar pendente se o veículo não for cadastrado. */
    public void corrigirPlaca(String placa, RegraDeDecisao.Resultado resultado, String operador, Instant agora) {
        this.placaFinal = placa;
        if (resultado.decisao() == Decisao.CONFERENCIA) {
            this.motivo = limitar(resultado.motivo());
        } else {
            resolver(resultado.decisao(), resultado.motivo(), operador, agora);
        }
    }

    /** A coluna motivo tem 200 caracteres; um motivo de bloqueio longo não pode derrubar o registro da passagem. */
    private static String limitar(String texto) {
        return texto.length() <= 200 ? texto : texto.substring(0, 199) + "…";
    }

    public Long getId() { return id; }
    public String getCamera() { return camera; }
    public String getPlacaLida() { return placaLida; }
    public String getPlacaFinal() { return placaFinal; }
    public BigDecimal getConfianca() { return confianca; }
    public OffsetDateTime getHorario() { return horario; }
    public StatusPipeline getStatusPipeline() { return statusPipeline; }
    public String getCaminhoFrame() { return caminhoFrame; }
    public String getCaminhoRecorte() { return caminhoRecorte; }
    public Decisao getDecisao() { return decisao; }
    public String getMotivo() { return motivo; }
    public boolean isPendente() { return pendente; }
    public Instant getRecebidoEm() { return recebidoEm; }
    public String getResolvidoPor() { return resolvidoPor; }
    public Instant getResolvidoEm() { return resolvidoEm; }
}
