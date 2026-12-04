package br.webserver.model;

import java.time.LocalDateTime;

/** Registro de auditoria de uma requisição (uma linha da tabela acesso_log). */
public class LogAcesso {

    private final String ip;
    private final LocalDateTime dataHora;
    private final String metodo;
    private final String recurso;
    private final int status;
    private final boolean autorizado;

    public LogAcesso(String ip, LocalDateTime dataHora, String metodo,
                     String recurso, int status, boolean autorizado) {
        this.ip = ip;
        this.dataHora = dataHora;
        this.metodo = metodo;
        this.recurso = recurso;
        this.status = status;
        this.autorizado = autorizado;
    }

    public String getIp() { return ip; }
    public LocalDateTime getDataHora() { return dataHora; }
    public String getMetodo() { return metodo; }
    public String getRecurso() { return recurso; }
    public int getStatus() { return status; }
    public boolean isAutorizado() { return autorizado; }

    @Override
    public String toString() {
        return dataHora + " " + ip + " " + metodo + " " + recurso + " -> " + status
                + (autorizado ? "" : " [NÃO AUTORIZADO]");
    }
}
