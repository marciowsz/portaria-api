package dev.marciowsz.portaria.comum;

/** A requisição é válida, mas o estado atual do recurso não permite a operação. */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
