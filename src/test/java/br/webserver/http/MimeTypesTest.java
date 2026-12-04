package br.webserver.http;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MimeTypesTest {

    @Test
    void tiposConhecidos() {
        assertEquals("text/html; charset=utf-8", MimeTypes.of("index.html"));
        assertEquals("text/css; charset=utf-8", MimeTypes.of("estilo.css"));
        assertEquals("image/png", MimeTypes.of("FOTO.PNG"));
        assertEquals("image/jpeg", MimeTypes.of("a.jpeg"));
        assertEquals("image/jpeg", MimeTypes.of("a.jpg"));
    }

    @Test
    void tipoDesconhecidoUsaOctetStream() {
        assertEquals("application/octet-stream", MimeTypes.of("arquivo.xyz"));
        assertEquals("application/octet-stream", MimeTypes.of("semextensao"));
    }
}
