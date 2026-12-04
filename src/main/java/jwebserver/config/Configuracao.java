package jwebserver.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Lê o arquivo config.properties (se existir); caso contrário usa valores padrão. */
public final class Configuracao {

    private final int porta;
    private final String diretorioBase;
    private final String dbUrl;
    private final String dbUsuario;
    private final String dbSenha;

    private Configuracao(Properties p) {
        this.porta = Integer.parseInt(p.getProperty("servidor.porta", "8080").trim());
        this.diretorioBase = p.getProperty("servidor.diretorio", "www").trim();
        this.dbUrl = p.getProperty("db.url",
                "jdbc:mysql://localhost:3306/jwebserver?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Fortaleza").trim();
        this.dbUsuario = p.getProperty("db.usuario", "root").trim();
        this.dbSenha = p.getProperty("db.senha", "");
    }

    public static Configuracao carregar() {
        Properties props = new Properties();
        Path arquivo = Path.of("config.properties");
        if (Files.isRegularFile(arquivo)) {
            try (Reader r = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
                props.load(r);
            } catch (IOException e) {
                System.err.println("Não foi possível ler config.properties, usando padrões: " + e.getMessage());
            }
        }
        return new Configuracao(props);
    }

    public int getPorta() { return porta; }
    public String getDiretorioBase() { return diretorioBase; }
    public String getDbUrl() { return dbUrl; }
    public String getDbUsuario() { return dbUsuario; }
    public String getDbSenha() { return dbSenha; }
}
