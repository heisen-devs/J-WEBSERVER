package br.webserver.ui;

import br.webserver.AppConfig;
import br.webserver.dao.LogDao;
import br.webserver.model.LogAcesso;
import br.webserver.network.WebServer;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * BÔNUS: console de monitoramento em JavaFX.
 * Mostra Ligado/Desligado, conexões ativas e o Log Viewer em tempo real (lido do banco via LogDao).
 * Execução: mvn javafx:run
 * O servidor (pacote network) NÃO depende desta classe.
 */
public class MonitorApp extends Application {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private WebServer server;
    private LogDao dao;
    private int port;

    private final Label lblStatus = new Label();
    private final Label lblConexoes = new Label();
    private final Button btnIniciar = new Button("Iniciar");
    private final Button btnParar = new Button("Parar");
    private final ListView<String> logView = new ListView<>(FXCollections.observableArrayList());

    private ScheduledExecutorService poller;
    private Timeline statusTimer;

    @Override
    public void start(Stage stage) throws IOException {
        AppConfig config = AppConfig.load(Path.of("config.properties"));
        port = config.getPort();
        dao = config.createDao();
        server = config.createServer(dao);

        lblStatus.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        lblConexoes.setStyle("-fx-font-size: 14px;");

        btnIniciar.setOnAction(e -> iniciar());
        btnParar.setOnAction(e -> parar());

        HBox botoes = new HBox(10, btnIniciar, btnParar);
        Label titulo = new Label("Log de requisições (últimas 50)");
        VBox.setVgrow(logView, Priority.ALWAYS);

        VBox root = new VBox(10, lblStatus, lblConexoes, botoes, titulo, logView);
        root.setPadding(new Insets(12));

        atualizarStatus();

        statusTimer = new Timeline(new KeyFrame(Duration.millis(500), e -> atualizarStatus()));
        statusTimer.setCycleCount(Timeline.INDEFINITE);
        statusTimer.play();

        // A consulta ao banco roda fora da thread da interface para não travar a janela.
        poller = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "log-viewer-poller");
            t.setDaemon(true);
            return t;
        });
        poller.scheduleWithFixedDelay(this::atualizarLogs, 0, 1, TimeUnit.SECONDS);

        stage.setTitle("J-WebServer - Monitor");
        stage.setScene(new Scene(root, 760, 480));
        stage.setOnCloseRequest(e -> encerrar());
        stage.show();
    }

    private void iniciar() {
        try {
            server.start();
        } catch (IOException ex) {
            lblStatus.setText("Erro ao abrir a porta " + port + ": " + ex.getMessage());
            return;
        }
        atualizarStatus();
    }

    private void parar() {
        server.stop();
        atualizarStatus();
    }

    private void atualizarStatus() {
        boolean ligado = server.isRunning();
        lblStatus.setText(ligado ? "Servidor: LIGADO (porta " + server.getPort() + ")" : "Servidor: DESLIGADO");
        lblStatus.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: " + (ligado ? "#15803d" : "#b91c1c") + ";");
        lblConexoes.setText("Usuários conectados agora: " + server.getActiveConnections());
        btnIniciar.setDisable(ligado);
        btnParar.setDisable(!ligado);
    }

    private void atualizarLogs() {
        List<LogAcesso> ultimos = dao.listarUltimos(50);
        if (ultimos.isEmpty()) {
            return;
        }
        List<String> linhas = new ArrayList<>();
        for (LogAcesso l : ultimos) {
            linhas.add(l.getDataHora().format(HORA) + "  " + l.getIp() + "  " + l.getMetodo() + " "
                    + l.getRecurso() + "  ->  " + l.getStatus() + (l.isAutorizado() ? "" : "   [BLOQUEADO]"));
        }
        Platform.runLater(() -> logView.getItems().setAll(linhas));
    }

    private void encerrar() {
        statusTimer.stop();
        poller.shutdownNow();
        server.stop();
        Platform.exit();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
