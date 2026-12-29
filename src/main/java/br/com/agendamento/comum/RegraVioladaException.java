package br.com.agendamento.comum;

/** O pedido está bem escrito, mas uma regra da agenda não permite atendê-lo (409). */
public class RegraVioladaException extends RuntimeException {

    public RegraVioladaException(String mensagem) {
        super(mensagem);
    }
}
