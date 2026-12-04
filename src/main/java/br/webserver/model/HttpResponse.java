package br.webserver.model;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Resposta HTTP pronta para ser escrita no socket.
 * Use as fábricas {@link #ok(byte[], String)} e {@link #error(int, String)}.
 */
public class HttpResponse {

    private final int status;
    private final String contentType;
    private final byte[] body;

    private HttpResponse(int status, String contentType, byte[] body) {
        this.status = status;
        this.contentType = contentType;
        this.body = body;
    }

    /** Resposta 200 com o conteúdo de um arquivo. */
    public static HttpResponse ok(byte[] body, String contentType) {
        return new HttpResponse(200, contentType, body);
    }

    /** Resposta de erro (400, 403, 404, 405, 500...) com uma página HTML simples. */
    public static HttpResponse error(int status, String message) {
        String reason = reasonPhrase(status);
        String html = "<!DOCTYPE html>\n<html lang=\"pt-BR\"><head><meta charset=\"utf-8\">"
                + "<title>" + status + " " + reason + "</title>"
                + "<style>body{font-family:sans-serif;background:#0f172a;color:#e2e8f0;"
                + "display:flex;align-items:center;justify-content:center;height:100vh;margin:0}"
                + "div{text-align:center}h1{font-size:4rem;margin:0;color:#38bdf8}"
                + "p{color:#94a3b8}</style></head><body><div>"
                + "<h1>" + status + "</h1><h2>" + reason + "</h2><p>" + escape(message) + "</p>"
                + "<small>J-WebServer</small></div></body></html>";
        return new HttpResponse(status, "text/html; charset=utf-8", html.getBytes(StandardCharsets.UTF_8));
    }

    public int getStatus() { return status; }

    /** Serializa a resposta completa: linha de status, cabeçalhos, linha em branco e corpo. */
    public byte[] toBytes() {
        StringBuilder head = new StringBuilder();
        head.append("HTTP/1.1 ").append(status).append(' ').append(reasonPhrase(status)).append("\r\n");
        head.append("Date: ").append(DateTimeFormatter.RFC_1123_DATE_TIME.format(ZonedDateTime.now(ZoneOffset.UTC))).append("\r\n");
        head.append("Server: J-WebServer\r\n");
        head.append("Content-Type: ").append(contentType).append("\r\n");
        head.append("Content-Length: ").append(body.length).append("\r\n");
        if (status == 405) {
            head.append("Allow: GET\r\n");
        }
        head.append("Connection: close\r\n");
        head.append("\r\n");

        ByteArrayOutputStream out = new ByteArrayOutputStream(head.length() + body.length);
        byte[] headBytes = head.toString().getBytes(StandardCharsets.ISO_8859_1);
        out.write(headBytes, 0, headBytes.length);
        out.write(body, 0, body.length);
        return out.toByteArray();
    }

    private static String reasonPhrase(int status) {
        switch (status) {
            case 200: return "OK";
            case 400: return "Bad Request";
            case 403: return "Forbidden";
            case 404: return "Not Found";
            case 405: return "Method Not Allowed";
            case 500: return "Internal Server Error";
            default:  return "Status " + status;
        }
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
