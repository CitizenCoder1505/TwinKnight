package twinknight.core;

import twinknight.pieces.*;

public class ChessGame {
    private final ChessBoard board = new ChessBoard();
    private Color turn = Color.WHITE;

    public ChessGame() {
        reset();
    }

    public ChessBoard getChessBoard() {
        return board;
    }

    public Color getTurn() {
        return turn;
    }

    public void reset() {
        board.clear();
        turn = Color.WHITE;

        // Pawns
        for (int c = 0; c < 8; c++) {
            board.set(new Pos(1, c), new Pawn(Color.BLACK));
            board.set(new Pos(6, c), new Pawn(Color.WHITE));
        }

        // Rooks
        board.set(new Pos(0,0), new Rook(Color.BLACK));
        board.set(new Pos(0,7), new Rook(Color.BLACK));
        board.set(new Pos(7,0), new Rook(Color.WHITE));
        board.set(new Pos(7,7), new Rook(Color.WHITE));

        // Knights
        board.set(new Pos(0,1), new Knight(Color.BLACK));
        board.set(new Pos(0,6), new Knight(Color.BLACK));
        board.set(new Pos(7,1), new Knight(Color.WHITE));
        board.set(new Pos(7,6), new Knight(Color.WHITE));

        // Bishops
        board.set(new Pos(0,2), new Bishop(Color.BLACK));
        board.set(new Pos(0,5), new Bishop(Color.BLACK));
        board.set(new Pos(7,2), new Bishop(Color.WHITE));
        board.set(new Pos(7,5), new Bishop(Color.WHITE));

        // Queens
        board.set(new Pos(0,3), new Queen(Color.BLACK));
        board.set(new Pos(7,3), new Queen(Color.WHITE));

        // Kings
        board.set(new Pos(0,4), new King(Color.BLACK));
        board.set(new Pos(7,4), new King(Color.WHITE));
    }
    public boolean tryMove(Move m) {
        if (m == null) return false;

        Piece piece = board.get(m.from());
        if (piece == null) return false;

        // must move your own piece
        if (piece.getColor() != turn) return false;

        // destination cannot have your own piece
        Piece target = board.get(m.to());
        if (target != null && target.getColor() == turn) return false;

        // piece-specific movement rule (we’ll implement in Piece subclasses)
        if (!piece.canMove(board, m.from(), m.to())) return false;

        board.move(m.from(), m.to());
        turn = (turn == Color.WHITE) ? Color.BLACK : Color.WHITE;
        return true;
    }

}
