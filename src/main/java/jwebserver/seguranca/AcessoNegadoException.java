package jwebserver.seguranca;

/** Lançada quando o caminho solicitado não é permitido (vira resposta 403 + log de tentativa). */
public class AcessoNegadoException extends Exception {
    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}
