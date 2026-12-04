package br.webserver.security;

/** Lançada quando o caminho pedido tenta sair da pasta permitida (resulta em HTTP 403). */
public class AccessDeniedException extends Exception {
    private static final long serialVersionUID = 1L;

    public AccessDeniedException(String message) {
        super(message);
    }
}
