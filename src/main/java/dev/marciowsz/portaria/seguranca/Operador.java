package dev.marciowsz.portaria.seguranca;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Operador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String usuario;
    private String senhaHash;
    private String nome;

    @Enumerated(EnumType.STRING)
    private Papel papel;

    protected Operador() {}

    public Operador(String usuario, String senhaHash, String nome, Papel papel) {
        this.usuario = usuario;
        this.senhaHash = senhaHash;
        this.nome = nome;
        this.papel = papel;
    }

    public Long getId() { return id; }
    public String getUsuario() { return usuario; }
    public String getSenhaHash() { return senhaHash; }
    public String getNome() { return nome; }
    public Papel getPapel() { return papel; }
}
