package br.webserver.http;

/** Requisição vazia ou mal formada (resulta em HTTP 400). */
public class BadRequestException extends Exception {
    private static final long serialVersionUID = 1L;

    public BadRequestException(String message) {
        super(message);
    }
}
