package twinknight.pieces;

import twinknight.core.*;

public class King extends Piece {
    public King(Color color) { super(color); }

    @Override
    public boolean canMove(ChessBoard ChessBoard, Pos from, Pos to) {
        if (!inBounds(ChessBoard, from) || !inBounds(ChessBoard, to) || sameSquare(from, to)) return false;
        if (isFriend(ChessBoard, to)) return false;

        int dr = Math.abs(to.row() - from.row());
        int dc = Math.abs(to.col() - from.col());

        // castling not yet
        return dr <= 1 && dc <= 1;
    }
}
