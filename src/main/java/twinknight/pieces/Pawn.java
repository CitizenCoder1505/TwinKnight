package twinknight.pieces;

import twinknight.core.*;

public class Pawn extends Piece {
    public Pawn(Color color) { super(color); }

    @Override
    public boolean canMove(ChessBoard ChessBoard, Pos from, Pos to) {
        if (!inBounds(ChessBoard, from) || !inBounds(ChessBoard, to) || sameSquare(from, to)) return false;
        if (isFriend(ChessBoard, to)) return false;

        int dir = (color == Color.WHITE) ? -1 : 1;
        int startRow = (color == Color.WHITE) ? 6 : 1;

        int dr = to.row() - from.row();
        int dc = to.col() - from.col();

        // forward 1
        if (dc == 0 && dr == dir && isEmpty(ChessBoard, to)) return true;

        // forward 2 from start (both squares must be empty)
        if (dc == 0 && from.row() == startRow && dr == 2 * dir) {
            Pos mid = new Pos(from.row() + dir, from.col());
            return isEmpty(ChessBoard, mid) && isEmpty(ChessBoard, to);
        }

        // capture diagonally
        if (Math.abs(dc) == 1 && dr == dir && isEnemy(ChessBoard, to)) return true;

        // en passant not yet
        return false;
    }
}
