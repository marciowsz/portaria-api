package dev.marciowsz.portaria.auditoria;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Linha imutável do histórico: quem fez o quê, em qual registro e quando. */
@Entity
@Table(name = "registro_auditoria")
public class RegistroAuditoria {

    public enum Entidade { PASSAGEM, VEICULO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Entidade entidade;

    private Long entidadeId;
    private String acao;
    private String detalhe;
    private String usuario;
    private Instant em;

    protected RegistroAuditoria() {}

    RegistroAuditoria(Entidade entidade, Long entidadeId, String acao, String detalhe, String usuario, Instant em) {
        this.entidade = entidade;
        this.entidadeId = entidadeId;
        this.acao = acao;
        this.detalhe = detalhe;
        this.usuario = usuario;
        this.em = em;
    }

    public Long getId() { return id; }
    public Entidade getEntidade() { return entidade; }
    public Long getEntidadeId() { return entidadeId; }
    public String getAcao() { return acao; }
    public String getDetalhe() { return detalhe; }
    public String getUsuario() { return usuario; }
    public Instant getEm() { return em; }
}
