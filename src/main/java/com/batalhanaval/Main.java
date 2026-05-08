package com.batalhanaval;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;

import java.util.Optional;
import java.util.Random;
import java.util.Stack;

public class Main extends Application {

    private static final int TAMANHO = 8;
    private static final int[] NAVIOS = {5, 4, 3, 2};
    
    private int[][] tabuleiro1 = new int[TAMANHO][TAMANHO];
    private int[][] tabuleiro2 = new int[TAMANHO][TAMANHO];
    private boolean[][] disparos1 = new boolean[TAMANHO][TAMANHO];
    private boolean[][] disparos2 = new boolean[TAMANHO][TAMANHO];
    
    private GridPane grid1 = new GridPane();
    private GridPane grid2 = new GridPane();
    private Label infoLabel = new Label();
    
    private boolean posicionando = true;
    private int jogadorAtual = 1;
    private int navioAtualIdx = 0;
    private boolean modoIA = true;
    private String nomeJ1 = "Jogador 1";
    private String nomeJ2 = "IA";
    private Random rand = new Random();
    private Stack<int[]> alvosPotenciais = new Stack<>();
    
    private Stage mainStage;

    @Override
    public void start(Stage stage) {
        this.mainStage = stage;
        showConfigDialog();
    }

    private void resetGameState() {
        tabuleiro1 = new int[TAMANHO][TAMANHO];
        tabuleiro2 = new int[TAMANHO][TAMANHO];
        disparos1 = new boolean[TAMANHO][TAMANHO];
        disparos2 = new boolean[TAMANHO][TAMANHO];
        grid1 = new GridPane();
        grid2 = new GridPane();
        posicionando = true;
        jogadorAtual = 1;
        navioAtualIdx = 0;
        alvosPotenciais.clear();
    }

    private void showConfigDialog() {
        resetGameState();
        
        VBox root = new VBox(20);
        root.setPadding(new Insets(30));
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: #111827;");

        Label title = new Label("⚓ BATALHA NAVAL ⚓");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #38bdf8;");

        ToggleGroup group = new ToggleGroup();
        RadioButton rbIA = new RadioButton("Contra IA");
        rbIA.setToggleGroup(group);
        rbIA.setSelected(true);
        rbIA.setStyle("-fx-text-fill: white;");

        RadioButton rbMulti = new RadioButton("Multiplayer");
        rbMulti.setToggleGroup(group);
        rbMulti.setStyle("-fx-text-fill: white;");

        TextField txtJ1 = new TextField(nomeJ1);
        TextField txtJ2 = new TextField(nomeJ2.equals("IA") ? "Jogador 2" : nomeJ2);
        txtJ2.setDisable(true);

        rbIA.setOnAction(e -> txtJ2.setDisable(true));
        rbMulti.setOnAction(e -> txtJ2.setDisable(false));

        Button btnStart = new Button("⚔ INICIAR JOGO ⚔");
        btnStart.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold;");
        btnStart.setOnAction(e -> {
            modoIA = rbIA.isSelected();
            nomeJ1 = txtJ1.getText();
            nomeJ2 = modoIA ? "IA" : txtJ2.getText();
            setupGameUI();
        });

        root.getChildren().addAll(title, rbIA, rbMulti, new Label("Nome J1:"), txtJ1, new Label("Nome J2:"), txtJ2, btnStart);
        
        Scene scene = new Scene(root, 400, 500);
        mainStage.setTitle("Configuração");
        mainStage.setScene(scene);
        mainStage.show();
    }

    private void setupGameUI() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #0f172a;");

        infoLabel.setText(nomeJ1 + ", posicione seus navios (Tamanho: " + NAVIOS[navioAtualIdx] + ")");
        infoLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: white;");
        root.setTop(infoLabel);
        BorderPane.setAlignment(infoLabel, Pos.CENTER);

        HBox gridsBox = new HBox(50);
        gridsBox.setAlignment(Pos.CENTER);
        
        VBox v1 = createPlayerBox(nomeJ1, grid1, 1);
        VBox v2 = createPlayerBox(nomeJ2, grid2, 2);
        
        gridsBox.getChildren().addAll(v1, v2);
        root.setCenter(gridsBox);

        Scene scene = new Scene(root, 1000, 600);
        mainStage.setScene(scene);
        mainStage.setTitle("Batalha Naval");
    }

    private VBox createPlayerBox(String name, GridPane grid, int playerNum) {
        VBox vbox = new VBox(10);
        vbox.setAlignment(Pos.CENTER);
        Label lbl = new Label(name);
        lbl.setStyle("-fx-text-fill: " + (playerNum == 1 ? "#38bdf8" : "#f97316") + "; -fx-font-size: 20px;");
        
        grid.setHgap(2);
        grid.setVgap(2);
        for (int r = 0; r < TAMANHO; r++) {
            for (int c = 0; c < TAMANHO; c++) {
                Rectangle rect = new Rectangle(35, 35, Color.web("#3b82f6"));
                int row = r, col = c;
                rect.setOnMouseClicked(e -> handleCellClick(playerNum, row, col));
                grid.add(rect, c, r);
            }
        }
        
        vbox.getChildren().addAll(lbl, grid);
        return vbox;
    }

    private void handleCellClick(int playerNum, int r, int c) {
        if (posicionando) {
            if (playerNum != jogadorAtual) return;
            
            Boolean horizontal = perguntarOrientacao();
            if (horizontal == null) return;
            
            if (validarPosicao(jogadorAtual == 1 ? tabuleiro1 : tabuleiro2, r, c, NAVIOS[navioAtualIdx], horizontal)) {
                colocarNavio(jogadorAtual == 1 ? tabuleiro1 : tabuleiro2, r, c, NAVIOS[navioAtualIdx], horizontal, playerNum);
                navioAtualIdx++;
                
                if (navioAtualIdx == NAVIOS.length) {
                    if (jogadorAtual == 1) {
                        ocultarNavios(1);
                        if (modoIA) {
                            posicionarIA();
                            posicionando = false;
                            jogadorAtual = 1;
                            infoLabel.setText("Vez de " + nomeJ1 + " atacar!");
                        } else {
                            jogadorAtual = 2;
                            navioAtualIdx = 0;
                            infoLabel.setText(nomeJ2 + ", posicione seus navios");
                        }
                    } else {
                        ocultarNavios(2);
                        posicionando = false;
                        jogadorAtual = 1;
                        infoLabel.setText("Vez de " + nomeJ1 + " atacar!");
                    }
                } else {
                    infoLabel.setText((jogadorAtual == 1 ? nomeJ1 : nomeJ2) + ", posicione navio tamanho " + NAVIOS[navioAtualIdx]);
                }
            }
        } else {
            if (playerNum == jogadorAtual) return;
            realizarAtaque(playerNum, r, c);
        }
    }

    private Boolean perguntarOrientacao() {
        Alert alert = new Alert(Alert.AlertType.NONE);
        alert.setTitle("Orientação do Navio");
        alert.setHeaderText("Como deseja posicionar o navio?");
        
        ButtonType btnHoriz = new ButtonType("Horizontal");
        ButtonType btnVert = new ButtonType("Vertical");
        ButtonType btnCancel = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        
        alert.getButtonTypes().setAll(btnHoriz, btnVert, btnCancel);
        
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent()) {
            if (result.get() == btnHoriz) return true;
            if (result.get() == btnVert) return false;
        }
        return null;
    }

    private void realizarAtaque(int playerAlvo, int r, int c) {
        int[][] targetTab = playerAlvo == 1 ? tabuleiro1 : tabuleiro2;
        boolean[][] targetDisparos = playerAlvo == 1 ? disparos2 : disparos1;
        
        if (targetDisparos[r][c]) return;
        targetDisparos[r][c] = true;
        
        Rectangle rect = (Rectangle) getNodeFromGrid(playerAlvo == 1 ? grid1 : grid2, c, r);
        if (targetTab[r][c] == 1) {
            rect.setFill(Color.RED);
            targetTab[r][c] = 2;
            if (modoIA && jogadorAtual == 2) adicionarVizinhos(r, c);
            if (checkWin(targetTab)) {
                showWin(jogadorAtual == 1 ? nomeJ1 : nomeJ2);
            } else {
                infoLabel.setText((jogadorAtual == 1 ? nomeJ1 : nomeJ2) + " ACERTOU! Jogue novamente.");
                if (modoIA && jogadorAtual == 2) runIATurn();
            }
        } else {
            rect.setFill(Color.WHITE);
            jogadorAtual = jogadorAtual == 1 ? 2 : 1;
            infoLabel.setText("Vez de " + (jogadorAtual == 1 ? nomeJ1 : nomeJ2) + " atacar!");
            if (modoIA && jogadorAtual == 2) runIATurn();
        }
    }

    private void adicionarVizinhos(int r, int c) {
        int[][] direcoes = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int[] d : direcoes) {
            int nr = r + d[0], nc = c + d[1];
            if (nr >= 0 && nr < TAMANHO && nc >= 0 && nc < TAMANHO && !disparos2[nr][nc]) {
                alvosPotenciais.push(new int[]{nr, nc});
            }
        }
    }

    private void runIATurn() {
        new Thread(() -> {
            try { Thread.sleep(800); } catch (InterruptedException ignored) {}
            Platform.runLater(() -> {
                int r, c;
                while (true) {
                    if (!alvosPotenciais.isEmpty()) {
                        int[] alvo = alvosPotenciais.pop();
                        r = alvo[0]; c = alvo[1];
                        if (disparos2[r][c]) continue;
                    } else {
                        r = rand.nextInt(TAMANHO); c = rand.nextInt(TAMANHO);
                        if (disparos2[r][c]) continue;
                    }
                    realizarAtaque(1, r, c);
                    break;
                }
            });
        }).start();
    }

    private boolean validarPosicao(int[][] tab, int r, int c, int tam, boolean horiz) {
        if (horiz && c + tam > TAMANHO) return false;
        if (!horiz && r + tam > TAMANHO) return false;
        for (int i = 0; i < tam; i++) {
            int nr = r + (horiz ? 0 : i), nc = c + (horiz ? i : 0);
            if (tab[nr][nc] == 1) return false;
        }
        return true;
    }

    private void colocarNavio(int[][] tab, int r, int c, int tam, boolean horiz, int pNum) {
        for (int i = 0; i < tam; i++) {
            int nr = r + (horiz ? 0 : i), nc = c + (horiz ? i : 0);
            tab[nr][nc] = 1;
            Rectangle rect = (Rectangle) getNodeFromGrid(pNum == 1 ? grid1 : grid2, nc, nr);
            rect.setFill(Color.web("#10b981"));
        }
    }

    private void ocultarNavios(int pNum) {
        GridPane grid = pNum == 1 ? grid1 : grid2;
        grid.getChildren().forEach(node -> {
            if (node instanceof Rectangle) ((Rectangle) node).setFill(Color.web("#3b82f6"));
        });
    }

    private void posicionarIA() {
        for (int tam : NAVIOS) {
            boolean placed = false;
            while (!placed) {
                int r = rand.nextInt(TAMANHO), c = rand.nextInt(TAMANHO);
                boolean horiz = rand.nextBoolean();
                if (validarPosicao(tabuleiro2, r, c, tam, horiz)) {
                    for (int i = 0; i < tam; i++) {
                        tabuleiro2[r + (horiz ? 0 : i)][c + (horiz ? i : 0)] = 1;
                    }
                    placed = true;
                }
            }
        }
    }

    private boolean checkWin(int[][] tab) {
        for (int[] row : tab) for (int cell : row) if (cell == 1) return false;
        return true;
    }

    private void showWin(String winner) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Fim de Jogo");
            alert.setHeaderText(winner + " VENCEU!");
            
            ButtonType btnRestart = new ButtonType("Jogar de novo");
            ButtonType btnExit = new ButtonType("Sair", ButtonBar.ButtonData.CANCEL_CLOSE);
            
            alert.getButtonTypes().setAll(btnRestart, btnExit);
            
            Optional<ButtonType> result = alert.showAndWait();
            if (result.isPresent() && result.get() == btnRestart) {
                showConfigDialog();
            } else {
                System.exit(0);
            }
        });
    }

    private javafx.scene.Node getNodeFromGrid(GridPane grid, int col, int row) {
        for (javafx.scene.Node node : grid.getChildren()) {
            if (GridPane.getColumnIndex(node) == col && GridPane.getRowIndex(node) == row) return node;
        }
        return null;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
