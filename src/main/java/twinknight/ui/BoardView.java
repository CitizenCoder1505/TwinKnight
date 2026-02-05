package twinknight.ui;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import twinknight.core.*;
import twinknight.pieces.*;

public class BoardView extends BorderPane {

    private final ChessGame game;
    private final GridPane grid = new GridPane();
    private Pos selected = null;

    private final Label status = new Label();

    public BoardView(ChessGame game) {
        this.game = game;

        setPadding(new Insets(20));
        setTop(status);
        BorderPane.setAlignment(status, javafx.geometry.Pos.CENTER);
        status.setStyle("-fx-font-size: 16px; -fx-font-weight: 700;");

        grid.setHgap(0);
        grid.setVgap(0);
        setCenter(grid);

        refresh();
    }

    private void refresh() {
        status.setText("Turn: " + game.getTurn());

        grid.getChildren().clear();

        ChessBoard board = game.getChessBoard();

        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Pos p = new Pos(r, c);

                StackPane cell = new StackPane();
                cell.setPrefSize(70, 70);

                boolean light = (r + c) % 2 == 0;
                String bg = light ? "rgba(240,240,240,1)" : "rgba(80,80,80,1)";
                cell.setStyle("-fx-background-color: " + bg + ";");

                Piece piece = board.get(p);
                Label pieceLabel = new Label(pieceToChar(piece));
                pieceLabel.setStyle("-fx-font-size: 34px;");
                cell.getChildren().add(pieceLabel);

                // show selection highlight
                if (selected != null && selected.row() == r && selected.col() == c) {
                    cell.setStyle("-fx-background-color: rgba(255,215,0,0.65);");
                }

                cell.setOnMouseClicked(e -> onCellClick(p));

                grid.add(cell, c, r);
            }
        }
    }

    private void onCellClick(Pos p) {
        ChessBoard board = game.getChessBoard();
        Piece clicked = board.get(p);

        // 1st click: choose a piece (must be your turn)
        if (selected == null) {
            if (clicked != null && clicked.getColor() == game.getTurn()) {
                selected = p;
                refresh();
            }
            return;
        }

        // 2nd click: attempt move
        boolean moved = game.tryMove(new Move(selected, p));

        // reset selection either way
        selected = null;

        // if move failed, let user pick again (optional: could keep selection)
        refresh();
    }

    private String pieceToChar(Piece piece) {
        if (piece == null) return "";

        boolean w = piece.getColor() == Color.WHITE;

        if (piece instanceof King)   return w ? "♔" : "♚";
        if (piece instanceof Queen)  return w ? "♕" : "♛";
        if (piece instanceof Rook)   return w ? "♖" : "♜";
        if (piece instanceof Bishop) return w ? "♗" : "♝";
        if (piece instanceof Knight) return w ? "♘" : "♞";
        if (piece instanceof Pawn)   return w ? "♙" : "♟";

        return "?";
    }
}
