package jwebserver.rede;

import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

import jwebserver.http.HttpParser;
import jwebserver.http.RequisicaoHttp;
import jwebserver.http.RequisicaoInvalidaException;
import jwebserver.http.RespostaHttp;
import jwebserver.seguranca.AcessoNegadoException;

/** Atende UMA conexão numa thread própria: lê a requisição, valida, responde e registra no banco. */
class ClienteHandler implements Runnable {

    private static final int TIMEOUT_MS = 5000;

    private final Socket socket;
    private final ServidorWeb servidor;

    ClienteHandler(Socket socket, ServidorWeb servidor) {
        this.socket = socket;
        this.servidor = servidor;
    }

    @Override
    public void run() {
        servidor.conexaoAberta();
        String ip = socket.getInetAddress().getHostAddress();
        String metodo = "-";
        String recurso = "-";
        int status = 0;
        boolean registrar = true;

        try (Socket s = socket) {
            s.setSoTimeout(TIMEOUT_MS);
            RespostaHttp resposta;
            boolean omitirCorpo = false;
            try {
                RequisicaoHttp req = HttpParser.interpretar(s.getInputStream());
                if (req == null) { // conexão vazia (navegador abrindo conexão "de reserva")
                    registrar = false;
                    return;
                }
                metodo = req.getMetodo();
                recurso = req.getAlvo();
                omitirCorpo = metodo.equals("HEAD");
                resposta = processar(req);
            } catch (RequisicaoInvalidaException e) {
                resposta = RespostaHttp.erro(400);
            } catch (SocketTimeoutException e) {
                resposta = RespostaHttp.erro(408);
            }
            status = resposta.getStatus();

            OutputStream saida = s.getOutputStream();
            resposta.escrever(saida, omitirCorpo);
            saida.flush();
        } catch (IOException e) {
            servidor.notificar("[ERRO] E/S com " + ip + ": " + e.getMessage());
        } catch (RuntimeException e) {
            status = 500;
            servidor.notificar("[ERRO] Falha inesperada atendendo " + ip + ": " + e);
        } finally {
            if (registrar && status > 0) {
                servidor.notificarRequisicao(ip, metodo, recurso, status);
                registrarNoBanco(ip, recurso, status);
            }
            servidor.conexaoFechada();
        }
    }

    private RespostaHttp processar(RequisicaoHttp req) {
        String metodo = req.getMetodo();
        if (!metodo.equals("GET") && !metodo.equals("HEAD")) {
            return RespostaHttp.erro(405).comCabecalho("Allow", "GET, HEAD");
        }

        String caminho = req.getCaminho();
        if (caminho.endsWith("/")) {
            caminho += "index.html";
        }

        try {
            servidor.getSeguranca().caminhoPermitido(caminho, servidor.getDiretorioBase());
            Path arquivo = servidor.getSeguranca().resolverCaminho(caminho, servidor.getDiretorioBase());

            if (!Files.isRegularFile(arquivo)) {
                return RespostaHttp.erro(404);
            }
            return RespostaHttp.arquivo(arquivo.getFileName().toString(), Files.readAllBytes(arquivo));

        } catch (AcessoNegadoException e) {
            servidor.notificar("[ALERTA] Acesso negado: " + e.getMessage());
            return RespostaHttp.erro(403);
        } catch (IOException e) {
            servidor.notificar("[ERRO] Leitura de arquivo: " + e.getMessage());
            return RespostaHttp.erro(500);
        }
    }

    /** Erro no banco NUNCA pode impedir a entrega: já respondemos ao cliente antes de chegar aqui. */
    private void registrarNoBanco(String ip, String recurso, int status) {
        try {
            servidor.getLogger().registrarAcesso(ip, recurso, status);
        } catch (SQLException e) {
            servidor.notificar("[AVISO] Falha ao gravar log no banco (entrega mantida): " + e.getMessage());
        }
    }
}
