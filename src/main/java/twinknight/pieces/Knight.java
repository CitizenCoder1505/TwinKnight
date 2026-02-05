package twinknight.pieces;

import twinknight.core.*;

public class Knight extends Piece {
    public Knight(Color color) { super(color); }

    @Override
    public boolean canMove(ChessBoard ChessBoard, Pos from, Pos to) {
        if (!inBounds(ChessBoard, from) || !inBounds(ChessBoard, to) || sameSquare(from, to)) return false;
        if (isFriend(ChessBoard, to)) return false;

        int dr = Math.abs(to.row() - from.row());
        int dc = Math.abs(to.col() - from.col());

        return (dr == 2 && dc == 1) || (dr == 1 && dc == 2);
    }
}
