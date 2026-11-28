package dev.marciowsz.portaria.comum;

/** Dado que passou na validação dos campos, mas não faz sentido para o negócio (ex.: placa fora do padrão). */
public class RequisicaoInvalidaException extends RuntimeException {

    public RequisicaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
