package twinknight.core;

import twinknight.pieces.*;
import java.util.*;

public class FischerRandomGame extends ChessGame {

    // Static — initialized at class load time, before any constructor runs.
    // This avoids the NullPointerException caused by super() calling reset()
    // before subclass instance fields are initialized.
    private static final Random rng = new Random();

    // Starting columns for the current random position.
    // Set once in generateLayout() and reused by all castling methods.
    // Both sides always mirror each other so white and black share the same values.
    private int whiteKingStartCol          = 4;
    private int blackKingStartCol          = 4;
    private int whiteKingsideRookStartCol  = 7;
    private int whiteQueensideRookStartCol = 0;
    private int blackKingsideRookStartCol  = 7;
    private int blackQueensideRookStartCol = 0;

    public FischerRandomGame() {
        super();
    }


    @Override
    protected void placePieces() {
        for (int c = 0; c < 8; c++) {
            board.set(new Pos(1, c), new Pawn(Color.BLACK));
            board.set(new Pos(6, c), new Pawn(Color.WHITE));
        }

        int[] layout = generateLayout();

        for (int c = 0; c < 8; c++) {
            board.set(new Pos(7, c), makePiece(layout[c], Color.WHITE));
            board.set(new Pos(0, c), makePiece(layout[c], Color.BLACK));
        }
    }

    private int[] generateLayout() {
        boolean[] used = new boolean[8];
        int[]     rank = new int[8];

        // Step 1: Bishops on opposite color squares
        int[] darkCols  = {0, 2, 4, 6};
        int[] lightCols = {1, 3, 5, 7};
        int darkBishopCol  = darkCols[rng.nextInt(4)];
        int lightBishopCol = lightCols[rng.nextInt(4)];
        rank[darkBishopCol]  = 3;
        rank[lightBishopCol] = 3;
        used[darkBishopCol]  = true;
        used[lightBishopCol] = true;

        // Step 2: Queen on one of the 6 remaining squares
        List<Integer> free = freeSquares(used);
        int qi = rng.nextInt(free.size());
        rank[free.get(qi)] = 4;
        used[free.remove(qi)] = true;

        // Step 3: Two knights on two of the 5 remaining squares
        free = freeSquares(used);
        int n1 = rng.nextInt(free.size());
        rank[free.get(n1)] = 2;
        used[free.remove(n1)] = true;

        free = freeSquares(used);
        int n2 = rng.nextInt(free.size());
        rank[free.get(n2)] = 2;
        used[free.remove(n2)] = true;

        // Step 4: Final 3 squares in ascending order = a-rook, king, h-rook
        free = freeSquares(used);   // exactly 3 squares, already sorted ascending
        int aRookCol = free.get(0);
        int kingCol  = free.get(1);
        int hRookCol = free.get(2);
        rank[aRookCol] = 1;
        rank[kingCol]  = 5;
        rank[hRookCol] = 1;

        // Store for castling — same columns for both colors since position is mirrored
        whiteKingStartCol          = kingCol;
        blackKingStartCol          = kingCol;
        whiteQueensideRookStartCol = aRookCol;
        blackQueensideRookStartCol = aRookCol;
        whiteKingsideRookStartCol  = hRookCol;
        blackKingsideRookStartCol  = hRookCol;

        return rank;
    }

    private Piece makePiece(int type, Color color) {
        return switch (type) {
            case 1 -> new Rook(color);
            case 2 -> new Knight(color);
            case 3 -> new Bishop(color);
            case 4 -> new Queen(color);
            case 5 -> new King(color);
            default -> throw new IllegalStateException("Unknown piece type: " + type);
        };
    }

    /** Returns free (unused) column indices in ascending order. */
    private List<Integer> freeSquares(boolean[] used) {
        List<Integer> out = new ArrayList<>();
        for (int c = 0; c < 8; c++) if (!used[c]) out.add(c);
        return out;
    }


    @Override
    protected boolean isCastlingMove(Piece piece, Move m) {
        if (!(piece instanceof King)) return false;
        int row      = (piece.getColor() == Color.WHITE) ? 7 : 0;
        int startCol = (piece.getColor() == Color.WHITE) ? whiteKingStartCol : blackKingStartCol;
        if (!m.from().equals(new Pos(row, startCol))) return false;
        int dest = m.to().col();
        return m.to().row() == row && (dest == 6 || dest == 2);
    }
    @Override
    protected boolean isLegalCastle(Color mover, Move m) {
        int row  = (mover == Color.WHITE) ? 7 : 0;
        int kCol = (mover == Color.WHITE) ? whiteKingStartCol : blackKingStartCol;

        boolean kingMoved = (mover == Color.WHITE) ? whiteKingMoved : blackKingMoved;
        if (kingMoved) return false;
        if (!m.from().equals(new Pos(row, kCol))) return false;

        boolean ks = (m.to().col() == 6);

        int rCol;
        boolean rMoved;
        if (mover == Color.WHITE) {
            rCol   = ks ? whiteKingsideRookStartCol  : whiteQueensideRookStartCol;
            rMoved = ks ? whiteHRookMoved             : whiteARookMoved;
        } else {
            rCol   = ks ? blackKingsideRookStartCol  : blackQueensideRookStartCol;
            rMoved = ks ? blackHRookMoved             : blackARookMoved;
        }
        if (rMoved) return false;

        // Rook must still be present on its starting square
        Piece rook = board.get(new Pos(row, rCol));
        if (!(rook instanceof Rook) || rook.getColor() != mover) return false;

        int kDest = ks ? 6 : 2;
        int rDest = ks ? 5 : 3;

        // Every square in the union of king's path and rook's path must be empty,
        // except for the king and rook themselves.
        int rangeMin = Math.min(Math.min(kCol, kDest), Math.min(rCol, rDest));
        int rangeMax = Math.max(Math.max(kCol, kDest), Math.max(rCol, rDest));

        for (int c = rangeMin; c <= rangeMax; c++) {
            if (c == kCol || c == rCol) continue;
            if (board.get(new Pos(row, c)) != null) return false;
        }

        // King must not currently be in check
        if (isInCheck(board, mover)) return false;

        // Every square the king passes through must not be attacked.
        // Both castling pieces are temporarily removed from the copy so they
        // don't distort attack lines on the squares between them.
        int safeMin = Math.min(kCol, kDest);
        int safeMax = Math.max(kCol, kDest);
        for (int c = safeMin; c <= safeMax; c++) {
            ChessBoard copy = board.copy();
            copy.set(new Pos(row, kCol), null);
            copy.set(new Pos(row, rCol), null);
            copy.set(new Pos(row, c),    new King(mover));
            if (isSquareAttacked(copy, new Pos(row, c), mover.opposite())) return false;
        }

        return true;
    }

    @Override
    protected void doCastle(Color mover, Move m) {
        int row  = (mover == Color.WHITE) ? 7 : 0;
        int kCol = (mover == Color.WHITE) ? whiteKingStartCol : blackKingStartCol;
        boolean ks = (m.to().col() == 6);

        int rCol = ks
                ? (mover == Color.WHITE ? whiteKingsideRookStartCol  : blackKingsideRookStartCol)
                : (mover == Color.WHITE ? whiteQueensideRookStartCol : blackQueensideRookStartCol);

        int kDest = ks ? 6 : 2;
        int rDest = ks ? 5 : 3;

        // Clear both pieces first, then place — order matters for overlapping squares
        board.set(new Pos(row, kCol), null);
        board.set(new Pos(row, rCol), null);
        board.set(new Pos(row, kDest), new King(mover));
        board.set(new Pos(row, rDest), new Rook(mover));
    }


    @Override
    protected void updateCastlingRights(Pos from, Pos to, Piece moving, Piece captured) {
        if (moving instanceof King) {
            if (moving.getColor() == Color.WHITE) whiteKingMoved = true;
            else                                   blackKingMoved = true;
        }
        if (moving instanceof Rook) {
            if (moving.getColor() == Color.WHITE) {
                if (from.equals(new Pos(7, whiteKingsideRookStartCol)))  whiteHRookMoved = true;
                if (from.equals(new Pos(7, whiteQueensideRookStartCol))) whiteARookMoved = true;
            } else {
                if (from.equals(new Pos(0, blackKingsideRookStartCol)))  blackHRookMoved = true;
                if (from.equals(new Pos(0, blackQueensideRookStartCol))) blackARookMoved = true;
            }
        }
        if (captured instanceof Rook) {
            if (captured.getColor() == Color.WHITE) {
                if (to.equals(new Pos(7, whiteKingsideRookStartCol)))  whiteHRookMoved = true;
                if (to.equals(new Pos(7, whiteQueensideRookStartCol))) whiteARookMoved = true;
            } else {
                if (to.equals(new Pos(0, blackKingsideRookStartCol)))  blackHRookMoved = true;
                if (to.equals(new Pos(0, blackQueensideRookStartCol))) blackARookMoved = true;
            }
        }
    }


    @Override
    protected boolean isLegalMove(Move m, Color mover) {
        if (m == null || !board.inBounds(m.from()) || !board.inBounds(m.to())) return false;

        Piece atFrom = board.get(m.from());
        Piece atTo   = board.get(m.to());

        // Case 1: King clicking its own rook = castling signal
        if (atFrom instanceof King && atFrom.getColor() == mover
                && atTo  instanceof Rook && atTo.getColor()  == mover) {
            int row  = (mover == Color.WHITE) ? 7 : 0;
            int kCol = (mover == Color.WHITE) ? whiteKingStartCol : blackKingStartCol;
            int ksR  = (mover == Color.WHITE) ? whiteKingsideRookStartCol  : blackKingsideRookStartCol;
            int qsR  = (mover == Color.WHITE) ? whiteQueensideRookStartCol : blackQueensideRookStartCol;

            if (m.from().equals(new Pos(row, kCol))) {
                if (m.to().col() == ksR)
                    return isLegalCastle(mover, new Move(m.from(), new Pos(row, 6)));
                if (m.to().col() == qsR)
                    return isLegalCastle(mover, new Move(m.from(), new Pos(row, 2)));
            }
        }

        // Case 2: Same-square king move = king already on the castling destination
        if (m.from().equals(m.to())) {
            if (atFrom instanceof King && atFrom.getColor() == mover) {
                int dest = m.to().col();
                if (dest == 6 || dest == 2) return isLegalCastle(mover, m);
            }
            return false;
        }

        return super.isLegalMove(m, mover);
    }


    @Override
    public boolean tryMove(Move m) {
        return tryMove(m, 'Q');
    }

    @Override
    public boolean tryMove(Move m, char promotionType) {
        if (m != null && board.inBounds(m.from()) && board.inBounds(m.to())) {
            Piece atFrom = board.get(m.from());
            Piece atTo   = board.get(m.to());
            Color turn   = getTurn();

            if (atFrom instanceof King && atFrom.getColor() == turn
                    && atTo  instanceof Rook && atTo.getColor()  == turn) {
                int row  = (turn == Color.WHITE) ? 7 : 0;
                int kCol = (turn == Color.WHITE) ? whiteKingStartCol : blackKingStartCol;
                int ksR  = (turn == Color.WHITE) ? whiteKingsideRookStartCol  : blackKingsideRookStartCol;
                int qsR  = (turn == Color.WHITE) ? whiteQueensideRookStartCol : blackQueensideRookStartCol;

                if (m.from().equals(new Pos(row, kCol))) {
                    int destCol = (m.to().col() == ksR) ? 6 : 2;
                    m = new Move(m.from(), new Pos(row, destCol));
                }
            }
        }
        return super.tryMove(m, promotionType);
    }


    public String getPositionDescription() {
        char kFile  = (char) ('a' + whiteKingStartCol);
        char qrFile = (char) ('a' + whiteQueensideRookStartCol);
        char krFile = (char) ('a' + whiteKingsideRookStartCol);
        return String.format("Chess960 — King on %s1, Rooks on %s1 and %s1",
                kFile, qrFile, krFile);
    }
}
