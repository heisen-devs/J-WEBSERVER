package br.webserver.dao;

import br.webserver.model.LogAcesso;

import java.util.List;

/** Contrato de persistência dos logs (padrão DAO). */
public interface LogDao {

    /** Grava um log. NUNCA lança exceção: se falhar, só avisa em System.err. */
    void registrar(LogAcesso log);

    /** Últimos registros, do mais novo para o mais antigo. */
    List<LogAcesso> listarUltimos(int limite);
}
