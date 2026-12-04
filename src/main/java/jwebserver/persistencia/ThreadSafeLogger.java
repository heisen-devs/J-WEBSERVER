package jwebserver.persistencia;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * Database Logger (DAO): grava cada acesso na tabela logs_acesso.
 * Seguro para várias threads (método synchronized). A data/hora é gerada aqui dentro.
 * Tentativas bloqueadas (403) entram na mesma tabela e aparecem na view vw_tentativas_nao_autorizadas.
 */
public class ThreadSafeLogger {

    private static final String INSERT =
            "INSERT INTO logs_acesso (ip_cliente, data_hora, recurso, status_http) VALUES (?, ?, ?, ?)";
    private static final int MAX_RECURSO = 2048;

    private final String url;
    private final String usuario;
    private final String senha;

    public ThreadSafeLogger(String url, String usuario, String senha) {
        this.url = url;
        this.usuario = usuario;
        this.senha = senha;
        DriverManager.setLoginTimeout(3); // banco fora do ar não pode prender as threads por muito tempo
    }

    public synchronized void registrarAcesso(String ip, String caminho, int statusHttp) throws SQLException {
        String recurso = caminho == null ? "-" : caminho;
        if (recurso.length() > MAX_RECURSO) {
            recurso = recurso.substring(0, MAX_RECURSO);
        }
        try (Connection con = DriverManager.getConnection(url, usuario, senha);
             PreparedStatement ps = con.prepareStatement(INSERT)) {
            ps.setString(1, ip);
            ps.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(3, recurso);
            ps.setInt(4, statusHttp);
            ps.executeUpdate();
        }
    }
}
