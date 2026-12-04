package br.webserver.network;

import br.webserver.dao.LogDao;
import br.webserver.http.HttpParser;
import br.webserver.security.PathValidator;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Motor de rede: ServerSocket + pool fixo de 20 threads.
 * Funciona sem JavaFX; a interface gráfica só usa start(), stop(), isRunning() e getActiveConnections().
 */
public class WebServer {

    private static final int POOL_SIZE = 20;
    private static final int SO_TIMEOUT_MS = 5000;

    private final int port;
    private final HttpParser parser;
    private final PathValidator validator;
    private final LogDao dao;
    private final AtomicInteger activeConnections = new AtomicInteger();

    private volatile boolean running;
    private ServerSocket serverSocket;
    private ExecutorService pool;
    private Thread acceptThread;

    public WebServer(int port, HttpParser parser, PathValidator validator, LogDao dao) {
        this.port = port;
        this.parser = parser;
        this.validator = validator;
        this.dao = dao;
    }

    /** Abre a porta e passa a aceitar conexões em outra thread. */
    public synchronized void start() throws IOException {
        if (running) {
            return;
        }
        ServerSocket ss = new ServerSocket();
        ss.setReuseAddress(true);
        ss.bind(new InetSocketAddress(port));

        serverSocket = ss;
        pool = Executors.newFixedThreadPool(POOL_SIZE);
        running = true;

        acceptThread = new Thread(() -> acceptLoop(ss), "webserver-accept");
        acceptThread.start();
    }

    /** Para de aceitar conexões e encerra o pool. */
    public synchronized void stop() {
        if (!running) {
            return;
        }
        running = false;
        try {
            serverSocket.close(); // desbloqueia o accept()
        } catch (IOException e) {
            System.err.println("[REDE] Erro ao fechar o ServerSocket: " + e.getMessage());
        }
        pool.shutdown();
        try {
            if (!pool.awaitTermination(2, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    public boolean isRunning() {
        return running;
    }

    /** Conexões sendo atendidas neste momento (usado pelo JavaFX). */
    public int getActiveConnections() {
        return activeConnections.get();
    }

    /** Porta realmente aberta (útil quando se pede porta 0 nos testes). */
    public int getPort() {
        ServerSocket ss = serverSocket;
        return (ss != null && running) ? ss.getLocalPort() : port;
    }

    private void acceptLoop(ServerSocket ss) {
        while (running) {
            try {
                Socket socket = ss.accept();
                dispatch(socket);
            } catch (IOException e) {
                if (!running || ss.isClosed()) {
                    break; // parada normal
                }
                System.err.println("[REDE] Erro no accept (servidor continua): " + e.getMessage());
            } catch (RuntimeException e) {
                System.err.println("[REDE] Erro inesperado no accept (servidor continua): " + e);
            }
        }
    }

    private void dispatch(Socket socket) {
        try {
            socket.setSoTimeout(SO_TIMEOUT_MS);
        } catch (IOException e) {
            closeQuietly(socket);
            return;
        }
        activeConnections.incrementAndGet();
        try {
            pool.execute(() -> {
                try {
                    new ClientHandler(socket, parser, validator, dao).run();
                } finally {
                    activeConnections.decrementAndGet();
                }
            });
        } catch (RejectedExecutionException e) {
            activeConnections.decrementAndGet();
            closeQuietly(socket);
        }
    }

    private static void closeQuietly(Socket socket) {
        try {
            socket.close();
        } catch (IOException ignored) {
            // nada a fazer
        }
    }
}
