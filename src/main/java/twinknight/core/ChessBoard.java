package twinknight.core;

import twinknight.pieces.Piece;

public class ChessBoard {
    private final Piece[][] grid = new Piece[8][8];

    public ChessBoard() {}

    /** Shallow-copy constructor (pieces are immutable in this project). */
    public ChessBoard(ChessBoard other) {
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                this.grid[r][c] = other.grid[r][c];
            }
        }
    }

    public ChessBoard copy() {
        return new ChessBoard(this);
    }

    public boolean inBounds(Pos p) {
        return p != null && p.row() >= 0 && p.row() < 8 && p.col() >= 0 && p.col() < 8;
    }

    public Piece get(Pos p) {
        if (!inBounds(p)) return null;
        return grid[p.row()][p.col()];
    }

    public void set(Pos p, Piece piece) {
        if (!inBounds(p)) throw new IllegalArgumentException("Out of bounds: " + p);
        grid[p.row()][p.col()] = piece;
    }

    /** Moves piece without asking if it is legal. ChessGame decides legality. */
    public void move(Pos from, Pos to) {
        if (!inBounds(from) || !inBounds(to)) throw new IllegalArgumentException("Out of bounds");
        Piece piece = get(from);
        grid[to.row()][to.col()] = piece;
        grid[from.row()][from.col()] = null;
    }

    public void clear() {
        for (int r = 0; r < 8; r++)
            for (int c = 0; c < 8; c++)
                grid[r][c] = null;
    }
}
