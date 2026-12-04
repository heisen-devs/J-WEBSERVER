package br.webserver.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.webserver.dao.LogDao;
import br.webserver.http.HttpParser;
import br.webserver.model.LogAcesso;
import br.webserver.security.PathValidator;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Teste de integração com sockets reais, sem precisar de MySQL (DAO em memória). */
class WebServerIntegrationTest {

    /** DAO falso que guarda os logs em memória. */
    static class FakeDao implements LogDao {
        final List<LogAcesso> logs = Collections.synchronizedList(new ArrayList<>());
        @Override public void registrar(LogAcesso log) { logs.add(log); }
        @Override public List<LogAcesso> listarUltimos(int limite) { return new ArrayList<>(logs); }
    }

    @TempDir
    Path www;

    private FakeDao dao;
    private WebServer server;

    @BeforeEach
    void setUp() throws Exception {
        Files.writeString(www.resolve("index.html"), "<h1>Ola</h1>");
        Files.createDirectories(www.resolve("css"));
        Files.writeString(www.resolve("css/estilo.css"), "body{color:red}");
        dao = new FakeDao();
        server = new WebServer(0, new HttpParser(), new PathValidator(www), dao);
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    private String request(String raw) throws Exception {
        try (Socket s = new Socket("localhost", server.getPort())) {
            OutputStream out = s.getOutputStream();
            out.write(raw.getBytes(StandardCharsets.ISO_8859_1));
            out.flush();
            InputStream in = s.getInputStream();
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            in.transferTo(buf);
            return buf.toString(StandardCharsets.UTF_8);
        }
    }

    private String get(String path) throws Exception {
        return request("GET " + path + " HTTP/1.1\r\nHost: localhost\r\n\r\n");
    }

    private void aguardarLogs(int quantidade) throws InterruptedException {
        long limite = System.currentTimeMillis() + 3000;
        while (dao.logs.size() < quantidade && System.currentTimeMillis() < limite) {
            Thread.sleep(20);
        }
    }

    @Test
    void servePaginaHtml() throws Exception {
        String r = get("/");
        assertTrue(r.startsWith("HTTP/1.1 200 OK"));
        assertTrue(r.contains("Content-Type: text/html"));
        assertTrue(r.contains("<h1>Ola</h1>"));
        aguardarLogs(1);
        assertEquals(200, dao.logs.get(0).getStatus());
        assertTrue(dao.logs.get(0).isAutorizado());
    }

    @Test
    void serveCss() throws Exception {
        String r = get("/css/estilo.css");
        assertTrue(r.startsWith("HTTP/1.1 200 OK"));
        assertTrue(r.contains("Content-Type: text/css"));
    }

    @Test
    void arquivoInexistenteDa404() throws Exception {
        assertTrue(get("/nao-existe.html").startsWith("HTTP/1.1 404"));
        aguardarLogs(1);
        assertEquals(404, dao.logs.get(0).getStatus());
        assertTrue(dao.logs.get(0).isAutorizado());
    }

    @Test
    void pathTraversalDa403ERegistraComoNaoAutorizado() throws Exception {
        assertTrue(get("/..%2f..%2fetc/passwd").startsWith("HTTP/1.1 403"));
        assertTrue(get("/%2e%2e/x").startsWith("HTTP/1.1 403"));
        aguardarLogs(2);
        assertEquals(2, dao.logs.size());
        for (LogAcesso l : dao.logs) {
            assertEquals(403, l.getStatus());
            assertFalse(l.isAutorizado());
        }
    }

    @Test
    void postDa405() throws Exception {
        String r = request("POST /index.html HTTP/1.1\r\nHost: localhost\r\nContent-Length: 0\r\n\r\n");
        assertTrue(r.startsWith("HTTP/1.1 405"));
        assertTrue(r.contains("Allow: GET"));
    }

    @Test
    void requisicaoMalFormadaDa400ComMetodoTraco() throws Exception {
        assertTrue(request("LIXO\r\n\r\n").startsWith("HTTP/1.1 400"));
        aguardarLogs(1);
        assertEquals("-", dao.logs.get(0).getMetodo());
        assertEquals(400, dao.logs.get(0).getStatus());
    }

    @Test
    void falhaNoBancoNaoImpedeAEntrega() throws Exception {
        server.stop();
        LogDao quebrado = new LogDao() {
            @Override public void registrar(LogAcesso log) { throw new IllegalStateException("banco fora do ar"); }
            @Override public List<LogAcesso> listarUltimos(int limite) { return List.of(); }
        };
        server = new WebServer(0, new HttpParser(), new PathValidator(www), quebrado);
        server.start();
        assertTrue(get("/index.html").startsWith("HTTP/1.1 200 OK"));
    }

    @Test
    void atendeVariosClientesAoMesmoTempo() throws Exception {
        ExecutorService clientes = Executors.newFixedThreadPool(30);
        List<Future<String>> respostas = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            respostas.add(clientes.submit(() -> get("/index.html")));
        }
        for (Future<String> f : respostas) {
            assertTrue(f.get().startsWith("HTTP/1.1 200 OK"));
        }
        clientes.shutdown();
        aguardarLogs(60);
        assertEquals(60, dao.logs.size());
    }

    @Test
    void ligaEDesliga() {
        assertTrue(server.isRunning());
        server.stop();
        assertFalse(server.isRunning());
    }
}
