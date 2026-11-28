package dev.marciowsz.portaria.comum;

import java.util.Locale;
import java.util.regex.Pattern;

/** Regras de formato de placa brasileira: antiga (ABC1234) e Mercosul (ABC1D23). */
public final class Placa {

    private static final Pattern FORMATO = Pattern.compile("^[A-Z]{3}[0-9][A-Z0-9][0-9]{2}$");

    private Placa() {}

    /** Deixa só letras e números, em maiúsculas: " abc-1d23 " vira "ABC1D23". */
    public static String normalizar(String placa) {
        if (placa == null) {
            return "";
        }
        return placa.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }

    public static boolean valida(String placaNormalizada) {
        return placaNormalizada != null && FORMATO.matcher(placaNormalizada).matches();
    }
}
