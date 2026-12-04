package br.webserver.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PathValidatorTest {

    @TempDir
    Path root;

    private PathValidator validator;

    @BeforeEach
    void setUp() {
        validator = new PathValidator(root);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/../segredo.txt",
            "/..%2f..%2fetc/passwd",
            "/%2e%2e/x",
            "/a/../../x",
            "/x%00.html",
            "/..\\windows",
            "/%2E%2E%5Cwindows",
            "/%zz"
    })
    void deveBloquearTentativasDeSairDaRaiz(String caminho) {
        assertThrows(AccessDeniedException.class, () -> validator.resolve(caminho));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/index.html", "/css/estilo.css", "/img/foto%20um.png", "/a/../index.html"})
    void devePermitirCaminhosDentroDaRaiz(String caminho) {
        assertDoesNotThrow(() -> validator.resolve(caminho));
    }

    @Test
    void barraDeveApontarParaIndexHtml() throws Exception {
        assertEquals("index.html", validator.resolve("/").getFileName().toString());
    }

    @Test
    void caminhoResolvidoFicaDentroDaRaiz() throws Exception {
        assertTrue(validator.resolve("/css/estilo.css").startsWith(root.toAbsolutePath().normalize()));
    }
}
