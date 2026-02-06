package twinknight.core;

import twinknight.pieces.*;

import java.util.*;

/**
 * Full rules (project version):
 * - Legal moves that don't leave your king in check
 * - Check / checkmate / stalemate
 * - Castling (no through-check, no out-of-check)
 * - En passant
 * - Promotion -> Queen
 *
 * Not included (yet):
 * - 50-move rule
 * - threefold repetition
 * - SAN disambiguation (Nbd2 vs Nfd2)
 */
public class ChessGame {
    private final ChessBoard board = new ChessBoard();
    private Color turn = Color.WHITE;

    private final List<String> plies = new ArrayList<>();
    private String statusLine = "";
    private boolean gameOver = false;

    // Castling rights
    private boolean whiteKingMoved, blackKingMoved;
    private boolean whiteARookMoved, whiteHRookMoved;
    private boolean blackARookMoved, blackHRookMoved;

    // En passant
    // target square where capturing pawn would land, and the pawn to remove
    private Pos enPassantTarget = null;
    private Pos enPassantVictim = null;

    public ChessGame() {
        reset();
    }

    public ChessBoard getChessBoard() { return board; }
    public Color getTurn() { return turn; }
    public boolean isGameOver() { return gameOver; }
    public String getStatusLine() { return statusLine; }

    public void reset() {
        board.clear();
        turn = Color.WHITE;
        plies.clear();
        statusLine = "";
        gameOver = false;

        whiteKingMoved = blackKingMoved = false;
        whiteARookMoved = whiteHRookMoved = false;
        blackARookMoved = blackHRookMoved = false;

        enPassantTarget = null;
        enPassantVictim = null;

        for (int c = 0; c < 8; c++) {
            board.set(new Pos(1, c), new Pawn(Color.BLACK));
            board.set(new Pos(6, c), new Pawn(Color.WHITE));
        }

        board.set(new Pos(0, 0), new Rook(Color.BLACK));
        board.set(new Pos(0, 7), new Rook(Color.BLACK));
        board.set(new Pos(7, 0), new Rook(Color.WHITE));
        board.set(new Pos(7, 7), new Rook(Color.WHITE));

        board.set(new Pos(0, 1), new Knight(Color.BLACK));
        board.set(new Pos(0, 6), new Knight(Color.BLACK));
        board.set(new Pos(7, 1), new Knight(Color.WHITE));
        board.set(new Pos(7, 6), new Knight(Color.WHITE));

        board.set(new Pos(0, 2), new Bishop(Color.BLACK));
        board.set(new Pos(0, 5), new Bishop(Color.BLACK));
        board.set(new Pos(7, 2), new Bishop(Color.WHITE));
        board.set(new Pos(7, 5), new Bishop(Color.WHITE));

        board.set(new Pos(0, 3), new Queen(Color.BLACK));
        board.set(new Pos(7, 3), new Queen(Color.WHITE));

        board.set(new Pos(0, 4), new King(Color.BLACK));
        board.set(new Pos(7, 4), new King(Color.WHITE));
    }

    public Set<Pos> legalDestinations(Pos from) {
        Set<Pos> out = new HashSet<>();
        if (from == null || gameOver) return out;
        Piece p = board.get(from);
        if (p == null || p.getColor() != turn) return out;

        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Pos to = new Pos(r, c);
            if (isLegalMove(new Move(from, to), turn)) out.add(to);
        }
        return out;
    }

    public boolean tryMove(Move m) {
        if (m == null || gameOver) return false;
        if (!isLegalMove(m, turn)) return false;

        Piece moving = board.get(m.from());
        Piece captured = board.get(m.to());

        boolean isCastle = isCastlingMove(moving, m);
        boolean isEnPassant = isEnPassantCapture(moving, m);

        // Clear en passant unless we set it again on a double pawn push
        Pos oldEPTarget = enPassantTarget;
        Pos oldEPVictim = enPassantVictim;
        enPassantTarget = null;
        enPassantVictim = null;

        // EXECUTE MOVE
        if (isCastle) {
            doCastle(moving.getColor(), m);
        } else if (isEnPassant) {
            // move pawn
            board.move(m.from(), m.to());
            // remove victim pawn
            board.set(oldEPVictim, null);
            captured = new Pawn(turn.opposite()); // for notation only
        } else {
            board.move(m.from(), m.to());
        }

        // Update castling rights after move/capture
        updateCastlingRights(m.from(), m.to(), moving, captured);

        // Set en passant if this move is a double pawn push
        if (moving instanceof Pawn) {
            int dr = m.to().row() - m.from().row();
            if (Math.abs(dr) == 2) {
                int midRow = (m.from().row() + m.to().row()) / 2;
                enPassantTarget = new Pos(midRow, m.from().col());
                enPassantVictim = m.to();
            }
        }

        // promotion (auto queen)
        if (moving instanceof Pawn) {
            if (moving.getColor() == Color.WHITE && m.to().row() == 0) {
                board.set(m.to(), new Queen(Color.WHITE));
            } else if (moving.getColor() == Color.BLACK && m.to().row() == 7) {
                board.set(m.to(), new Queen(Color.BLACK));
            }
        }

        Color opponent = turn.opposite();
        boolean oppInCheck = isInCheck(board, opponent);
        boolean oppHasMoves = hasAnyLegalMove(opponent);

        boolean checkmate = oppInCheck && !oppHasMoves;
        boolean stalemate = !oppInCheck && !oppHasMoves;

        String notation;
        if (isCastle) {
            notation = (m.to().col() == 6) ? "O-O" : "O-O-O";
        } else {
            notation = toSimpleNotation(moving, m, captured != null || isEnPassant);
        }
        if (checkmate) notation += "#";
        else if (oppInCheck) notation += "+";
        plies.add(notation);

        turn = opponent;

        if (checkmate) {
            statusLine = "Checkmate";
            gameOver = true;
        } else if (stalemate) {
            statusLine = "Stalemate";
            gameOver = true;
        } else if (oppInCheck) {
            statusLine = "Check";
        } else {
            statusLine = "";
        }

        return true;
    }

    public String getMoveListText() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < plies.size(); i += 2) {
            int moveNo = (i / 2) + 1;
            sb.append(moveNo).append(". ").append(plies.get(i));
            if (i + 1 < plies.size()) sb.append(" ").append(plies.get(i + 1));
            sb.append("\n");
        }
        return sb.toString();
    }

    // -------------------- legality --------------------

    private boolean isLegalMove(Move m, Color mover) {
        if (m == null) return false;
        if (!board.inBounds(m.from()) || !board.inBounds(m.to())) return false;
        if (m.from().equals(m.to())) return false;

        Piece piece = board.get(m.from());
        if (piece == null || piece.getColor() != mover) return false;

        Piece target = board.get(m.to());
        if (target != null && target.getColor() == mover) return false;

        // Special moves
        if (isCastlingMove(piece, m)) {
            return isLegalCastle(mover, m);
        }
        if (isEnPassantCapture(piece, m)) {
            return isLegalEnPassant(mover, m);
        }

        // Normal piece movement
        if (!piece.canMove(board, m.from(), m.to())) return false;

        // Simulate and ensure not in check
        ChessBoard copy = board.copy();
        copy.move(m.from(), m.to());

        // promotion in sim
        if (piece instanceof Pawn) {
            if (piece.getColor() == Color.WHITE && m.to().row() == 0) copy.set(m.to(), new Queen(Color.WHITE));
            if (piece.getColor() == Color.BLACK && m.to().row() == 7) copy.set(m.to(), new Queen(Color.BLACK));
        }

        return !isInCheck(copy, mover);
    }

    private boolean isCastlingMove(Piece piece, Move m) {
        if (!(piece instanceof King)) return false;
        return m.from().row() == m.to().row() && Math.abs(m.to().col() - m.from().col()) == 2;
    }

    private boolean isLegalCastle(Color mover, Move m) {
        // King must not have moved, rook must not have moved, squares empty, and king not in/through check
        int row = (mover == Color.WHITE) ? 7 : 0;
        if (!m.from().equals(new Pos(row, 4))) return false;

        if (mover == Color.WHITE && whiteKingMoved) return false;
        if (mover == Color.BLACK && blackKingMoved) return false;

        boolean kingSide = (m.to().col() == 6);
        boolean queenSide = (m.to().col() == 2);

        if (!kingSide && !queenSide) return false;

        Pos rookFrom = kingSide ? new Pos(row, 7) : new Pos(row, 0);
        Piece rook = board.get(rookFrom);
        if (!(rook instanceof Rook) || rook.getColor() != mover) return false;

        if (mover == Color.WHITE) {
            if (kingSide && whiteHRookMoved) return false;
            if (queenSide && whiteARookMoved) return false;
        } else {
            if (kingSide && blackHRookMoved) return false;
            if (queenSide && blackARookMoved) return false;
        }

        // Squares between must be empty
        if (kingSide) {
            if (board.get(new Pos(row, 5)) != null) return false;
            if (board.get(new Pos(row, 6)) != null) return false;
        } else {
            if (board.get(new Pos(row, 1)) != null) return false;
            if (board.get(new Pos(row, 2)) != null) return false;
            if (board.get(new Pos(row, 3)) != null) return false;
        }

        // King cannot be in check, and cannot pass through attacked squares
        if (isInCheck(board, mover)) return false;

        Pos step1 = kingSide ? new Pos(row, 5) : new Pos(row, 3);
        Pos step2 = kingSide ? new Pos(row, 6) : new Pos(row, 2);

        if (isSquareAttacked(board, step1, mover.opposite())) return false;
        if (isSquareAttacked(board, step2, mover.opposite())) return false;

        return true;
    }

    private void doCastle(Color mover, Move m) {
        int row = (mover == Color.WHITE) ? 7 : 0;
        boolean kingSide = (m.to().col() == 6);

        // move king
        board.move(new Pos(row, 4), m.to());

        // move rook
        if (kingSide) {
            board.move(new Pos(row, 7), new Pos(row, 5));
        } else {
            board.move(new Pos(row, 0), new Pos(row, 3));
        }
    }

    private boolean isEnPassantCapture(Piece piece, Move m) {
        if (!(piece instanceof Pawn)) return false;
        // must move diagonally by 1 into empty square
        int dc = Math.abs(m.to().col() - m.from().col());
        int dr = m.to().row() - m.from().row();
        int dir = (piece.getColor() == Color.WHITE) ? -1 : 1;

        if (dc != 1 || dr != dir) return false;
        if (board.get(m.to()) != null) return false; // en passant goes to empty square
        return enPassantTarget != null && m.to().equals(enPassantTarget);
    }

    private boolean isLegalEnPassant(Color mover, Move m) {
        if (enPassantTarget == null || enPassantVictim == null) return false;

        // victim must be opponent pawn
        Piece victim = board.get(enPassantVictim);
        if (!(victim instanceof Pawn) || victim.getColor() != mover.opposite()) return false;

        // simulate
        ChessBoard copy = board.copy();
        copy.move(m.from(), m.to());
        copy.set(enPassantVictim, null);
        return !isInCheck(copy, mover);
    }

    private void updateCastlingRights(Pos from, Pos to, Piece moving, Piece captured) {
        // moving king/rook
        if (moving instanceof King) {
            if (moving.getColor() == Color.WHITE) whiteKingMoved = true;
            else blackKingMoved = true;
        }
        if (moving instanceof Rook) {
            if (moving.getColor() == Color.WHITE) {
                if (from.equals(new Pos(7, 0))) whiteARookMoved = true;
                if (from.equals(new Pos(7, 7))) whiteHRookMoved = true;
            } else {
                if (from.equals(new Pos(0, 0))) blackARookMoved = true;
                if (from.equals(new Pos(0, 7))) blackHRookMoved = true;
            }
        }

        // rook captured on its starting square also kills that castling side
        if (captured instanceof Rook) {
            if (captured.getColor() == Color.WHITE) {
                if (to.equals(new Pos(7, 0))) whiteARookMoved = true;
                if (to.equals(new Pos(7, 7))) whiteHRookMoved = true;
            } else {
                if (to.equals(new Pos(0, 0))) blackARookMoved = true;
                if (to.equals(new Pos(0, 7))) blackHRookMoved = true;
            }
        }
    }

    private boolean hasAnyLegalMove(Color side) {
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Pos from = new Pos(r, c);
            Piece p = board.get(from);
            if (p == null || p.getColor() != side) continue;
            for (int rr = 0; rr < 8; rr++) for (int cc = 0; cc < 8; cc++) {
                if (isLegalMove(new Move(from, new Pos(rr, cc)), side)) return true;
            }
        }
        return false;
    }

    public boolean isInCheck(Color side) { return isInCheck(board, side); }

    private boolean isInCheck(ChessBoard b, Color side) {
        Pos king = findKing(b, side);
        if (king == null) return false;
        return isSquareAttacked(b, king, side.opposite());
    }

    private boolean isSquareAttacked(ChessBoard b, Pos square, Color attacker) {
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Pos from = new Pos(r, c);
            Piece p = b.get(from);
            if (p == null || p.getColor() != attacker) continue;

            // Pawns attack diagonally regardless of occupancy
            if (p instanceof Pawn) {
                int dir = (attacker == Color.WHITE) ? -1 : 1;
                if (square.row() == from.row() + dir && Math.abs(square.col() - from.col()) == 1) return true;
                continue;
            }

            // Others can use canMove (works for empty squares too)
            if (p.canMove(b, from, square)) return true;
        }
        return false;
    }

    private Pos findKing(ChessBoard b, Color side) {
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Pos p = new Pos(r, c);
            Piece piece = b.get(p);
            if (piece instanceof King && piece.getColor() == side) return p;
        }
        return null;
    }

    // -------------------- notation helpers --------------------

    private String toSimpleNotation(Piece moving, Move m, boolean capture) {
        String piece = pieceLetter(moving);
        String to = toAlg(m.to());
        if (moving instanceof Pawn) {
            if (capture) {
                char fileFrom = (char) ('a' + m.from().col());
                return ("" + fileFrom) + "x" + to;
            }
            return to;
        }
        return piece + (capture ? "x" : "") + to;
    }

    private String pieceLetter(Piece p) {
        if (p instanceof King) return "k";
        if (p instanceof Queen) return "q";
        if (p instanceof Rook) return "r";
        if (p instanceof Bishop) return "b";
        if (p instanceof Knight) return "n";
        return "";
    }

    private String toAlg(Pos p) {
        char file = (char) ('a' + p.col());
        int rank = 8 - p.row();
        return "" + file + rank;
    }
}
