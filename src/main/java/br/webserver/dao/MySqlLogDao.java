package br.webserver.dao;

import br.webserver.model.LogAcesso;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementação do LogDao para MySQL 8 via JDBC.
 * - PreparedStatement sempre (evita SQL Injection);
 * - try-with-resources em Connection, PreparedStatement e ResultSet;
 * - uma conexão por chamada;
 * - falha no banco NUNCA derruba a entrega do arquivo.
 */
public class MySqlLogDao implements LogDao {

    private static final String INSERT =
            "INSERT INTO acesso_log (ip, data_hora, metodo, recurso, status, autorizado) VALUES (?, ?, ?, ?, ?, ?)";
    private static final String SELECT =
            "SELECT ip, data_hora, metodo, recurso, status, autorizado FROM acesso_log ORDER BY id DESC LIMIT ?";

    private final String url;
    private final String usuario;
    private final String senha;

    public MySqlLogDao(String url, String usuario, String senha) {
        this.url = url;
        this.usuario = usuario;
        this.senha = senha;
        // Se o MySQL estiver fora do ar, não prende a thread por muito tempo.
        DriverManager.setLoginTimeout(3);
    }

    @Override
    public void registrar(LogAcesso log) {
        try (Connection con = DriverManager.getConnection(url, usuario, senha);
             PreparedStatement ps = con.prepareStatement(INSERT)) {
            ps.setString(1, cortar(log.getIp(), 45));
            ps.setTimestamp(2, Timestamp.valueOf(log.getDataHora()));
            ps.setString(3, cortar(log.getMetodo(), 16));
            ps.setString(4, cortar(log.getRecurso(), 1000));
            ps.setInt(5, log.getStatus());
            ps.setBoolean(6, log.isAutorizado());
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[LOG] Falha ao gravar no banco (a entrega continua): " + e.getMessage());
        } catch (RuntimeException e) {
            System.err.println("[LOG] Erro inesperado ao gravar log: " + e);
        }
    }

    @Override
    public List<LogAcesso> listarUltimos(int limite) {
        List<LogAcesso> lista = new ArrayList<>();
        try (Connection con = DriverManager.getConnection(url, usuario, senha);
             PreparedStatement ps = con.prepareStatement(SELECT)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new LogAcesso(
                            rs.getString("ip"),
                            rs.getTimestamp("data_hora").toLocalDateTime(),
                            rs.getString("metodo"),
                            rs.getString("recurso"),
                            rs.getInt("status"),
                            rs.getBoolean("autorizado")));
                }
            }
        } catch (SQLException e) {
            System.err.println("[LOG] Falha ao consultar logs: " + e.getMessage());
        }
        return lista;
    }

    private static String cortar(String s, int max) {
        if (s == null) return "-";
        return s.length() <= max ? s : s.substring(0, max);
    }
}
