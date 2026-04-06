package twinknight.core;

import twinknight.pieces.*;

import java.util.*;

public class ChessGame {
    public enum ResultType { ONGOING, WHITE_WIN, BLACK_WIN, DRAW }

    protected ChessBoard board = new ChessBoard();
    private Color turn = Color.WHITE;

    private final List<String> plies = new ArrayList<>();
    private String statusLine = "";
    private boolean gameOver = false;

    private ResultType resultType = ResultType.ONGOING;
    private String resultReason = "";
    private Pos lastMoveFrom = null;
    private Pos lastMoveTo = null;

    // Castling rights
    protected boolean whiteKingMoved, blackKingMoved;
    protected boolean whiteARookMoved, whiteHRookMoved;
    protected boolean blackARookMoved, blackHRookMoved;

    // En passant
    private Pos enPassantTarget = null;
    private Pos enPassantVictim = null;

    // 50-move rule
    private int halfmoveClock = 0;

    // Threefold repetition
    private final Map<String, Integer> repetition = new HashMap<>();

    // Draw offer
    private Color drawOfferFrom = null;

    private static class Snapshot {
        final ChessBoard board;
        final Color turn;
        final List<String> plies;
        final String statusLine;
        final boolean gameOver;
        final ResultType resultType;
        final String resultReason;

        final boolean whiteKingMoved, blackKingMoved;
        final boolean whiteARookMoved, whiteHRookMoved;
        final boolean blackARookMoved, blackHRookMoved;

        final Pos enPassantTarget;
        final Pos enPassantVictim;

        final int halfmoveClock;
        final Map<String, Integer> repetition;

        final Color drawOfferFrom;
        final Pos lastMoveFrom;
        final Pos lastMoveTo;

        Snapshot(ChessBoard board,
                 Color turn,
                 List<String> plies,
                 String statusLine,
                 boolean gameOver,
                 ResultType resultType,
                 String resultReason,
                 boolean whiteKingMoved, boolean blackKingMoved,
                 boolean whiteARookMoved, boolean whiteHRookMoved,
                 boolean blackARookMoved, boolean blackHRookMoved,
                 Pos enPassantTarget, Pos enPassantVictim,
                 int halfmoveClock,
                 Map<String, Integer> repetition,
                 Color drawOfferFrom,
                 Pos lastMoveFrom,
                 Pos lastMoveTo) {

            this.board = board;
            this.turn = turn;
            this.plies = plies;
            this.statusLine = statusLine;
            this.gameOver = gameOver;
            this.resultType = resultType;
            this.resultReason = resultReason;

            this.whiteKingMoved = whiteKingMoved;
            this.blackKingMoved = blackKingMoved;
            this.whiteARookMoved = whiteARookMoved;
            this.whiteHRookMoved = whiteHRookMoved;
            this.blackARookMoved = blackARookMoved;
            this.blackHRookMoved = blackHRookMoved;

            this.enPassantTarget = enPassantTarget;
            this.enPassantVictim = enPassantVictim;

            this.halfmoveClock = halfmoveClock;
            this.repetition = repetition;

            this.drawOfferFrom = drawOfferFrom;
            this.lastMoveFrom = lastMoveFrom;
            this.lastMoveTo = lastMoveTo;
        }
    }

    private final Deque<Snapshot> history = new ArrayDeque<>();

    public ChessGame() {
        reset();
    }

    public ChessBoard getChessBoard() { return board; }
    public Color getTurn() { return turn; }
    public boolean isGameOver() { return gameOver; }
    public String getStatusLine() { return statusLine; }
    public ResultType getResultType() { return resultType; }
    public String getResultReason() { return resultReason; }
    public Pos getLastMoveFrom() { return lastMoveFrom; }
    public Pos getLastMoveTo() { return lastMoveTo; }
    public List<String> getPlies() { return Collections.unmodifiableList(plies); }

    public int loadMovesFromSan(List<String> sanMoves) {
        reset();
        if (sanMoves == null) return 0;

        int loaded = 0;
        for (String san : sanMoves) {
            if (!playSanMove(san)) break;
            loaded++;
        }
        return loaded;
    }

    public boolean playSanMove(String san) {
        if (san == null || san.isBlank() || gameOver) return false;
        return applySanMove(san.trim());
    }

    private boolean applySanMove(String san) {
        String target = normalizeSan(san);

        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Pos from = new Pos(r, c);
                Piece piece = board.get(from);

                if (piece == null || piece.getColor() != turn) continue;

                for (int rr = 0; rr < 8; rr++) {
                    for (int cc = 0; cc < 8; cc++) {
                        Move trial = new Move(from, new Pos(rr, cc));

                        if (!isLegalMove(trial, turn)) continue;
                        if (!tryMove(trial)) continue;

                        String played = plies.get(plies.size() - 1);
                        boolean match = sanMatchesTarget(played, target);

                        if (match) {
                            return true;
                        }

                        undo();
                    }
                }
            }
        }

        return false;
    }

    private boolean sanMatchesTarget(String playedSan, String targetSan) {
        String played = normalizeSan(playedSan);
        String target = normalizeSan(targetSan);

        if (played.equals(target)) return true;

        if (hasExplicitSanDisambiguation(target)) {
            return false;
        }

        String playedLoose = loosenSan(played);
        String targetLoose = loosenSan(target);

        return playedLoose.equals(targetLoose);
    }

    private boolean hasExplicitSanDisambiguation(String san) {
        String s = normalizeSan(san);
        if (s.isEmpty() || s.equals("O-O") || s.equals("O-O-O")) return false;
        if (s.charAt(0) < 'A' || s.charAt(0) > 'Z' || s.charAt(0) == 'O') return false;

        int destStart = -1;
        for (int i = s.length() - 2; i >= 1; i--) {
            char f = s.charAt(i);
            char r = s.charAt(i + 1);
            if (f >= 'a' && f <= 'h' && r >= '1' && r <= '8') {
                destStart = i;
                break;
            }
        }
        if (destStart == -1) return false;

        String between = s.substring(1, destStart).replace("x", "");
        between = between.replaceAll("=[QRBN]", "");
        return !between.isEmpty();
    }

    private String loosenSan(String san) {
        if (san == null || san.isBlank()) return "";

        String s = normalizeSan(san);

        if (s.equals("O-O") || s.equals("O-O-O")) return s;

        if (s.matches("^[KQRBN][a-h1-8]{1,2}x?[a-h][1-8](=Q)?$")) {
            char piece = s.charAt(0);
            String rest = s.substring(1);

            int destStart = -1;
            for (int i = rest.length() - 2; i >= 0; i--) {
                if (i + 1 < rest.length()
                        && rest.charAt(i) >= 'a' && rest.charAt(i) <= 'h'
                        && rest.charAt(i + 1) >= '1' && rest.charAt(i + 1) <= '8') {
                    destStart = i;
                    break;
                }
            }

            if (destStart != -1) {
                String dest = rest.substring(destStart, destStart + 2);
                boolean capture = rest.contains("x");
                String promo = rest.contains("=") ? rest.substring(rest.indexOf('=')) : "";
                return "" + piece + (capture ? "x" : "") + dest + promo;
            }
        }

        return s;
    }

    private String normalizeSan(String san) {
        String s = san.trim();

        s = s.replace("0-0-0", "O-O-O")
                .replace("0-0", "O-O")
                .replace("–", "-")
                .replace("—", "-")
                .replace("ep", "")
                .replace("e.p.", "");

        s = s.replaceAll("\\{[^}]*}", "");
        s = s.replaceAll("\\([^)]*\\)", "");
        s = s.replaceAll("[!?]+", "");
        s = s.replaceAll("(1-0|0-1|1/2-1/2|\\*)$", "");
        s = s.replace("+", "").replace("#", "");
        s = s.replaceAll("\\s+", "");

        return s;
    }

    public boolean hasDrawOffer() { return drawOfferFrom != null; }
    public Color getDrawOfferFrom() { return drawOfferFrom; }

    public void offerDraw(Color side) {
        if (gameOver) return;
        if (drawOfferFrom != null) return;
        drawOfferFrom = side;
        statusLine = "Draw offered by " + side;
    }

    public void acceptDraw(Color sideAccepting) {
        if (gameOver) return;
        if (drawOfferFrom == null) return;
        if (sideAccepting == drawOfferFrom) return;
        endDraw("Draw by agreement");
    }

    public void declineDraw(Color sideDeclining) {
        if (gameOver) return;
        if (drawOfferFrom == null) return;
        if (sideDeclining == drawOfferFrom) return;
        drawOfferFrom = null;
        statusLine = "";
    }

    private void clearDrawOfferOnMove() {
        drawOfferFrom = null;
    }

    public void reset() {
        history.clear();

        board.clear();
        turn = Color.WHITE;

        plies.clear();
        statusLine = "";
        gameOver = false;
        resultType = ResultType.ONGOING;
        resultReason = "";
        lastMoveFrom = null;
        lastMoveTo = null;

        whiteKingMoved = blackKingMoved = false;
        whiteARookMoved = whiteHRookMoved = false;
        blackARookMoved = blackHRookMoved = false;

        enPassantTarget = null;
        enPassantVictim = null;

        halfmoveClock = 0;
        repetition.clear();

        drawOfferFrom = null;

        placePieces();
        bumpRepetitionKey();
    }

    protected void placePieces() {
        for (int c = 0; c < 8; c++) {
            board.set(new Pos(1, c), new Pawn(Color.BLACK));
            board.set(new Pos(6, c), new Pawn(Color.WHITE));
        }

        board.set(new Pos(0,0), new Rook(Color.BLACK));
        board.set(new Pos(0,7), new Rook(Color.BLACK));
        board.set(new Pos(7,0), new Rook(Color.WHITE));
        board.set(new Pos(7,7), new Rook(Color.WHITE));

        board.set(new Pos(0,1), new Knight(Color.BLACK));
        board.set(new Pos(0,6), new Knight(Color.BLACK));
        board.set(new Pos(7,1), new Knight(Color.WHITE));
        board.set(new Pos(7,6), new Knight(Color.WHITE));

        board.set(new Pos(0,2), new Bishop(Color.BLACK));
        board.set(new Pos(0,5), new Bishop(Color.BLACK));
        board.set(new Pos(7,2), new Bishop(Color.WHITE));
        board.set(new Pos(7,5), new Bishop(Color.WHITE));

        board.set(new Pos(0,3), new Queen(Color.BLACK));
        board.set(new Pos(7,3), new Queen(Color.WHITE));

        board.set(new Pos(0,4), new King(Color.BLACK));
        board.set(new Pos(7,4), new King(Color.WHITE));
    }

    public boolean canUndo() {
        return !history.isEmpty();
    }

    public boolean undo() {
        if (history.isEmpty()) return false;
        restoreSnapshot(history.pop());
        return true;
    }

    private Snapshot takeSnapshot() {
        return new Snapshot(
                board.copy(),
                turn,
                new ArrayList<>(plies),
                statusLine,
                gameOver,
                resultType,
                resultReason,
                whiteKingMoved, blackKingMoved,
                whiteARookMoved, whiteHRookMoved,
                blackARookMoved, blackHRookMoved,
                enPassantTarget,
                enPassantVictim,
                halfmoveClock,
                new HashMap<>(repetition),
                drawOfferFrom,
                lastMoveFrom,
                lastMoveTo
        );
    }

    private void restoreSnapshot(Snapshot s) {
        board.clear();
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Pos p = new Pos(r, c);
                board.set(p, s.board.get(p));
            }
        }

        turn = s.turn;

        plies.clear();
        plies.addAll(s.plies);

        statusLine = s.statusLine;
        gameOver = s.gameOver;
        resultType = s.resultType;
        resultReason = s.resultReason;

        whiteKingMoved = s.whiteKingMoved;
        blackKingMoved = s.blackKingMoved;
        whiteARookMoved = s.whiteARookMoved;
        whiteHRookMoved = s.whiteHRookMoved;
        blackARookMoved = s.blackARookMoved;
        blackHRookMoved = s.blackHRookMoved;

        enPassantTarget = s.enPassantTarget;
        enPassantVictim = s.enPassantVictim;

        halfmoveClock = s.halfmoveClock;

        repetition.clear();
        repetition.putAll(s.repetition);

        drawOfferFrom = s.drawOfferFrom;
        lastMoveFrom = s.lastMoveFrom;
        lastMoveTo = s.lastMoveTo;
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

    public Set<Pos> legalDestinations(Pos from) {
        Set<Pos> out = new HashSet<>();
        if (from == null || gameOver) return out;
        Piece p = board.get(from);
        if (p == null || p.getColor() != turn) return out;

        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Pos to = new Pos(r, c);
                if (isLegalMove(new Move(from, to), turn)) out.add(to);
            }
        }
        return out;
    }

    public void resign(Color side) {
        if (gameOver) return;

        drawOfferFrom = null;

        gameOver = true;
        if (side == Color.WHITE) {
            resultType = ResultType.BLACK_WIN;
            resultReason = "White resigned";
        } else {
            resultType = ResultType.WHITE_WIN;
            resultReason = "Black resigned";
        }
        statusLine = resultReason;
    }

    public void loseOnTime(Color side) {
        if (gameOver) return;

        drawOfferFrom = null;
        gameOver = true;

        if (side == Color.WHITE) {
            resultType = ResultType.BLACK_WIN;
            resultReason = "White lost on time";
        } else {
            resultType = ResultType.WHITE_WIN;
            resultReason = "Black lost on time";
        }

        statusLine = resultReason;
    }

    public boolean tryMove(Move m) {
        return tryMove(m, 'Q');
    }

    public boolean tryMove(Move m, char promotionType) {
        if (m == null || gameOver) return false;

        Piece moving = board.get(m.from());
        if (moving == null || moving.getColor() != turn) return false;

        if (!isLegalMove(m, turn)) return false;

        history.push(takeSnapshot());
        clearDrawOfferOnMove();

        Piece captured = board.get(m.to());

        boolean isCastle = isCastlingMove(moving, m);
        boolean isEP = isEnPassantCapture(moving, m);
        boolean promoted = (moving instanceof Pawn)
                && ((moving.getColor() == Color.WHITE && m.to().row() == 0)
                || (moving.getColor() == Color.BLACK && m.to().row() == 7));
        char normalizedPromotionType = normalizePromotionType(promotionType);
        String san = buildSAN(m, moving, captured, isCastle, isEP, promoted, normalizedPromotionType);

        Pos epVictimBefore = enPassantVictim;

        enPassantTarget = null;
        enPassantVictim = null;

        boolean pawnMove = (moving instanceof Pawn);
        boolean captureMove = (captured != null) || isEP;

        if (isCastle) {
            doCastle(turn, m);
        } else if (isEP) {
            board.move(m.from(), m.to());
            if (epVictimBefore != null) board.set(epVictimBefore, null);
        } else {
            board.move(m.from(), m.to());
        }

        lastMoveFrom = m.from();
        lastMoveTo = m.to();

        if (moving instanceof Pawn) {
            if (moving.getColor() == Color.WHITE && m.to().row() == 0) {
                board.set(m.to(), createPromotionPiece(Color.WHITE, normalizedPromotionType));
            } else if (moving.getColor() == Color.BLACK && m.to().row() == 7) {
                board.set(m.to(), createPromotionPiece(Color.BLACK, normalizedPromotionType));
            }
        }

        updateCastlingRights(m.from(), m.to(), moving, captured);

        if (moving instanceof Pawn) {
            int dr = m.to().row() - m.from().row();
            if (Math.abs(dr) == 2) {
                int mid = (m.from().row() + m.to().row()) / 2;
                enPassantTarget = new Pos(mid, m.from().col());
                enPassantVictim = m.to();
            }
        }

        if (pawnMove || captureMove) halfmoveClock = 0;
        else halfmoveClock++;

        turn = turn.opposite();

        boolean inCheck = isInCheck(turn);
        boolean hasMoves = hasAnyLegalMove(turn);

        boolean checkmate = inCheck && !hasMoves;
        boolean stalemate = !inCheck && !hasMoves;

        if (checkmate) san += "#";
        else if (inCheck) san += "+";

        plies.add(san);

        bumpRepetitionKey();
        if (repetition.get(positionKey()) >= 3) {
            endDraw("Draw by threefold repetition");
            return true;
        }

        if (halfmoveClock >= 100) {
            endDraw("Draw by 50-move rule");
            return true;
        }

        if (checkmate) {
            gameOver = true;
            resultType = (turn == Color.WHITE) ? ResultType.BLACK_WIN : ResultType.WHITE_WIN;
            resultReason = "Checkmate";
            statusLine = "Checkmate";
        } else if (stalemate) {
            endDraw("Stalemate");
        } else if (inCheck) {
            statusLine = "Check";
        } else {
            statusLine = "";
        }

        return true;
    }

    private void endDraw(String reason) {
        gameOver = true;
        resultType = ResultType.DRAW;
        resultReason = reason;
        statusLine = reason;
        drawOfferFrom = null;
    }

    private String buildSAN(Move m, Piece moving, Piece captured, boolean isCastle, boolean isEP,
                            boolean promoted, char promotionType) {
        if (isCastle) return (m.to().col() == 6) ? "O-O" : "O-O-O";

        boolean capture = (captured != null) || isEP;
        String to = toAlg(m.to());

        if (moving instanceof Pawn) {
            String s;
            if (capture) {
                char fileFrom = (char)('a' + m.from().col());
                s = "" + fileFrom + "x" + to;
            } else {
                s = to;
            }
            if (promoted) s += "=" + promotionType;
            return s;
        }

        String pieceLetter = pieceLetter(moving);
        String dis = disambiguation(m, moving);

        return pieceLetter + dis + (capture ? "x" : "") + to;
    }

    private String disambiguation(Move m, Piece moving) {
        List<Pos> candidates = new ArrayList<>();
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Pos from = new Pos(r, c);
                Piece p = board.get(from);
                if (p == null) continue;
                if (p == moving) continue;
                if (p.getColor() != moving.getColor()) continue;
                if (!p.getClass().equals(moving.getClass())) continue;

                Move alt = new Move(from, m.to());
                if (isLegalMove(alt, moving.getColor())) candidates.add(from);
            }
        }

        if (candidates.isEmpty()) return "";
        candidates.add(m.from());

        boolean fileUnique = candidates.stream().filter(p -> p.col() == m.from().col()).count() == 1;
        boolean rankUnique = candidates.stream().filter(p -> p.row() == m.from().row()).count() == 1;

        if (fileUnique) return "" + (char)('a' + m.from().col());
        if (rankUnique) return "" + (8 - m.from().row());
        return "" + (char)('a' + m.from().col()) + (8 - m.from().row());
    }

    private String pieceLetter(Piece p) {
        if (p instanceof King) return "K";
        if (p instanceof Queen) return "Q";
        if (p instanceof Rook) return "R";
        if (p instanceof Bishop) return "B";
        if (p instanceof Knight) return "N";
        return "";
    }

    private char normalizePromotionType(char promotionType) {
        return switch (Character.toUpperCase(promotionType)) {
            case 'R', 'N', 'B', 'Q' -> Character.toUpperCase(promotionType);
            default -> 'Q';
        };
    }

    private Piece createPromotionPiece(Color color, char promotionType) {
        return switch (normalizePromotionType(promotionType)) {
            case 'R' -> new Rook(color);
            case 'N' -> new Knight(color);
            case 'B' -> new Bishop(color);
            default -> new Queen(color);
        };
    }

    private String toAlg(Pos p) {
        char file = (char)('a' + p.col());
        int rank = 8 - p.row();
        return "" + file + rank;
    }

    private void bumpRepetitionKey() {
        String k = positionKey();
        repetition.put(k, repetition.getOrDefault(k, 0) + 1);
    }

    private String positionKey() {
        StringBuilder sb = new StringBuilder(100);

        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Piece p = board.get(new Pos(r, c));
                sb.append(pieceChar(p));
            }
        }

        sb.append('|').append(turn == Color.WHITE ? 'w' : 'b');
        sb.append('|').append(castlingRightsString());
        sb.append('|');
        if (enPassantTarget == null) sb.append('-');
        else sb.append(toAlg(enPassantTarget));

        return sb.toString();
    }

    private char pieceChar(Piece p) {
        if (p == null) return '.';
        char ch;
        if (p instanceof King) ch = 'k';
        else if (p instanceof Queen) ch = 'q';
        else if (p instanceof Rook) ch = 'r';
        else if (p instanceof Bishop) ch = 'b';
        else if (p instanceof Knight) ch = 'n';
        else ch = 'p';
        return (p.getColor() == Color.WHITE) ? Character.toUpperCase(ch) : ch;
    }

    private String castlingRightsString() {
        StringBuilder s = new StringBuilder();
        if (!whiteKingMoved && !whiteHRookMoved) s.append('K');
        if (!whiteKingMoved && !whiteARookMoved) s.append('Q');
        if (!blackKingMoved && !blackHRookMoved) s.append('k');
        if (!blackKingMoved && !blackARookMoved) s.append('q');
        if (s.length() == 0) s.append('-');
        return s.toString();
    }

    protected boolean isLegalMove(Move m, Color mover) {
        if (m == null) return false;
        if (!board.inBounds(m.from()) || !board.inBounds(m.to())) return false;
        if (m.from().equals(m.to())) return false;

        Piece piece = board.get(m.from());
        if (piece == null || piece.getColor() != mover) return false;

        Piece target = board.get(m.to());
        if (target != null && target.getColor() == mover) return false;

        if (isCastlingMove(piece, m)) return isLegalCastle(mover, m);
        if (isEnPassantCapture(piece, m)) return isLegalEnPassant(mover, m);

        if (!piece.canMove(board, m.from(), m.to())) return false;

        ChessBoard copy = board.copy();
        copy.move(m.from(), m.to());

        if (piece instanceof Pawn) {
            if (mover == Color.WHITE && m.to().row() == 0) copy.set(m.to(), new Queen(Color.WHITE));
            if (mover == Color.BLACK && m.to().row() == 7) copy.set(m.to(), new Queen(Color.BLACK));
        }

        return !isInCheck(copy, mover);
    }

    protected boolean isCastlingMove(Piece piece, Move m) {
        return (piece instanceof King)
                && m.from().row() == m.to().row()
                && Math.abs(m.to().col() - m.from().col()) == 2;
    }

    protected boolean isLegalCastle(Color mover, Move m) {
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

        if (kingSide) {
            if (board.get(new Pos(row, 5)) != null) return false;
            if (board.get(new Pos(row, 6)) != null) return false;
        } else {
            if (board.get(new Pos(row, 1)) != null) return false;
            if (board.get(new Pos(row, 2)) != null) return false;
            if (board.get(new Pos(row, 3)) != null) return false;
        }

        if (isInCheck(board, mover)) return false;

        Pos step1 = kingSide ? new Pos(row, 5) : new Pos(row, 3);
        Pos step2 = kingSide ? new Pos(row, 6) : new Pos(row, 2);

        if (isSquareAttacked(board, step1, mover.opposite())) return false;
        if (isSquareAttacked(board, step2, mover.opposite())) return false;

        return true;
    }

    protected void doCastle(Color mover, Move m) {
        int row = (mover == Color.WHITE) ? 7 : 0;
        boolean kingSide = (m.to().col() == 6);

        board.move(new Pos(row, 4), m.to());
        if (kingSide) board.move(new Pos(row, 7), new Pos(row, 5));
        else board.move(new Pos(row, 0), new Pos(row, 3));
    }

    private boolean isEnPassantCapture(Piece piece, Move m) {
        if (!(piece instanceof Pawn)) return false;

        int dc = Math.abs(m.to().col() - m.from().col());
        int dr = m.to().row() - m.from().row();
        int dir = (piece.getColor() == Color.WHITE) ? -1 : 1;

        if (dc != 1 || dr != dir) return false;
        if (board.get(m.to()) != null) return false;
        return enPassantTarget != null && m.to().equals(enPassantTarget);
    }

    private boolean isLegalEnPassant(Color mover, Move m) {
        if (enPassantTarget == null || enPassantVictim == null) return false;

        Piece victim = board.get(enPassantVictim);
        if (!(victim instanceof Pawn) || victim.getColor() != mover.opposite()) return false;

        ChessBoard copy = board.copy();
        copy.move(m.from(), m.to());
        copy.set(enPassantVictim, null);
        return !isInCheck(copy, mover);
    }

    protected void updateCastlingRights(Pos from, Pos to, Piece moving, Piece captured) {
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
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Pos from = new Pos(r, c);
                Piece p = board.get(from);
                if (p == null || p.getColor() != side) continue;

                for (int rr = 0; rr < 8; rr++) {
                    for (int cc = 0; cc < 8; cc++) {
                        if (isLegalMove(new Move(from, new Pos(rr, cc)), side)) return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean isInCheck(Color side) {
        return isInCheck(board, side);
    }

    protected boolean isInCheck(ChessBoard b, Color side) {
        Pos king = findKing(b, side);
        if (king == null) return false;
        return isSquareAttacked(b, king, side.opposite());
    }

    protected boolean isSquareAttacked(ChessBoard b, Pos square, Color attacker) {
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Pos from = new Pos(r, c);
                Piece p = b.get(from);
                if (p == null || p.getColor() != attacker) continue;

                if (p instanceof Pawn) {
                    int dir = (attacker == Color.WHITE) ? -1 : 1;
                    if (square.row() == from.row() + dir && Math.abs(square.col() - from.col()) == 1) return true;
                    continue;
                }
                if (p.canMove(b, from, square)) return true;
            }
        }
        return false;
    }

    private Pos findKing(ChessBoard b, Color side) {
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Pos p = new Pos(r, c);
                Piece piece = b.get(p);
                if (piece instanceof King && piece.getColor() == side) return p;
            }
        }
        return null;
    }
}
