package twinknight.pieces;

import twinknight.core.*;

public class Queen extends Piece {
    public Queen(Color color) { super(color); }

    @Override
    public boolean canMove(ChessBoard ChessBoard, Pos from, Pos to) {
        if (!inBounds(ChessBoard, from) || !inBounds(ChessBoard, to) || sameSquare(from, to)) return false;
        if (isFriend(ChessBoard, to)) return false;

        int dr = Math.abs(to.row() - from.row());
        int dc = Math.abs(to.col() - from.col());

        boolean straight = (from.row() == to.row()) || (from.col() == to.col());
        boolean diagonal = (dr == dc);

        if (!straight && !diagonal) return false;
        return pathClear(ChessBoard, from, to);
    }
}
