package br.webserver;

import br.webserver.dao.LogDao;
import br.webserver.dao.MySqlLogDao;
import br.webserver.http.HttpParser;
import br.webserver.network.WebServer;
import br.webserver.security.PathValidator;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Lê o config.properties (fora do Git) e monta os objetos do servidor.
 * Usado tanto pelo Main (terminal) quanto pela interface JavaFX.
 */
public class AppConfig {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/jwebserver?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Fortaleza";

    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;
    private final int port;
    private final Path root;

    private AppConfig(Properties p) {
        this.dbUrl = p.getProperty("db.url", DEFAULT_URL);
        this.dbUser = p.getProperty("db.user", "root");
        this.dbPassword = p.getProperty("db.password", "");
        this.port = Integer.parseInt(p.getProperty("server.port", "8080").trim());
        this.root = Path.of(p.getProperty("server.root", "www").trim());
    }

    /** Carrega o arquivo; se ele não existir, usa valores padrão e avisa. */
    public static AppConfig load(Path file) throws IOException {
        Properties p = new Properties();
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                p.load(in);
            }
        } else {
            System.err.println("[CONFIG] " + file + " não encontrado. Usando valores padrão "
                    + "(copie config.properties.example para config.properties e ajuste a senha do MySQL).");
        }
        return new AppConfig(p);
    }

    public int getPort() { return port; }
    public Path getRoot() { return root; }

    public LogDao createDao() {
        return new MySqlLogDao(dbUrl, dbUser, dbPassword);
    }

    public WebServer createServer(LogDao dao, int portOverride) {
        return new WebServer(portOverride, new HttpParser(), new PathValidator(root), dao);
    }

    public WebServer createServer(LogDao dao) {
        return createServer(dao, port);
    }
}
