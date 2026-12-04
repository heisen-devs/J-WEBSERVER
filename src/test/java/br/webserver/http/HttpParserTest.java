package br.webserver.http;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import br.webserver.model.HttpRequest;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class HttpParserTest {

    private final HttpParser parser = new HttpParser();

    private static ByteArrayInputStream in(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.ISO_8859_1));
    }

    @Test
    void interpretaRequisicaoSimples() throws Exception {
        HttpRequest r = parser.parse(in("get /index.html HTTP/1.1\r\nHost: localhost\r\nUser-Agent: teste\r\n\r\n"));
        assertEquals("GET", r.getMethod());
        assertEquals("/index.html", r.getPath());
        assertEquals("HTTP/1.1", r.getVersion());
        assertEquals("localhost", r.getHeader("host"));
        assertEquals("teste", r.getHeaders().get("user-agent"));
    }

    @Test
    void removeQueryStringSemDecodificar() throws Exception {
        HttpRequest r = parser.parse(in("GET /img/foto%20um.png?x=1#topo HTTP/1.1\r\n\r\n"));
        assertEquals("/img/foto%20um.png", r.getPath());
    }

    @Test
    void naoDecodificaTraversal() throws Exception {
        HttpRequest r = parser.parse(in("GET /..%2f..%2fetc/passwd HTTP/1.1\r\n\r\n"));
        assertEquals("/..%2f..%2fetc/passwd", r.getPath());
    }

    @Test
    void requisicaoVaziaLancaBadRequest() {
        assertThrows(BadRequestException.class, () -> parser.parse(in("")));
        assertThrows(BadRequestException.class, () -> parser.parse(in("\r\n")));
    }

    @Test
    void requisicaoMalFormadaLancaBadRequest() {
        assertThrows(BadRequestException.class, () -> parser.parse(in("LIXO\r\n\r\n")));
        assertThrows(BadRequestException.class, () -> parser.parse(in("GET index.html HTTP/1.1\r\n\r\n")));
        assertThrows(BadRequestException.class, () -> parser.parse(in("GET / FTP/1.0\r\n\r\n")));
        assertThrows(BadRequestException.class, () -> parser.parse(in("GET / HTTP/1.1\r\nsem-dois-pontos\r\n\r\n")));
    }

    @Test
    void postNaoPrecisaLerCorpo() throws Exception {
        HttpRequest r = parser.parse(in("POST /x HTTP/1.1\r\nContent-Length: 3\r\n\r\nabc"));
        assertEquals("POST", r.getMethod());
    }
}
