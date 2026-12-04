package jwebserver.http;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Resposta HTTP/1.1 pronta para ser escrita no socket. */
public final class RespostaHttp {

    private static final Map<String, String> TIPOS = Map.ofEntries(
            Map.entry("html", "text/html; charset=utf-8"),
            Map.entry("htm", "text/html; charset=utf-8"),
            Map.entry("css", "text/css; charset=utf-8"),
            Map.entry("js", "text/javascript; charset=utf-8"),
            Map.entry("txt", "text/plain; charset=utf-8"),
            Map.entry("svg", "image/svg+xml"),
            Map.entry("png", "image/png"),
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("gif", "image/gif"),
            Map.entry("webp", "image/webp"),
            Map.entry("ico", "image/x-icon"));

    private final int status;
    private final Map<String, String> cabecalhos = new LinkedHashMap<>();
    private final byte[] corpo;

    private RespostaHttp(int status, String tipo, byte[] corpo) {
        this.status = status;
        this.corpo = corpo;
        cabecalhos.put("Content-Type", tipo);
    }

    /** 200 OK com o conteúdo de um arquivo; o Content-Type vem da extensão. */
    public static RespostaHttp arquivo(String nomeArquivo, byte[] dados) {
        String ext = "";
        int ponto = nomeArquivo.lastIndexOf('.');
        if (ponto >= 0) ext = nomeArquivo.substring(ponto + 1).toLowerCase(Locale.ROOT);
        return new RespostaHttp(200, TIPOS.getOrDefault(ext, "application/octet-stream"), dados);
    }

    /** Página de erro simples (400, 403, 404, 405, 408, 500...). */
    public static RespostaHttp erro(int status) {
        String texto = frase(status);
        String html = "<!DOCTYPE html><html lang=\"pt-BR\"><head><meta charset=\"utf-8\"><title>"
                + status + " " + texto + "</title></head><body><h1>" + status + " - " + texto
                + "</h1><hr><small>J-WebServer</small></body></html>";
        return new RespostaHttp(status, "text/html; charset=utf-8", html.getBytes(StandardCharsets.UTF_8));
    }

    public RespostaHttp comCabecalho(String nome, String valor) {
        cabecalhos.put(nome, valor);
        return this;
    }

    public int getStatus() { return status; }

    /** Escreve status, cabeçalhos e (a menos que seja HEAD) o corpo. */
    public void escrever(OutputStream saida, boolean omitirCorpo) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("HTTP/1.1 ").append(status).append(' ').append(frase(status)).append("\r\n");
        sb.append("Date: ").append(DateTimeFormatter.RFC_1123_DATE_TIME
                .format(ZonedDateTime.now(ZoneOffset.UTC))).append("\r\n");
        sb.append("Server: J-WebServer/1.0\r\n");
        for (Map.Entry<String, String> h : cabecalhos.entrySet()) {
            sb.append(h.getKey()).append(": ").append(h.getValue()).append("\r\n");
        }
        sb.append("Content-Length: ").append(corpo.length).append("\r\n");
        sb.append("X-Content-Type-Options: nosniff\r\n");
        sb.append("Connection: close\r\n\r\n");

        saida.write(sb.toString().getBytes(StandardCharsets.ISO_8859_1));
        if (!omitirCorpo) {
            saida.write(corpo);
        }
    }

    private static String frase(int status) {
        return switch (status) {
            case 200 -> "OK";
            case 400 -> "Bad Request";
            case 403 -> "Forbidden";
            case 404 -> "Not Found";
            case 405 -> "Method Not Allowed";
            case 408 -> "Request Timeout";
            default -> "Internal Server Error";
        };
    }
}
