package br.webserver.model;

import java.util.Collections;
import java.util.Map;

/**
 * Requisição HTTP já interpretada pelo HttpParser.
 * Objeto imutável: o "path" fica BRUTO (sem query string e sem decodificar);
 * quem decodifica e valida é o PathValidator (módulo de segurança).
 */
public class HttpRequest {

    private final String method;
    private final String path;
    private final String version;
    private final Map<String, String> headers;

    public HttpRequest(String method, String path, String version, Map<String, String> headers) {
        this.method = method;
        this.path = path;
        this.version = version;
        this.headers = Collections.unmodifiableMap(headers);
    }

    /** Método em maiúsculas (GET, POST...). */
    public String getMethod() { return method; }

    /** Caminho bruto, sem query string (ex.: /img/foto%20um.png). */
    public String getPath() { return path; }

    /** Versão do protocolo (ex.: HTTP/1.1). */
    public String getVersion() { return version; }

    /** Cabeçalhos com nomes em minúsculas. */
    public Map<String, String> getHeaders() { return headers; }

    public String getHeader(String name) {
        return headers.get(name.toLowerCase());
    }

    @Override
    public String toString() {
        return method + " " + path + " " + version;
    }
}
