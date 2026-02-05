package twinknight.pieces;

import twinknight.core.*;

public class Bishop extends Piece {
    public Bishop(Color color) { super(color); }

    @Override
    public boolean canMove(ChessBoard ChessBoard, Pos from, Pos to) {
        if (!inBounds(ChessBoard, from) || !inBounds(ChessBoard, to) || sameSquare(from, to)) return false;
        if (isFriend(ChessBoard, to)) return false;

        int dr = Math.abs(to.row() - from.row());
        int dc = Math.abs(to.col() - from.col());
        if (dr != dc) return false;

        return pathClear(ChessBoard, from, to);
    }
}
