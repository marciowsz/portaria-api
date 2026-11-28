package dev.marciowsz.portaria.auditoria;

import java.time.Instant;

public record RegistroResponse(String acao, String detalhe, String usuario, Instant em) {

    public static RegistroResponse de(RegistroAuditoria r) {
        return new RegistroResponse(r.getAcao(), r.getDetalhe(), r.getUsuario(), r.getEm());
    }
}
