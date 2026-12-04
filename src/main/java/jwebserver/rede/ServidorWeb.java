package jwebserver.rede;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

import jwebserver.persistencia.ThreadSafeLogger;
import jwebserver.seguranca.SegurancaArquivos;

/** Network Engine: escuta no ServerSocket e entrega cada conexão a uma thread (ClienteHandler). */
public class ServidorWeb {

    private static final int MAX_THREADS = 50;
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final int porta;
    private final String diretorioBase;
    private final ThreadSafeLogger logger;
    private final SegurancaArquivos seguranca = new SegurancaArquivos();
    private final List<OuvinteServidor> ouvintes = new CopyOnWriteArrayList<>();
    private final AtomicInteger conectados = new AtomicInteger();

    private ServerSocket serverSocket;
    private ExecutorService pool;
    private volatile boolean ligado;

    public ServidorWeb(int porta, String diretorioBase, ThreadSafeLogger logger) {
        this.porta = porta;
        this.diretorioBase = diretorioBase;
        this.logger = logger;
    }

    public void adicionarOuvinte(OuvinteServidor o) { ouvintes.add(o); }

    public boolean isLigado() { return ligado; }
    public int getPorta() { return porta; }

    public synchronized void iniciar() throws IOException {
        if (ligado) return;
        serverSocket = new ServerSocket(porta);
        pool = Executors.newFixedThreadPool(MAX_THREADS);
        ligado = true;
        Thread aceitador = new Thread(this::loopAceitacao, "j-webserver-aceitador");
        aceitador.start();
        ouvintes.forEach(o -> o.aoMudarStatus(true));
        notificar("[INFO] Servidor ligado na porta " + porta + " (pasta: " + diretorioBase + ")");
    }

    public synchronized void parar() {
        if (!ligado) return;
        ligado = false;
        try {
            serverSocket.close(); // destrava o accept()
        } catch (IOException ignorada) {
            // já estamos desligando
        }
        pool.shutdownNow();
        ouvintes.forEach(o -> o.aoMudarStatus(false));
        notificar("[INFO] Servidor desligado");
    }

    private void loopAceitacao() {
        while (ligado) {
            try {
                Socket cliente = serverSocket.accept();
                try {
                    pool.execute(new ClienteHandler(cliente, this));
                } catch (RejectedExecutionException e) {
                    cliente.close();
                }
            } catch (SocketException e) {
                if (ligado) {
                    notificar("[ERRO] Socket do servidor falhou: " + e.getMessage());
                }
                break;
            } catch (IOException e) {
                notificar("[ERRO] Falha ao aceitar conexão: " + e.getMessage());
            }
        }
    }

    // ---- usados pelo ClienteHandler (mesmo pacote) ----

    ThreadSafeLogger getLogger() { return logger; }
    SegurancaArquivos getSeguranca() { return seguranca; }
    String getDiretorioBase() { return diretorioBase; }

    void conexaoAberta() {
        int n = conectados.incrementAndGet();
        ouvintes.forEach(o -> o.aoMudarConexoes(n));
    }

    void conexaoFechada() {
        int n = conectados.decrementAndGet();
        ouvintes.forEach(o -> o.aoMudarConexoes(n));
    }

    void notificarRequisicao(String ip, String metodo, String recurso, int status) {
        notificar(String.format("%s  %-15s %-5s %s  -> %d", LocalTime.now().format(HORA), ip, metodo, recurso, status));
    }

    void notificar(String linha) {
        ouvintes.forEach(o -> o.aoReceberLog(linha));
    }
}
