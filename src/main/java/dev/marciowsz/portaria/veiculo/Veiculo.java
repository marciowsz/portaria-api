package dev.marciowsz.portaria.veiculo;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Veiculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String placa;
    private String descricao;

    @Enumerated(EnumType.STRING)
    private Situacao situacao;

    private String motivoBloqueio;
    private Instant criadoEm;
    private Instant atualizadoEm;

    protected Veiculo() {}

    public Veiculo(String placa, String descricao, Instant agora) {
        this.placa = placa;
        this.descricao = descricao;
        this.situacao = Situacao.ATIVO;
        this.criadoEm = agora;
        this.atualizadoEm = agora;
    }

    void alterarDescricao(String descricao, Instant agora) {
        this.descricao = descricao;
        this.atualizadoEm = agora;
    }

    public void bloquear(String motivo, Instant agora) {
        this.situacao = Situacao.BLOQUEADO;
        this.motivoBloqueio = motivo;
        this.atualizadoEm = agora;
    }

    void desbloquear(Instant agora) {
        this.situacao = Situacao.ATIVO;
        this.motivoBloqueio = null;
        this.atualizadoEm = agora;
    }

    public boolean bloqueado() { return situacao == Situacao.BLOQUEADO; }

    public Long getId() { return id; }
    public String getPlaca() { return placa; }
    public String getDescricao() { return descricao; }
    public Situacao getSituacao() { return situacao; }
    public String getMotivoBloqueio() { return motivoBloqueio; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
}
