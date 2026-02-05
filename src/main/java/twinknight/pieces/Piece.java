package twinknight.pieces;

import twinknight.core.ChessBoard;
import twinknight.core.Color;
import twinknight.core.Pos;

public abstract class Piece {
    protected final Color color;

    protected Piece(Color color) {
        this.color = color;
    }

    public Color getColor() {
        return color;
    }

    /** Movement rule only (no turn/check logic). */
    public abstract boolean canMove(ChessBoard ChessBoard, Pos from, Pos to);

    // ---------- helpers ----------
    protected boolean sameSquare(Pos a, Pos b) {
        return a.row() == b.row() && a.col() == b.col();
    }

    protected boolean inBounds(ChessBoard ChessBoard, Pos p) {
        return ChessBoard.inBounds(p);
    }

    protected boolean isEmpty(ChessBoard ChessBoard, Pos p) {
        return ChessBoard.get(p) == null;
    }

    protected boolean isEnemy(ChessBoard ChessBoard, Pos p) {
        Piece t = ChessBoard.get(p);
        return t != null && t.color != this.color;
    }

    protected boolean isFriend(ChessBoard ChessBoard, Pos p) {
        Piece t = ChessBoard.get(p);
        return t != null && t.color == this.color;
    }

    /** For rook/bishop/queen: squares between from and to must be empty. */
    protected boolean pathClear(ChessBoard ChessBoard, Pos from, Pos to) {
        int dr = Integer.compare(to.row(), from.row());
        int dc = Integer.compare(to.col(), from.col());

        int r = from.row() + dr;
        int c = from.col() + dc;

        while (r != to.row() || c != to.col()) {
            if (ChessBoard.get(new Pos(r, c)) != null) return false;
            r += dr;
            c += dc;
        }
        return true;
    }
}
