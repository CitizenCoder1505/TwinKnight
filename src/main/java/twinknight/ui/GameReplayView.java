package twinknight.ui;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import twinknight.core.*;
import twinknight.pieces.*;

import java.util.List;

public class GameReplayView extends BorderPane {
    private static final int TILE = 86;

    private final DatabaseGame record;
    private final Runnable onBack;
    private final ChessGame replayGame = new ChessGame();

    private final GridPane grid = new GridPane();
    private final Label statusLabel = new Label();
    private final TextArea movesArea = new TextArea();

    private int plyIndex = 0;

    public GameReplayView(DatabaseGame record, Runnable onBack) {
        this.record = record;
        this.onBack = onBack;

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

        VBox centerColumn = new VBox(boardFrame);
        centerColumn.setAlignment(javafx.geometry.Pos.CENTER);
        setCenter(new StackPane(centerColumn));

        setRight(buildRightPanel());

        refreshReplay();
    }

    private VBox buildRightPanel() {
        Label title = new Label(record.title());
        title.setTextFill(Color.GOLD);
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 900;");

        Label players = new Label(record.white() + " vs " + record.black());
        players.setTextFill(Color.rgb(230, 230, 230, 0.92));
        players.setWrapText(true);
        players.setStyle("-fx-font-size: 14px; -fx-font-weight: 900;");

        Label meta = new Label(record.event() + "\n" + record.site() + "\n" + record.date() + "\nResult: " + record.result());
        meta.setTextFill(Color.rgb(230, 230, 230, 0.88));
        meta.setWrapText(true);
        meta.setStyle("-fx-font-size: 12px; -fx-font-weight: 700;");

        statusLabel.setTextFill(Color.rgb(255, 215, 0, 0.92));
        statusLabel.setWrapText(true);
        statusLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 900;");

        movesArea.setEditable(false);
        movesArea.setWrapText(true);
        movesArea.setPrefRowCount(12);
        movesArea.setPrefHeight(250);
        movesArea.setPrefWidth(260);
        movesArea.setStyle(
                "-fx-control-inner-background: rgba(14,14,18,0.95);" +
                        "-fx-background-color: rgba(14,14,18,0.95);" +
                        "-fx-text-fill: rgba(240,240,240,0.92);" +
                        "-fx-border-color: rgba(255,255,255,0.14);" +
                        "-fx-border-radius: 14px;" +
                        "-fx-background-radius: 14px;" +
                        "-fx-font-weight: 700;"
        );

        Button startBtn = classyButton("|< START");
        Button prevBtn = classyButton("< PREV");
        Button nextBtn = classyButton("NEXT >");
        Button endBtn = classyButton("END >|");
        Button backBtn = classyButton("BACK TO DATABASE");

        startBtn.setOnAction(e -> navigateToPly(0));
        prevBtn.setOnAction(e -> navigateToPly(Math.max(0, plyIndex - 1)));
        nextBtn.setOnAction(e -> navigateToPly(Math.min(record.sanMoves().size(), plyIndex + 1)));
        endBtn.setOnAction(e -> navigateToPly(record.sanMoves().size()));
        backBtn.setOnAction(e -> onBack.run());

        startBtn.setPrefWidth(120);
        prevBtn.setPrefWidth(120);
        nextBtn.setPrefWidth(120);
        endBtn.setPrefWidth(120);
        backBtn.setPrefWidth(248);

        HBox row1 = new HBox(8, startBtn, prevBtn);
        HBox row2 = new HBox(8, nextBtn, endBtn);

        VBox box = new VBox(
                10,
                title,
                players,
                meta,
                new Label("DESCRIPTION"),
                textLabel(record.description()),
                new Label("POSITION"),
                statusLabel,
                new Label("MOVE LIST"),
                movesArea,
                row1,
                row2,
                backBtn
        );
        box.setPadding(new Insets(12));
        box.setPrefWidth(280);
        box.setMinWidth(280);
        box.setMaxWidth(280);
        box.setStyle(
                "-fx-background-color: linear-gradient(to bottom, rgba(18,18,22,0.92), rgba(10,10,12,0.92));" +
                        "-fx-background-radius: 24px;" +
                        "-fx-border-radius: 24px;" +
                        "-fx-border-color: rgba(255,255,255,0.10);" +
                        "-fx-border-width: 1px;"
        );
        box.setEffect(new DropShadow(24, Color.rgb(0, 0, 0, 0.55)));
        return box;
    }

    private Label textLabel(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setTextFill(Color.rgb(230, 230, 230, 0.88));
        label.setStyle("-fx-font-size: 12px; -fx-font-weight: 700;");
        return label;
    }

    private Button classyButton(String text) {
        Button b = new Button(text);
        b.setPrefWidth(210);
        b.setPrefHeight(36);
        b.setFocusTraversable(false);
        b.setStyle(
                "-fx-background-color: linear-gradient(to bottom, rgba(36,36,44,0.88), rgba(14,14,18,0.88));" +
                        "-fx-text-fill: rgba(255,255,255,0.92);" +
                        "-fx-font-size: 12px;" +
                        "-fx-font-weight: 900;" +
                        "-fx-background-radius: 18px;" +
                        "-fx-border-radius: 18px;" +
                        "-fx-border-color: rgba(255,255,255,0.14);" +
                        "-fx-border-width: 1.0px;" +
                        "-fx-cursor: hand;"
        );
        return b;
    }

    private void refreshReplay() {
        replayGame.reset();

        int loaded = 0;
        int brokenAt = -1;

        for (int i = 0; i < plyIndex && i < record.sanMoves().size(); i++) {
            if (!replayGame.playSanMove(record.sanMoves().get(i))) {
                brokenAt = i + 1;
                break;
            }
            loaded++;
        }

        StringBuilder status = new StringBuilder();
        status.append("Showing ply ").append(loaded).append(" / ").append(record.sanMoves().size());
        status.append("\nSide to move: ").append(replayGame.getTurn());

        if (!replayGame.getStatusLine().isBlank()) {
            status.append("\nStatus: ").append(replayGame.getStatusLine());
        }

        if (brokenAt != -1) {
            status.append("\nBroken database move at ply ").append(brokenAt)
                    .append(": ").append(record.sanMoves().get(brokenAt - 1));
        }

        statusLabel.setText(status.toString());
        movesArea.setText(buildMovesText(loaded, brokenAt));
        drawBoard();
    }

    private void navigateToPly(int newPlyIndex) {
        if (newPlyIndex == plyIndex) return;

        int previous = plyIndex;
        plyIndex = newPlyIndex;
        refreshReplay();
        playReplayStepSound(previous, newPlyIndex);
    }

    private void playReplayStepSound(int previousPly, int newPly) {
        if (newPly <= 0 || record.sanMoves().isEmpty()) return;

        int soundPly = newPly > previousPly ? newPly : previousPly;
        if (soundPly <= 0 || soundPly > record.sanMoves().size()) return;

        String san = record.sanMoves().get(soundPly - 1);
        if (san.contains("=")) {
            SoundManager.getInstance().playPromotion();
        } else if (san.contains("x")) {
            SoundManager.getInstance().playCapture();
        } else {
            SoundManager.getInstance().playMove();
        }
    }

    private String buildMovesText(int loaded, int brokenAt) {
        StringBuilder sb = new StringBuilder();
        List<String> san = replayGame.getPlies();

        for (int i = 0; i < san.size(); i += 2) {
            int moveNo = (i / 2) + 1;
            sb.append(moveNo).append(". ").append(san.get(i));
            if (i + 1 < san.size()) sb.append(" ").append(san.get(i + 1));
            sb.append("\n");
        }

        if (brokenAt != -1) {
            sb.append("\nFailed SAN: ").append(record.sanMoves().get(brokenAt - 1));
        } else if (loaded < record.sanMoves().size()) {
            sb.append("\nNext move: ").append(record.sanMoves().get(loaded));
        }

        return sb.toString();
    }

    private void drawBoard() {
        grid.getChildren().clear();
        ChessBoard board = replayGame.getChessBoard();
        Pos lastMoveFrom = replayGame.getLastMoveFrom();
        Pos lastMoveTo = replayGame.getLastMoveTo();
        boolean showResultMarkers = plyIndex == record.sanMoves().size() && replayGame.getResultType() != ChessGame.ResultType.ONGOING;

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
                Piece piece = board.get(p);
                boolean isCheckedKing = piece instanceof King && replayGame.isInCheck(piece.getColor());
                boolean isMatedKing = piece instanceof King && showResultMarkers
                        && ((replayGame.getResultType() == ChessGame.ResultType.WHITE_WIN
                        && piece.getColor() == twinknight.core.Color.BLACK)
                        || (replayGame.getResultType() == ChessGame.ResultType.BLACK_WIN
                        && piece.getColor() == twinknight.core.Color.WHITE));

                boolean isLastMove = (lastMoveFrom != null && lastMoveFrom.equals(p))
                        || (lastMoveTo != null && lastMoveTo.equals(p));
                if (isLastMove) {
                    style += "-fx-background-insets: 0, 3;" +
                            "-fx-background-color: " + tileStyle + ", rgba(92,151,255,0.20);" +
                            "-fx-border-color: rgba(120,175,255,0.82);" +
                            "-fx-border-width: 1.8px;";
                }

                if (isCheckedKing || isMatedKing) {
                    style += "-fx-background-insets: 0, 4;" +
                            "-fx-background-color: " + tileStyle + ", rgba(210,48,48,0.28);" +
                            "-fx-border-color: rgba(255,88,88,0.92);" +
                            "-fx-border-width: 2.2px;";
                }
                cell.setStyle(style);

                Label pieceLabel = new Label(pieceToChar(piece));
                pieceLabel.setStyle("-fx-font-size: 44px; -fx-font-weight: 900;");

                if (piece == null) {
                    pieceLabel.setText("");
                } else if (piece.getColor() == twinknight.core.Color.WHITE) {
                    pieceLabel.setTextFill(Color.rgb(248, 248, 252, 0.98));
                    pieceLabel.setEffect(new DropShadow(10, Color.rgb(0, 0, 0, 0.75)));
                } else {
                    pieceLabel.setTextFill(Color.rgb(255, 215, 55, 1.0));
                }

                cell.getChildren().add(pieceLabel);
                addResultMarker(cell, piece, showResultMarkers);
                addBoardCoordinates(cell, r, c, light);
                grid.add(cell, c, r);
            }
        }
    }

    private void addResultMarker(StackPane cell, Piece piece, boolean showResultMarkers) {
        if (!showResultMarkers || !(piece instanceof King)) return;

        String marker = null;
        Color markerColor = Color.rgb(230, 230, 230, 0.95);

        if (replayGame.getResultType() == ChessGame.ResultType.WHITE_WIN) {
            if (piece.getColor() == twinknight.core.Color.WHITE) {
                marker = "WIN";
                markerColor = Color.rgb(255, 215, 90, 0.98);
            } else {
                marker = "LOSS";
                markerColor = Color.rgb(255, 110, 110, 0.98);
            }
        } else if (replayGame.getResultType() == ChessGame.ResultType.BLACK_WIN) {
            if (piece.getColor() == twinknight.core.Color.BLACK) {
                marker = "WIN";
                markerColor = Color.rgb(255, 215, 90, 0.98);
            } else {
                marker = "LOSS";
                markerColor = Color.rgb(255, 110, 110, 0.98);
            }
        } else if (replayGame.getResultType() == ChessGame.ResultType.DRAW) {
            marker = "DRAW";
                markerColor = Color.rgb(210, 210, 215, 0.95);
        }

        if (marker == null) return;

        Label markerLabel = new Label(marker);
        markerLabel.setMouseTransparent(true);
        markerLabel.setTextFill(markerColor);
        markerLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: 900;");
        markerLabel.setEffect(new DropShadow(8, Color.rgb(0, 0, 0, 0.70)));
        StackPane.setAlignment(markerLabel, javafx.geometry.Pos.TOP_RIGHT);
        StackPane.setMargin(markerLabel, new Insets(6, 7, 0, 0));
        cell.getChildren().add(markerLabel);
    }

    private void addBoardCoordinates(StackPane cell, int row, int col, boolean lightSquare) {
        String textColor = lightSquare ? "rgba(20,20,24,0.72)" : "rgba(255,255,255,0.72)";

        if (col == 0) {
            Label rankLabel = new Label(String.valueOf(8 - row));
            rankLabel.setMouseTransparent(true);
            rankLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: 900; -fx-text-fill: " + textColor + ";");
            StackPane.setAlignment(rankLabel, javafx.geometry.Pos.TOP_LEFT);
            StackPane.setMargin(rankLabel, new Insets(4, 0, 0, 6));
            cell.getChildren().add(rankLabel);
        }

        if (row == 7) {
            Label fileLabel = new Label(String.valueOf((char) ('A' + col)));
            fileLabel.setMouseTransparent(true);
            fileLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: 900; -fx-text-fill: " + textColor + ";");
            StackPane.setAlignment(fileLabel, javafx.geometry.Pos.BOTTOM_RIGHT);
            StackPane.setMargin(fileLabel, new Insets(0, 6, 4, 0));
            cell.getChildren().add(fileLabel);
        }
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
}
