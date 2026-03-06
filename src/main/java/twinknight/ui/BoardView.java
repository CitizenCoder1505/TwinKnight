package twinknight.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import twinknight.core.ChessBoard;
import twinknight.core.ChessGame;
import twinknight.core.Move;
import twinknight.core.Pos;
import twinknight.core.TimeControl;
import twinknight.pieces.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class BoardView extends BorderPane {

    private final ChessGame game;
    private final Runnable onExitToOpeningMenu;

    private final GridPane grid = new GridPane();

    private Pos selected = null;
    private Set<Pos> legalTargets = Collections.emptySet();

    private final Label turnLabel = new Label();
    private final Label gameLabel = new Label();
    private final TextArea movesArea = new TextArea();

    private final Label blackClock = new Label();
    private final Label whiteClock = new Label();
    private Timeline clockTimer;

    private int whiteSeconds = 600;
    private int blackSeconds = 600;

    private static final int TILE = 86;

    private boolean resultShown = false;

    private StackPane endgameOverlay;
    private Pane startOverlay;

    private Button undoBtn;
    private Button newGameBtn;
    private Button resignBtn;
    private Button offerDrawBtn;
    private Button exitBtn;
    private Button acceptDrawBtn;
    private Button declineDrawBtn;
    private Label drawBanner;

    private final List<Button> timeButtons = new ArrayList<>();
    private TimeControl selectedTimeControl = TimeControl.defaultControl();
    private String modeName = "OVER THE BOARD";
    private boolean gameStarted = false;

    public BoardView(ChessGame game, Runnable onExitToOpeningMenu) {
        this.game = game;
        this.onExitToOpeningMenu = onExitToOpeningMenu;

        game.reset();
        applySelectedTimeControl();

        setStyle("-fx-background-color: #0b0c10;");
        setPadding(new Insets(12));

        StackPane boardFrame = new StackPane(grid);
        boardFrame.setPadding(new Insets(16));
        boardFrame.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #16181d, #0d0f12);" +
                        "-fx-background-radius: 28px;" +
                        "-fx-border-radius: 28px;" +
                        "-fx-border-color: rgba(255,255,255,0.10);" +
                        "-fx-border-width: 1.2px;"
        );
        boardFrame.setEffect(new DropShadow(35, Color.rgb(0, 0, 0, 0.65)));

        styleClockLabel(blackClock);
        styleClockLabel(whiteClock);

        HBox topBar = new HBox(blackClock);
        topBar.setPadding(new Insets(0, 8, 10, 8));

        HBox bottomBar = new HBox(whiteClock);
        bottomBar.setPadding(new Insets(10, 8, 0, 8));

        VBox centerColumn = new VBox(topBar, boardFrame, bottomBar);
        centerColumn.setFillWidth(true);
        centerColumn.setAlignment(javafx.geometry.Pos.CENTER);

        StackPane centerHolder = new StackPane(centerColumn);
        centerHolder.setPadding(new Insets(6));
        setCenter(centerHolder);

        setRight(buildRightPanel());

        startOverlay = buildStartOverlay();
        endgameOverlay = buildEndgameOverlay();

        centerHolder.getChildren().add(startOverlay);
        centerHolder.getChildren().add(endgameOverlay);

        refreshClocks();
        refresh();
    }

    private void styleClockLabel(Label lbl) {
        lbl.setTextFill(Color.rgb(235, 235, 235, 0.92));
        lbl.setStyle("-fx-font-size: 16px; -fx-font-weight: 900;");
        lbl.setPadding(new Insets(10, 16, 10, 16));
        lbl.setBackground(new Background(new BackgroundFill(
                javafx.scene.paint.Color.rgb(18, 18, 22, 0.85),
                new CornerRadii(18),
                Insets.EMPTY
        )));
        lbl.setEffect(new DropShadow(16, Color.rgb(0, 0, 0, 0.55)));
    }

    private VBox buildRightPanel() {
        turnLabel.setTextFill(Color.rgb(230, 230, 230, 0.92));
        turnLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: 900;");

        gameLabel.setTextFill(Color.rgb(255, 215, 0, 0.92));
        gameLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 900;");

        Label movesTitle = new Label("MOVES");
        movesTitle.setTextFill(Color.rgb(240, 240, 240, 0.92));
        movesTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: 900;");

        movesArea.setEditable(false);
        movesArea.setWrapText(true);
        movesArea.setPrefRowCount(10);
        movesArea.setPrefHeight(210);
        movesArea.setPrefWidth(240);
        movesArea.setStyle(
                "-fx-control-inner-background: rgba(14,14,18,0.95);" +
                        "-fx-background-color: rgba(14,14,18,0.95);" +
                        "-fx-text-fill: rgba(240,240,240,0.92);" +
                        "-fx-border-color: rgba(255,255,255,0.14);" +
                        "-fx-border-radius: 14px;" +
                        "-fx-background-radius: 14px;" +
                        "-fx-font-weight: 700;"
        );

        undoBtn = classyButton("UNDO");
        undoBtn.setOnAction(e -> {
            if (!gameStarted || game.isGameOver()) return;
            if (game.undo()) {
                selected = null;
                legalTargets = Collections.emptySet();
                refresh();
            }
        });

        offerDrawBtn = classyButton("OFFER DRAW");
        offerDrawBtn.setOnAction(e -> {
            if (!gameStarted || game.isGameOver()) return;
            if (!game.hasDrawOffer()) {
                game.offerDraw(game.getTurn());
                refresh();
            }
        });

        drawBanner = new Label("");
        drawBanner.setTextFill(javafx.scene.paint.Color.rgb(235,235,235,0.92));
        drawBanner.setStyle("-fx-font-size: 11px; -fx-font-weight: 800;");
        drawBanner.setPadding(new Insets(6, 8, 6, 8));
        drawBanner.setBackground(new Background(new BackgroundFill(
                javafx.scene.paint.Color.rgb(30,30,36,0.85),
                new CornerRadii(12),
                Insets.EMPTY
        )));
        drawBanner.setVisible(false);
        drawBanner.setManaged(false);

        acceptDrawBtn = classyButton("ACCEPT DRAW");
        acceptDrawBtn.setOnAction(e -> {
            if (game.hasDrawOffer()) {
                game.acceptDraw(game.getTurn());
                stopClockIfRunning();
                refresh();
                showResultPopupIfNeeded();
            }
        });
        acceptDrawBtn.setVisible(false);
        acceptDrawBtn.setManaged(false);

        declineDrawBtn = classyButton("DECLINE DRAW");
        declineDrawBtn.setOnAction(e -> {
            if (game.hasDrawOffer()) {
                game.declineDraw(game.getTurn());
                refresh();
            }
        });
        declineDrawBtn.setVisible(false);
        declineDrawBtn.setManaged(false);

        newGameBtn = classyButton("NEW GAME");
        newGameBtn.setOnAction(e -> resetBoardState());

        resignBtn = classyButton("RESIGN");
        resignBtn.setOnAction(e -> {
            if (!gameStarted) return;
            game.resign(game.getTurn());
            stopClockIfRunning();
            refresh();
            showResultPopupIfNeeded();
        });

        exitBtn = classyButton("EXIT");
        exitBtn.setOnAction(e -> {
            Alert a = new Alert(Alert.AlertType.CONFIRMATION);
            a.setTitle("Exit");
            a.setHeaderText("Exit to opening screen?");
            a.setContentText("Current setup will be cleared.");
            Optional<ButtonType> res = a.showAndWait();
            if (res.isPresent() && res.get() == ButtonType.OK) {
                stopClockIfRunning();
                onExitToOpeningMenu.run();
            }
        });

        undoBtn.setPrefWidth(210);
        offerDrawBtn.setPrefWidth(210);
        acceptDrawBtn.setPrefWidth(210);
        declineDrawBtn.setPrefWidth(210);
        newGameBtn.setPrefWidth(210);
        resignBtn.setPrefWidth(210);
        exitBtn.setPrefWidth(210);

        VBox box = new VBox(
                8,
                turnLabel,
                gameLabel,
                new Separator(),
                movesTitle,
                movesArea,
                undoBtn,
                offerDrawBtn,
                drawBanner,
                acceptDrawBtn,
                declineDrawBtn,
                newGameBtn,
                resignBtn,
                new Separator(),
                exitBtn
        );
        box.setPadding(new Insets(12));
        box.setPrefWidth(270);
        box.setMinWidth(270);
        box.setMaxWidth(270);

        box.setStyle(
                "-fx-background-color: linear-gradient(to bottom, rgba(18,18,22,0.92), rgba(10,10,12,0.92));" +
                        "-fx-background-radius: 24px;" +
                        "-fx-border-radius: 24px;" +
                        "-fx-border-color: rgba(255,255,255,0.10);" +
                        "-fx-border-width: 1px;"
        );
        box.setEffect(new DropShadow(24, Color.rgb(0, 0, 0, 0.55)));

        syncControls();
        return box;
    }

    private Pane buildStartOverlay() {
        AnchorPane overlay = new AnchorPane();
        overlay.setVisible(true);
        overlay.setManaged(true);
        overlay.setPickOnBounds(false);

        VBox leftMenu = buildOverlayMenuBox();
        VBox rightMenu = buildTimeControlBox();

        AnchorPane.setLeftAnchor(leftMenu, 45.0);
        AnchorPane.setTopAnchor(leftMenu, 95.0);

        AnchorPane.setRightAnchor(rightMenu, 45.0);
        AnchorPane.setTopAnchor(rightMenu, 95.0);

        overlay.getChildren().addAll(leftMenu, rightMenu);
        return overlay;
    }

    private VBox buildOverlayMenuBox() {
        Label title = new Label("MENU");
        title.setTextFill(Color.rgb(240, 240, 240, 0.95));
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 900;");

        Button overTheBoardBtn = classyButton("OVER THE BOARD");
        Button multiplayerBtn = classyButton("MULTIPLAYER");
        Button helpBtn = classyButton("HELP");
        Button settingsBtn = classyButton("SETTINGS");
        Button backBtn = classyButton("BACK");

        overTheBoardBtn.setOnAction(e -> {
            modeName = "OVER THE BOARD";
            startGameFromOverlay();
        });

        multiplayerBtn.setOnAction(e -> {
            modeName = "MULTIPLAYER";
            startGameFromOverlay();
        });

        helpBtn.setOnAction(e -> {
            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setTitle("Help");
            a.setHeaderText("How to start");
            a.setContentText("Choose a time control on the right, then click Over the Board or Multiplayer.");
            a.showAndWait();
        });

        settingsBtn.setOnAction(e -> {
            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setTitle("Settings");
            a.setHeaderText("Settings");
            a.setContentText("Settings can be added later.");
            a.showAndWait();
        });

        backBtn.setOnAction(e -> {
            stopClockIfRunning();
            onExitToOpeningMenu.run();
        });

        VBox box = new VBox(14, title, overTheBoardBtn, multiplayerBtn, helpBtn, settingsBtn, backBtn);
        box.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        box.setPadding(new Insets(20));
        box.setPrefWidth(260);
        box.setMaxWidth(260);
        box.setStyle(
                "-fx-background-color: rgba(10,10,12,0.58);" +
                        "-fx-background-radius: 26px;" +
                        "-fx-border-radius: 26px;" +
                        "-fx-border-color: rgba(255,255,255,0.08);" +
                        "-fx-border-width: 1px;"
        );
        box.setEffect(new DropShadow(20, Color.rgb(0, 0, 0, 0.40)));
        return box;
    }

    private VBox buildTimeControlBox() {
        Label title = new Label("TIME CONTROL");
        title.setTextFill(Color.rgb(240, 240, 240, 0.95));
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 900;");

        VBox box = new VBox(14);
        box.setAlignment(javafx.geometry.Pos.CENTER);
        box.setPadding(new Insets(20));
        box.setPrefWidth(260);
        box.setMaxWidth(260);
        box.setStyle(
                "-fx-background-color: rgba(10,10,12,0.58);" +
                        "-fx-background-radius: 26px;" +
                        "-fx-border-radius: 26px;" +
                        "-fx-border-color: rgba(255,255,255,0.08);" +
                        "-fx-border-width: 1px;"
        );
        box.setEffect(new DropShadow(20, Color.rgb(0, 0, 0, 0.40)));

        box.getChildren().add(title);

        for (TimeControl tc : TimeControl.presets()) {
            Button b = classyButton(tc.label());
            b.setPrefWidth(210);
            b.setOnAction(e -> {
                selectedTimeControl = tc;
                refreshTimeControlButtons();
            });
            timeButtons.add(b);
            box.getChildren().add(b);
        }

        refreshTimeControlButtons();
        return box;
    }

    private void refreshTimeControlButtons() {
        for (Button b : timeButtons) {
            if (b.getText().equals(selectedTimeControl.label())) {
                b.setStyle(selectedButtonStyle());
                b.setEffect(new DropShadow(18, Color.rgb(255, 215, 0, 0.22)));
            } else {
                b.setStyle(normalButtonStyle());
                b.setEffect(null);
            }
        }
    }

    private void startGameFromOverlay() {
        gameStarted = true;
        resultShown = false;
        selected = null;
        legalTargets = Collections.emptySet();

        game.reset();
        applySelectedTimeControl();

        startOverlay.setVisible(false);
        startOverlay.setManaged(false);

        startClock();
        refresh();
    }

    private void applySelectedTimeControl() {
        whiteSeconds = selectedTimeControl.baseSeconds();
        blackSeconds = selectedTimeControl.baseSeconds();
        refreshClocks();
    }

    private void syncControls() {
        boolean playable = gameStarted && !startOverlay.isVisible();

        if (undoBtn != null) undoBtn.setDisable(!playable || !game.canUndo());

        boolean hasOffer = playable && game.hasDrawOffer();
        boolean opponentOffered = hasOffer && game.getDrawOfferFrom() != game.getTurn();

        if (hasOffer) {
            drawBanner.setText("Draw offered by " + game.getDrawOfferFrom());
            drawBanner.setVisible(true);
            drawBanner.setManaged(true);
        } else {
            drawBanner.setVisible(false);
            drawBanner.setManaged(false);
        }

        acceptDrawBtn.setVisible(opponentOffered);
        acceptDrawBtn.setManaged(opponentOffered);

        declineDrawBtn.setVisible(opponentOffered);
        declineDrawBtn.setManaged(opponentOffered);

        offerDrawBtn.setDisable(!playable || game.isGameOver() || hasOffer);
        resignBtn.setDisable(!playable || game.isGameOver());
        newGameBtn.setDisable(!playable);
    }

    private Button classyButton(String text) {
        Button b = new Button(text);
        b.setPrefWidth(210);
        b.setPrefHeight(36);
        b.setFocusTraversable(false);
        b.setStyle(normalButtonStyle());

        DropShadow glow = new DropShadow(18, Color.rgb(255, 215, 0, 0.18));

        b.setOnMouseEntered(e -> {
            if (!timeButtons.contains(b) || !b.getText().equals(selectedTimeControl.label())) {
                b.setStyle(hoverButtonStyle());
            }
            b.setEffect(glow);
            b.setScaleX(1.02);
            b.setScaleY(1.02);
        });

        b.setOnMouseExited(e -> {
            if (timeButtons.contains(b) && b.getText().equals(selectedTimeControl.label())) {
                b.setStyle(selectedButtonStyle());
                b.setEffect(new DropShadow(18, Color.rgb(255, 215, 0, 0.22)));
            } else {
                b.setStyle(normalButtonStyle());
                b.setEffect(null);
            }
            b.setScaleX(1.0);
            b.setScaleY(1.0);
        });

        return b;
    }

    private String normalButtonStyle() {
        return "-fx-background-color: linear-gradient(to bottom, rgba(36,36,44,0.88), rgba(14,14,18,0.88));" +
                "-fx-text-fill: rgba(255,255,255,0.92);" +
                "-fx-font-size: 12px;" +
                "-fx-font-weight: 900;" +
                "-fx-background-radius: 18px;" +
                "-fx-border-radius: 18px;" +
                "-fx-border-color: rgba(255,255,255,0.14);" +
                "-fx-border-width: 1.0px;" +
                "-fx-cursor: hand;";
    }

    private String hoverButtonStyle() {
        return "-fx-background-color: linear-gradient(to bottom, rgba(60,60,72,0.92), rgba(18,18,22,0.92));" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 12px;" +
                "-fx-font-weight: 900;" +
                "-fx-background-radius: 18px;" +
                "-fx-border-radius: 18px;" +
                "-fx-border-color: rgba(255,215,0,0.38);" +
                "-fx-border-width: 1.1px;" +
                "-fx-cursor: hand;";
    }

    private String selectedButtonStyle() {
        return "-fx-background-color: linear-gradient(to bottom, rgba(255,215,0,0.95), rgba(214,170,0,0.95));" +
                "-fx-text-fill: black;" +
                "-fx-font-size: 12px;" +
                "-fx-font-weight: 900;" +
                "-fx-background-radius: 18px;" +
                "-fx-border-radius: 18px;" +
                "-fx-border-color: rgba(255,255,255,0.30);" +
                "-fx-border-width: 1.2px;" +
                "-fx-cursor: hand;";
    }

    private void startClock() {
        stopClockIfRunning();

        clockTimer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (!gameStarted || game.isGameOver()) return;

            if (game.getTurn() == twinknight.core.Color.WHITE) {
                if (whiteSeconds > 0) whiteSeconds--;
                if (whiteSeconds <= 0) {
                    whiteSeconds = 0;
                    refreshClocks();
                    game.loseOnTime(twinknight.core.Color.WHITE);
                    stopClockIfRunning();
                    refresh();
                    showResultPopupIfNeeded();
                    return;
                }
            } else {
                if (blackSeconds > 0) blackSeconds--;
                if (blackSeconds <= 0) {
                    blackSeconds = 0;
                    refreshClocks();
                    game.loseOnTime(twinknight.core.Color.BLACK);
                    stopClockIfRunning();
                    refresh();
                    showResultPopupIfNeeded();
                    return;
                }
            }

            refreshClocks();
        }));
        clockTimer.setCycleCount(Timeline.INDEFINITE);
        clockTimer.play();
    }

    private void refreshClocks() {
        blackClock.setText("Black: " + fmt(blackSeconds));
        whiteClock.setText("White: " + fmt(whiteSeconds));
    }

    private String fmt(int seconds) {
        int m = seconds / 60;
        int s = seconds % 60;
        return String.format("%02d:%02d", m, s);
    }

    private void refresh() {
        if (!gameStarted) {
            turnLabel.setText("Mode: " + modeName + " • " + selectedTimeControl.label());
            gameLabel.setText("Choose mode and time control");
        } else {
            turnLabel.setText("Turn: " + game.getTurn() + " • " + modeName + " • " + selectedTimeControl.label());
            gameLabel.setText(game.getStatusLine());
        }

        movesArea.setText(game.getMoveListText());

        syncControls();
        refreshClocks();

        grid.getChildren().clear();
        ChessBoard board = game.getChessBoard();

        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Pos p = new Pos(r, c);

                StackPane cell = new StackPane();
                cell.setPrefSize(TILE, TILE);

                boolean light = (r + c) % 2 == 0;
                String tileStyle = light
                        ? "linear-gradient(to bottom, rgba(90,92,98,1), rgba(68,70,76,1))"
                        : "linear-gradient(to bottom, rgba(16,17,20,1), rgba(8,9,11,1))";

                String style = "-fx-background-color: " + tileStyle + ";";

                if (selected != null && selected.equals(p)) {
                    style += "-fx-border-color: rgba(255,215,0,0.85); -fx-border-width: 2.2px;";
                }

                if (legalTargets != null && legalTargets.contains(p)) {
                    style += "-fx-border-color: rgba(80,200,120,0.65); -fx-border-width: 2.0px;";
                }

                cell.setStyle(style);

                Piece piece = board.get(p);
                Label pieceLabel = new Label(pieceToChar(piece));
                pieceLabel.setStyle("-fx-font-size: 44px; -fx-font-weight: 900;");

                if (piece == null) {
                    pieceLabel.setText("");
                    pieceLabel.setEffect(null);
                } else if (piece.getColor() == twinknight.core.Color.WHITE) {
                    pieceLabel.setTextFill(Color.rgb(248, 248, 252, 0.98));
                    pieceLabel.setEffect(new javafx.scene.effect.DropShadow(
                            10, Color.rgb(0, 0, 0, 0.75)
                    ));
                } else {
                    pieceLabel.setTextFill(Color.rgb(255, 215, 55, 1.0));
                    pieceLabel.setEffect(null);
                }

                cell.getChildren().add(pieceLabel);
                cell.setOnMouseClicked(e -> onCellClick(p));
                grid.add(cell, c, r);
            }
        }

        showResultPopupIfNeeded();
    }

    private void onCellClick(Pos p) {
        if (!gameStarted || startOverlay.isVisible() || game.isGameOver()) return;

        ChessBoard board = game.getChessBoard();
        Piece clicked = board.get(p);

        if (selected == null) {
            if (clicked != null && clicked.getColor() == game.getTurn()) {
                selected = p;
                legalTargets = game.legalDestinations(selected);
                refresh();
            }
            return;
        }

        if (clicked != null && clicked.getColor() == game.getTurn()) {
            selected = p;
            legalTargets = game.legalDestinations(selected);
            refresh();
            return;
        }

        if (legalTargets != null && legalTargets.contains(p)) {
            twinknight.core.Color mover = game.getTurn();
            boolean moved = game.tryMove(new Move(selected, p));
            if (moved) {
                if (mover == twinknight.core.Color.WHITE) {
                    whiteSeconds += selectedTimeControl.incrementSeconds();
                } else {
                    blackSeconds += selectedTimeControl.incrementSeconds();
                }
            }
        }

        selected = null;
        legalTargets = Collections.emptySet();
        refresh();
    }

    private String pieceToChar(Piece piece) {
        if (piece == null) return "";

        boolean w = piece.getColor() == twinknight.core.Color.WHITE;

        if (piece instanceof King) return w ? "♔" : "♚";
        if (piece instanceof Queen) return w ? "♕" : "♛";
        if (piece instanceof Rook) return w ? "♖" : "♜";
        if (piece instanceof Bishop) return w ? "♗" : "♝";
        if (piece instanceof Knight) return w ? "♘" : "♞";
        if (piece instanceof Pawn) return w ? "♙" : "♟";

        return "?";
    }

    private void stopClockIfRunning() {
        if (clockTimer != null) clockTimer.stop();
    }

    private StackPane buildEndgameOverlay() {
        StackPane overlay = new StackPane();
        overlay.setVisible(false);
        overlay.setManaged(false);
        overlay.setStyle("-fx-background-color: rgba(8,8,12,0.96);");

        Label title = new Label();
        title.setStyle("-fx-font-size: 42px; -fx-font-weight: bold;");
        title.setTextFill(javafx.scene.paint.Color.GOLD);

        Label reason = new Label();
        reason.setStyle("-fx-font-size: 18px; -fx-font-weight: 700;");
        reason.setTextFill(javafx.scene.paint.Color.rgb(235,235,235,0.95));

        Button ok = classyButton("NEW GAME");
        ok.setOnAction(e -> {
            overlay.setVisible(false);
            overlay.setManaged(false);
            resultShown = false;
            resetBoardState();
        });

        VBox box = new VBox(20, title, reason, ok);
        box.setAlignment(javafx.geometry.Pos.CENTER);

        overlay.getChildren().add(box);
        overlay.setUserData(new Label[]{title, reason});

        return overlay;
    }

    private void showResultPopupIfNeeded() {
        if (!gameStarted || !game.isGameOver() || resultShown) return;

        resultShown = true;
        stopClockIfRunning();

        Label[] labels = (Label[]) endgameOverlay.getUserData();
        Label title = labels[0];
        Label reason = labels[1];

        switch (game.getResultType()) {
            case WHITE_WIN -> title.setText("WHITE WINS");
            case BLACK_WIN -> title.setText("BLACK WINS");
            case DRAW -> title.setText("DRAW");
            default -> title.setText("GAME OVER");
        }

        reason.setText(game.getResultReason());

        endgameOverlay.setVisible(true);
        endgameOverlay.setManaged(true);
    }

    private void resetBoardState() {
        game.reset();
        selected = null;
        legalTargets = Collections.emptySet();
        resultShown = false;
        gameStarted = false;

        applySelectedTimeControl();

        endgameOverlay.setVisible(false);
        endgameOverlay.setManaged(false);

        startOverlay.setVisible(true);
        startOverlay.setManaged(true);

        stopClockIfRunning();
        refresh();
    }
}