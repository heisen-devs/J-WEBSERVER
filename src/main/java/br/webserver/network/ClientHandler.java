package br.webserver.network;

import br.webserver.dao.LogDao;
import br.webserver.http.BadRequestException;
import br.webserver.http.HttpParser;
import br.webserver.http.MimeTypes;
import br.webserver.model.HttpRequest;
import br.webserver.model.HttpResponse;
import br.webserver.model.LogAcesso;
import br.webserver.security.AccessDeniedException;
import br.webserver.security.PathValidator;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

/**
 * Atende UMA conexão (roda dentro de uma thread do pool).
 * Fluxo: parse -> método -> validação do caminho -> arquivo -> resposta -> log (sempre, no finally).
 */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final HttpParser parser;
    private final PathValidator validator;
    private final LogDao dao;

    public ClientHandler(Socket socket, HttpParser parser, PathValidator validator, LogDao dao) {
        this.socket = socket;
        this.parser = parser;
        this.validator = validator;
        this.dao = dao;
    }

    @Override
    public void run() {
        String ip = socket.getInetAddress() != null ? socket.getInetAddress().getHostAddress() : "desconhecido";
        LocalDateTime momento = LocalDateTime.now();
        String metodo = "-";
        String recurso = "-";
        int status = 500;
        boolean autorizado = true;
        boolean registrar = true;

        try (Socket s = socket;
             InputStream in = s.getInputStream();
             OutputStream out = s.getOutputStream()) {

            HttpResponse resposta;
            try {
                HttpRequest req = parser.parse(in);
                metodo = req.getMethod();
                recurso = req.getPath();

                if (!"GET".equals(metodo)) {
                    resposta = HttpResponse.error(405, "Método não permitido. Este servidor só aceita GET.");
                } else {
                    try {
                        Path arquivo = validator.resolve(req.getPath());
                        if (!Files.isRegularFile(arquivo)) {
                            resposta = HttpResponse.error(404, "O recurso pedido não foi encontrado.");
                        } else {
                            try {
                                byte[] bytes = Files.readAllBytes(arquivo);
                                resposta = HttpResponse.ok(bytes, MimeTypes.of(arquivo.getFileName().toString()));
                            } catch (IOException e) {
                                resposta = HttpResponse.error(500, "Erro ao ler o arquivo.");
                            }
                        }
                    } catch (AccessDeniedException e) {
                        autorizado = false;
                        resposta = HttpResponse.error(403, "Acesso negado.");
                    }
                }
            } catch (BadRequestException e) {
                resposta = HttpResponse.error(400, "Requisição mal formada.");
            }

            status = resposta.getStatus();
            out.write(resposta.toBytes());
            out.flush();

        } catch (SocketTimeoutException e) {
            // Conexão aberta sem enviar nada (ex.: navegador "pré-conectando"): não é uma requisição.
            if ("-".equals(metodo)) {
                registrar = false;
            }
        } catch (IOException e) {
            // Cliente desconectou no meio da resposta; o status já foi decidido acima.
            System.err.println("[REDE] Conexão encerrada de " + ip + ": " + e.getMessage());
        } catch (RuntimeException e) {
            status = 500;
            System.err.println("[REDE] Erro inesperado ao atender " + ip + ": " + e);
        } finally {
            if (registrar) {
                System.out.println("[REQ] " + ip + " " + metodo + " " + recurso + " -> " + status
                        + (autorizado ? "" : " (BLOQUEADO)"));
                try {
                    dao.registrar(new LogAcesso(ip, momento, metodo, recurso, status, autorizado));
                } catch (RuntimeException e) {
                    // Mesmo que o DAO falhe de forma inesperada, o servidor continua.
                    System.err.println("[LOG] DAO lançou exceção: " + e);
                }
            }
        }
    }
}
