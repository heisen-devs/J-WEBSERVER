package jwebserver.http;

/** Lançada quando os bytes recebidos não formam uma requisição HTTP válida (vira resposta 400). */
public class RequisicaoInvalidaException extends Exception {
    public RequisicaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
