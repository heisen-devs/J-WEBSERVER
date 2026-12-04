package jwebserver.ui;

import java.io.IOException;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import jwebserver.config.Configuracao;
import jwebserver.persistencia.ThreadSafeLogger;
import jwebserver.rede.OuvinteServidor;
import jwebserver.rede.ServidorWeb;

/** Monitor UI (frontend): status, usuários conectados, log em tempo real e botões iniciar/parar. */
public class MonitorApp extends Application implements OuvinteServidor {

    private static final int MAX_LINHAS = 1000;

    private ServidorWeb servidor;
    private final Label lblStatus = new Label();
    private final Label lblConectados = new Label("Conectados: 0");
    private final ObservableList<String> linhas = FXCollections.observableArrayList();
    private final ListView<String> listaLogs = new ListView<>(linhas);
    private final Button btnIniciar = new Button("Iniciar");
    private final Button btnParar = new Button("Parar");

    @Override
    public void start(Stage stage) {
        Configuracao cfg = Configuracao.carregar();
        ThreadSafeLogger logger = new ThreadSafeLogger(cfg.getDbUrl(), cfg.getDbUsuario(), cfg.getDbSenha());
        servidor = new ServidorWeb(cfg.getPorta(), cfg.getDiretorioBase(), logger);
        servidor.adicionarOuvinte(this);

        atualizarStatus(false);

        btnIniciar.setOnAction(e -> {
            try {
                servidor.iniciar();
            } catch (IOException ex) {
                new Alert(Alert.AlertType.ERROR,
                        "Não foi possível iniciar na porta " + cfg.getPorta() + ":\n" + ex.getMessage()).showAndWait();
            }
        });
        btnParar.setOnAction(e -> servidor.parar());

        HBox cabecalho = new HBox(20, lblStatus, lblConectados);
        HBox botoes = new HBox(10, btnIniciar, btnParar);

        VBox painelLogs = new VBox(5, new Label("Log de requisições (tempo real)"), listaLogs);
        VBox.setVgrow(listaLogs, Priority.ALWAYS);

        VBox raiz = new VBox(12, cabecalho, botoes, painelLogs);
        raiz.setPadding(new Insets(12));
        VBox.setVgrow(painelLogs, Priority.ALWAYS);

        stage.setTitle("J-WebServer - Monitor");
        stage.setScene(new Scene(raiz, 820, 520));
        stage.setOnCloseRequest(e -> servidor.parar());
        stage.show();
    }

    @Override
    public void stop() {
        if (servidor != null) servidor.parar();
    }

    // ---- eventos vindos do servidor (outras threads) -> sempre via Platform.runLater ----

    @Override
    public void aoReceberLog(String linha) {
        Platform.runLater(() -> {
            linhas.add(linha);
            if (linhas.size() > MAX_LINHAS) linhas.remove(0);
            listaLogs.scrollTo(linhas.size() - 1);
        });
    }

    @Override
    public void aoMudarConexoes(int conectados) {
        Platform.runLater(() -> lblConectados.setText("Conectados: " + conectados));
    }

    @Override
    public void aoMudarStatus(boolean ligado) {
        Platform.runLater(() -> atualizarStatus(ligado));
    }

    private void atualizarStatus(boolean ligado) {
        lblStatus.setText(ligado ? "Status: LIGADO" : "Status: DESLIGADO");
        lblStatus.setStyle("-fx-font-weight: bold; -fx-text-fill: " + (ligado ? "#1a7f37" : "#b42318") + ";");
        btnIniciar.setDisable(ligado);
        btnParar.setDisable(!ligado);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
