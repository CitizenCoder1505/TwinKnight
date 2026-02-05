package twinknight.pieces;

import twinknight.core.*;

public class Rook extends Piece {
    public Rook(Color color) { super(color); }

    @Override
    public boolean canMove(ChessBoard ChessBoard, Pos from, Pos to) {
        if (!inBounds(ChessBoard, from) || !inBounds(ChessBoard, to) || sameSquare(from, to)) return false;
        if (isFriend(ChessBoard, to)) return false;

        boolean straight = (from.row() == to.row()) || (from.col() == to.col());
        if (!straight) return false;

        return pathClear(ChessBoard, from, to);
    }
}
