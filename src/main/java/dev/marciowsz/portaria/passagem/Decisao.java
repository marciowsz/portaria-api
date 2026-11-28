package dev.marciowsz.portaria.passagem;

public enum Decisao {
    /** Cancela abre. */
    LIBERADO,
    /** Cancela não abre. */
    NEGADO,
    /** Um operador precisa olhar antes de decidir. */
    CONFERENCIA
}
