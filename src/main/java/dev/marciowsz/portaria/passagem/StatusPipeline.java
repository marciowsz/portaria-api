package dev.marciowsz.portaria.passagem;

import java.util.Locale;

/** O status que o leitor de placas manda no evento: {@code "auto"} ou {@code "conferencia"}. */
public enum StatusPipeline {
    AUTO, CONFERENCIA;

    public static StatusPipeline de(String valor) {
        return valueOf(valor.trim().toUpperCase(Locale.ROOT));
    }
}
