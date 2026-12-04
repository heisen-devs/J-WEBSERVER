package br.webserver.http;

import br.webserver.model.HttpRequest;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Interpreta o texto de uma requisição HTTP/1.x.
 * <p>
 * Regras do contrato:
 * - remove a query string, mas NÃO decodifica o caminho (isso é do PathValidator);
 * - NÃO fecha o InputStream;
 * - requisição vazia ou mal formada lança BadRequestException (400);
 * - cabeçalhos em minúsculas, método em maiúsculas; o corpo (POST) não é lido.
 */
public class HttpParser {

    private static final int MAX_LINE_BYTES = 8192;
    private static final int MAX_HEADERS = 100;

    public HttpRequest parse(InputStream in) throws BadRequestException, IOException {
        // Só ler bytes da requisição; o buffer evita uma chamada de sistema por byte.
        InputStream input = (in instanceof BufferedInputStream) ? in : new BufferedInputStream(in);

        String requestLine = readLine(input);
        if (requestLine == null || requestLine.isBlank()) {
            throw new BadRequestException("Requisição vazia");
        }

        String[] parts = requestLine.trim().split("\\s+");
        if (parts.length != 3) {
            throw new BadRequestException("Linha de requisição inválida");
        }

        String method = parts[0];
        String target = parts[1];
        String version = parts[2].toUpperCase(Locale.ROOT);

        if (!method.matches("[A-Za-z]+")) {
            throw new BadRequestException("Método inválido");
        }
        if (!version.startsWith("HTTP/")) {
            throw new BadRequestException("Versão HTTP inválida");
        }
        if (!target.startsWith("/")) {
            throw new BadRequestException("Caminho deve começar com /");
        }

        String path = stripQuery(target);

        Map<String, String> headers = new HashMap<>();
        while (true) {
            String line = readLine(input);
            if (line == null || line.isEmpty()) {
                break; // fim dos cabeçalhos
            }
            int colon = line.indexOf(':');
            if (colon <= 0) {
                throw new BadRequestException("Cabeçalho mal formado");
            }
            if (headers.size() >= MAX_HEADERS) {
                throw new BadRequestException("Cabeçalhos demais");
            }
            String name = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
            String value = line.substring(colon + 1).trim();
            headers.put(name, value);
        }

        return new HttpRequest(method.toUpperCase(Locale.ROOT), path, version, headers);
    }

    /** Corta ?query e #fragmento, sem decodificar nada. */
    private static String stripQuery(String target) {
        int cut = target.length();
        int q = target.indexOf('?');
        if (q >= 0) cut = Math.min(cut, q);
        int h = target.indexOf('#');
        if (h >= 0) cut = Math.min(cut, h);
        return target.substring(0, cut);
    }

    /** Lê uma linha terminada em \n (aceita \r\n). Retorna null se o fluxo acabou sem nenhum byte. */
    private static String readLine(InputStream in) throws IOException, BadRequestException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        boolean readAny = false;
        int b;
        while ((b = in.read()) != -1) {
            readAny = true;
            if (b == '\n') {
                break;
            }
            if (b != '\r') {
                buf.write(b);
                if (buf.size() > MAX_LINE_BYTES) {
                    throw new BadRequestException("Linha muito longa");
                }
            }
        }
        if (!readAny) {
            return null;
        }
        return buf.toString(StandardCharsets.ISO_8859_1);
    }
}
