package br.webserver;

import br.webserver.dao.LogDao;
import br.webserver.network.WebServer;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Ponto de entrada em modo terminal (sem JavaFX).
 * Uso: mvn exec:java   (ou: mvn exec:java -Dexec.args="9090" para trocar a porta)
 */
public class Main {

    public static void main(String[] args) {
        AppConfig config;
        try {
            config = AppConfig.load(Path.of("config.properties"));
        } catch (IOException | RuntimeException e) {
            System.err.println("Erro ao ler config.properties: " + e.getMessage());
            return;
        }

        int port = config.getPort();
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Porta inválida: " + args[0]);
                return;
            }
        }

        LogDao dao = config.createDao();
        WebServer server = config.createServer(dao, port);

        try {
            server.start();
        } catch (IOException e) {
            System.err.println("Não foi possível abrir a porta " + port + ": " + e.getMessage());
            return;
        }

        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        System.out.println("J-WebServer no ar: http://localhost:" + port + "  (pasta: " + config.getRoot().toAbsolutePath() + ")");
        System.out.println("Pressione Ctrl+C para parar.");
    }
}
