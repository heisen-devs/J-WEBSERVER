package jwebserver;

import java.io.IOException;

import jwebserver.config.Configuracao;
import jwebserver.persistencia.ThreadSafeLogger;
import jwebserver.rede.OuvinteServidor;
import jwebserver.rede.ServidorWeb;

/** Roda o servidor só no terminal (sem JavaFX). Útil para testar o backend isoladamente. */
public class MainConsole {

    public static void main(String[] args) {
        Configuracao cfg = Configuracao.carregar();
        ThreadSafeLogger logger = new ThreadSafeLogger(cfg.getDbUrl(), cfg.getDbUsuario(), cfg.getDbSenha());
        ServidorWeb servidor = new ServidorWeb(cfg.getPorta(), cfg.getDiretorioBase(), logger);

        servidor.adicionarOuvinte(new OuvinteServidor() {
            @Override public void aoReceberLog(String linha) { System.out.println(linha); }
            @Override public void aoMudarConexoes(int conectados) { }
            @Override public void aoMudarStatus(boolean ligado) { }
        });

        Runtime.getRuntime().addShutdownHook(new Thread(servidor::parar));
        try {
            servidor.iniciar();
            System.out.println("Abra http://localhost:" + cfg.getPorta() + " (Ctrl+C para parar)");
        } catch (IOException e) {
            System.err.println("Não foi possível iniciar na porta " + cfg.getPorta() + ": " + e.getMessage());
        }
    }
}
