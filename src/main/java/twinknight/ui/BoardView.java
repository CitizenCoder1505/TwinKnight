package twinknight.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import twinknight.core.*;
import twinknight.pieces.*;

public class BoardView extends BorderPane {

    private final ChessGame game;

    private final GridPane grid = new GridPane();

    private Pos selected = null;
    private java.util.Set<Pos> legalTargets = java.util.Collections.emptySet();

    // right sidebar UI
    private final Label turnLabel = new Label();
    private final Label gameLabel = new Label();
    private final TextArea movesArea = new TextArea();

    // clocks (top = Black, bottom = White)
    private final Label blackClock = new Label();
    private final Label whiteClock = new Label();
    private Timeline clockTimer;

    private int whiteSeconds = 10 * 60; // 10 min default
    private int blackSeconds = 10 * 60;

    // board sizing
    private static final int TILE = 74;

    private boolean resultShown = false;

    // ✅ (1) endgame overlay field
    private StackPane endgameOverlay;

    public BoardView(ChessGame game) {
        this.game = game;

        // FULL WINDOW DARK THEME
        setStyle("-fx-background-color: #0b0c10;");
        setPadding(new Insets(18));

        // ----- Board frame -----
        StackPane boardFrame = new StackPane(grid);
        boardFrame.setPadding(new Insets(18));
        boardFrame.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #1d1f24, #0d0f12);" +
                        "-fx-background-radius: 26px;" +
                        "-fx-border-radius: 26px;" +
                        "-fx-border-color: rgba(255,255,255,0.10);" +
                        "-fx-border-width: 1.2px;"
        );
        boardFrame.setEffect(new DropShadow(35, Color.rgb(0, 0, 0, 0.65)));

        // clocks styling
        styleClockLabel(blackClock);
        styleClockLabel(whiteClock);

        // black clock on top, white clock on bottom (aesthetic bar)
        HBox topBar = new HBox(blackClock);
        topBar.setPadding(new Insets(0, 8, 10, 8));
        topBar.setStyle("-fx-background-color: transparent;");
        HBox.setHgrow(blackClock, Priority.ALWAYS);

        HBox bottomBar = new HBox(whiteClock);
        bottomBar.setPadding(new Insets(10, 8, 0, 8));
        bottomBar.setStyle("-fx-background-color: transparent;");
        HBox.setHgrow(whiteClock, Priority.ALWAYS);

        // ----- Overlay controls (floating panel over board) -----
        VBox overlay = buildOverlayPanel();

        // Put board + overlay into a single stack (overlay floats on top)
        StackPane centerStack = new StackPane(boardFrame, overlay);
        StackPane.setAlignment(overlay, javafx.geometry.Pos.TOP_RIGHT);
        StackPane.setMargin(overlay, new Insets(18, 18, 0, 0));

        // center column: top clock, board, bottom clock
        VBox centerColumn = new VBox(topBar, centerStack, bottomBar);
        centerColumn.setFillWidth(true);
        centerColumn.setAlignment(javafx.geometry.Pos.CENTER);

        StackPane centerHolder = new StackPane(centerColumn);
        centerHolder.setPadding(new Insets(6));
        setCenter(centerHolder);

        setRight(buildRightPanel());

        // ✅ (2) create full-screen overlay once
        endgameOverlay = buildEndgameOverlay();
        getChildren().add(endgameOverlay);

        refreshClocks();
        refresh();
    }

    private void styleClockLabel(Label lbl) {
        lbl.setTextFill(Color.rgb(235, 235, 235, 0.92));
        lbl.setStyle("-fx-font-size: 16px; -fx-font-weight: 900;");
        lbl.setPadding(new Insets(8, 14, 8, 14));
        lbl.setBackground(new Background(new BackgroundFill(
                javafx.scene.paint.Color.rgb(18, 18, 22, 0.85),
                new CornerRadii(16),
                Insets.EMPTY
        )));
        lbl.setEffect(new DropShadow(16, Color.rgb(0, 0, 0, 0.55)));
    }

    private VBox buildRightPanel() {
        turnLabel.setTextFill(Color.rgb(230, 230, 230, 0.92));
        turnLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: 900;");

        gameLabel.setTextFill(Color.rgb(255, 215, 0, 0.92));
        gameLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 900;");

        Label movesTitle = new Label("MOVES");
        movesTitle.setTextFill(Color.rgb(240, 240, 240, 0.92));
        movesTitle.setStyle("-fx-font-size: 13px; -fx-font-weight: 900; -fx-letter-spacing: 1px;");

        movesArea.setEditable(false);
        movesArea.setWrapText(true);
        movesArea.setPrefRowCount(18);

        // Dark TextArea styling (this fixes the “white box”)
        movesArea.setStyle(
                "-fx-control-inner-background: rgba(14,14,18,0.95);" +
                        "-fx-background-color: rgba(14,14,18,0.95);" +
                        "-fx-text-fill: rgba(240,240,240,0.92);" +
                        "-fx-highlight-fill: rgba(255,215,0,0.25);" +
                        "-fx-highlight-text-fill: rgba(255,255,255,0.95);" +
                        "-fx-border-color: rgba(255,255,255,0.14);" +
                        "-fx-border-radius: 14px;" +
                        "-fx-background-radius: 14px;" +
                        "-fx-font-weight: 700;"
        );

        Button newGame = classyButton("NEW GAME");
        newGame.setOnAction(e -> {
            game.reset();
            selected = null;
            legalTargets = java.util.Collections.emptySet();

            // reset clocks too
            whiteSeconds = 10 * 60;
            blackSeconds = 10 * 60;
            clocksRunning = false;
            if (clockTimer != null) clockTimer.stop();
            refreshClocks();

            // ✅ (5) hide overlay when restarting
            endgameOverlay.setVisible(false);
            endgameOverlay.setManaged(false);
            resultShown = false;

            refresh();
        });

        Button resign = classyButton("RESIGN");
        resign.setOnAction(e -> {
            game.resign(game.getTurn());
            stopClockIfRunning();
            refresh();
            showResultPopupIfNeeded();
        });

        VBox box = new VBox(12, turnLabel, gameLabel, new Separator(), movesTitle, movesArea, newGame, resign);
        box.setPadding(new Insets(14));
        box.setPrefWidth(280);

        // Dark sidebar panel
        box.setStyle(
                "-fx-background-color: linear-gradient(to bottom, rgba(18,18,22,0.92), rgba(10,10,12,0.92));" +
                        "-fx-background-radius: 22px;" +
                        "-fx-border-radius: 22px;" +
                        "-fx-border-color: rgba(255,255,255,0.10);" +
                        "-fx-border-width: 1px;"
        );
        box.setEffect(new DropShadow(24, Color.rgb(0, 0, 0, 0.55)));

        return box;
    }

    private VBox buildOverlayPanel() {
        Label title = new Label("MENU");
        title.setTextFill(Color.rgb(240, 240, 240, 0.92));
        title.setStyle("-fx-font-size: 13px; -fx-font-weight: 900; -fx-letter-spacing: 1px;");

        Button playLocal = classyButton("OVER THE BOARD");
        Button multi = classyButton("MULTIPLAYER");
        Button help = classyButton("HELP");
        Button settings = classyButton("SETTINGS");

        playLocal.setOnAction(e -> {
            game.reset();
            selected = null;
            legalTargets = java.util.Collections.emptySet();
            startClock();

            // ✅ (5) hide overlay when restarting
            endgameOverlay.setVisible(false);
            endgameOverlay.setManaged(false);
            resultShown = false;

            refresh();

            VBox panel = (VBox) playLocal.getParent();
            panel.setVisible(false);
            panel.setManaged(false);
        });

        multi.setOnAction(e -> new Alert(
                Alert.AlertType.INFORMATION,
                "Multiplayer will be wired later."
        ).showAndWait());

        help.setOnAction(e -> new Alert(
                Alert.AlertType.INFORMATION,
                "How to play:\n• Click your piece\n• Click destination\n\nNow supports check, checkmate, stalemate, castling, en passant."
        ).showAndWait());

        settings.setOnAction(e -> openSettingsDialog());

        VBox box = new VBox(10, title, playLocal, multi, help, settings);
        box.setPadding(new Insets(14));
        box.setStyle(
                "-fx-background-color: rgba(10, 10, 12, 0.72);" +
                        "-fx-background-radius: 18px;" +
                        "-fx-border-radius: 18px;" +
                        "-fx-border-color: rgba(255,255,255,0.10);" +
                        "-fx-border-width: 1px;"
        );
        box.setEffect(new DropShadow(22, Color.rgb(0, 0, 0, 0.55)));
        return box;
    }

    private Button classyButton(String text) {
        Button b = new Button(text);
        b.setPrefWidth(200);
        b.setPrefHeight(40);
        b.setFocusTraversable(false);

        String normal =
                "-fx-background-color: linear-gradient(to bottom, rgba(36,36,44,0.92), rgba(14,14,18,0.92));" +
                        "-fx-text-fill: rgba(255,255,255,0.92);" +
                        "-fx-font-size: 12.5px;" +
                        "-fx-font-weight: 900;" +
                        "-fx-background-radius: 14px;" +
                        "-fx-border-radius: 14px;" +
                        "-fx-border-color: rgba(255,255,255,0.16);" +
                        "-fx-border-width: 1.0px;" +
                        "-fx-cursor: hand;";

        String hover =
                "-fx-background-color: linear-gradient(to bottom, rgba(60,60,72,0.95), rgba(18,18,22,0.95));" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 12.5px;" +
                        "-fx-font-weight: 900;" +
                        "-fx-background-radius: 14px;" +
                        "-fx-border-radius: 14px;" +
                        "-fx-border-color: rgba(255,215,0,0.45);" +
                        "-fx-border-width: 1.2px;" +
                        "-fx-cursor: hand;";

        DropShadow glow = new DropShadow(18, Color.rgb(255, 215, 0, 0.18));

        b.setStyle(normal);
        b.setOnMouseEntered(e -> { b.setStyle(hover); b.setEffect(glow); b.setScaleX(1.02); b.setScaleY(1.02); });
        b.setOnMouseExited(e -> { b.setStyle(normal); b.setEffect(null); b.setScaleX(1.0); b.setScaleY(1.0); });

        return b;
    }

    private void openSettingsDialog() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Settings");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        Label volLabel = new Label("Music Volume (for later):");
        volLabel.setTextFill(Color.rgb(235, 235, 235, 0.92));
        Slider volume = new Slider(0, 100, 60);
        volume.setShowTickLabels(true);
        volume.setShowTickMarks(true);

        VBox content = new VBox(12, volLabel, volume);
        content.setPadding(new Insets(16));
        content.setStyle("-fx-background-color: rgba(18,18,22,0.92);");

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setStyle(
                "-fx-background-color: rgba(18,18,22,0.96);" +
                        "-fx-border-color: rgba(255,255,255,0.12);" +
                        "-fx-border-width: 1px;"
        );

        dialog.showAndWait();
    }

    private boolean clocksRunning = false;

    private void startClock() {
        if (clocksRunning) return;
        clocksRunning = true;

        if (clockTimer != null) clockTimer.stop();

        clockTimer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (game.isGameOver()) return;

            // decrement side to move
            if (game.getTurn() == twinknight.core.Color.WHITE) {
                if (whiteSeconds > 0) whiteSeconds--;
            } else {
                if (blackSeconds > 0) blackSeconds--;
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
        turnLabel.setText("Turn: " + game.getTurn());
        gameLabel.setText(game.getStatusLine());
        movesArea.setText(game.getMoveListText());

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

                // selection highlight (gold ring)
                if (selected != null && selected.equals(p)) {
                    style += "-fx-border-color: rgba(255, 215, 0, 0.85); -fx-border-width: 2.2px;";
                }

                // legal move highlight (green ring)
                if (legalTargets != null && legalTargets.contains(p)) {
                    style += "-fx-border-color: rgba(80, 200, 120, 0.65); -fx-border-width: 2.0px;";
                }

                cell.setStyle(style);

                Piece piece = board.get(p);
                Label pieceLabel = new Label(pieceToChar(piece));
                pieceLabel.setStyle("-fx-font-size: 38px; -fx-font-weight: 900;");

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

        // keep as-is: popup trigger location is outside loop already (if you had it)
        showResultPopupIfNeeded();
    }

    private void onCellClick(Pos p) {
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
            game.tryMove(new Move(selected, p));
        }

        selected = null;
        legalTargets = java.util.Collections.emptySet();
        refresh();
    }

    private String pieceToChar(Piece piece) {
        if (piece == null) return "";

        boolean w = piece.getColor() == twinknight.core.Color.WHITE;

        if (piece instanceof King)   return w ? "♔" : "♚";
        if (piece instanceof Queen)  return w ? "♕" : "♛";
        if (piece instanceof Rook)   return w ? "♖" : "♜";
        if (piece instanceof Bishop) return w ? "♗" : "♝";
        if (piece instanceof Knight) return w ? "♘" : "♞";
        if (piece instanceof Pawn)   return w ? "♙" : "♟";

        return "?";
    }

    private void stopClockIfRunning() {
        if (clockTimer != null) clockTimer.stop();
        clocksRunning = false;
    }

    // ✅ (3) build endgame overlay
    private StackPane buildEndgameOverlay() {
        StackPane overlay = new StackPane();
        overlay.setVisible(false);
        overlay.setManaged(false);

        overlay.setStyle(
                "-fx-background-color: rgba(8,8,12,0.96);"
        );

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
            // keep your existing new game behavior (this just hides overlay)
            // If you have a reset method, call it here.
            game.reset();
            selected = null;
            legalTargets = java.util.Collections.emptySet();
            whiteSeconds = 10 * 60;
            blackSeconds = 10 * 60;
            stopClockIfRunning();
            refreshClocks();
            resultShown = false;
            refresh();
        });

        VBox box = new VBox(20, title, reason, ok);
        box.setAlignment(javafx.geometry.Pos.CENTER);

        overlay.getChildren().add(box);

        // store nodes for later update
        overlay.setUserData(new Label[]{title, reason});

        return overlay;
    }

    // ✅ (4) replace popup logic
    private void showResultPopupIfNeeded() {
        if (!game.isGameOver() || resultShown) return;

        resultShown = true;
        stopClockIfRunning();

        Label[] labels = (Label[]) endgameOverlay.getUserData();
        Label title = labels[0];
        Label reason = labels[1];

        switch (game.getResultType()) {
            case WHITE_WIN -> title.setText("WHITE WINS");
            case BLACK_WIN -> title.setText("BLACK WINS");
            case DRAW      -> title.setText("DRAW");
            default        -> title.setText("GAME OVER");
        }

        reason.setText(game.getResultReason());

        endgameOverlay.setVisible(true);
        endgameOverlay.setManaged(true);
    }
}
