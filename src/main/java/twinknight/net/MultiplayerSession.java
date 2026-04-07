package twinknight.net;

import twinknight.core.Move;
import twinknight.core.Pos;
import twinknight.core.TimeControl;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class MultiplayerSession implements Closeable {

    public interface Listener {
        void onInfo(String text);
        void onConnected(twinknight.core.Color assignedColor, TimeControl tc, String peerAddress);
        void onRemoteMove(Move move, int remoteWhite, int remoteBlack, char promotionType);
        void onRemoteDrawOffer();
        void onRemoteDrawAccept();
        void onRemoteDrawDecline();
        void onRemoteResign();
        void onRemoteLoseOnTime(twinknight.core.Color loser);
        void onRemoteUndoRequest();
        void onRemoteUndoAccept(int remoteWhite, int remoteBlack, String pliesCsv);
        void onRemoteUndoDecline();
        void onRemoteNewGame(TimeControl tc);

        void onRemoteRematchRequest();
        void onRemoteRematchAccept();
        void onRemoteRematchDecline();

        void onDisconnected(String reason);
        void onError(String message, Exception ex);
    }

    private final Listener listener;
    private final boolean host;

    private ServerSocket serverSocket;
    private Socket socket;
    private BufferedReader in;
    private BufferedWriter out;
    private Thread readerThread;

    private volatile boolean closed = false;
    private volatile boolean leaveSent = false;

    private TimeControl agreedTimeControl;

    private MultiplayerSession(boolean host, Listener listener) {
        this.host = host;
        this.listener = listener;
    }

    public static MultiplayerSession host(int port, TimeControl tc, Listener listener) throws IOException {
        MultiplayerSession session = new MultiplayerSession(true, listener);
        session.agreedTimeControl = tc;
        session.startHosting(port);
        return session;
    }

    public static MultiplayerSession join(String ip, int port, Listener listener) throws IOException {
        MultiplayerSession session = new MultiplayerSession(false, listener);
        session.startJoining(ip, port);
        return session;
    }

    public boolean isHost() {
        return host;
    }

    private void startHosting(int port) throws IOException {
        serverSocket = new ServerSocket(port);

        Thread acceptThread = new Thread(() -> {
            try {
                listener.onInfo("Hosting on port " + port + ". Waiting for opponent...");
                Socket accepted = serverSocket.accept();
                if (closed) {
                    accepted.close();
                    return;
                }
                attachSocket(accepted);
                sendRaw("WELCOME|" + agreedTimeControl.baseSeconds() + "|" + agreedTimeControl.incrementSeconds());
                listener.onConnected(
                        twinknight.core.Color.WHITE,
                        agreedTimeControl,
                        accepted.getInetAddress().getHostAddress()
                );
            } catch (IOException e) {
                if (!closed) {
                    listener.onError("Failed while hosting.", e);
                }
            }
        }, "multiplayer-accept");

        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    private void startJoining(String ip, int port) throws IOException {
        listener.onInfo("Connecting to " + ip + ":" + port + " ...");
        Socket s = new Socket(ip, port);
        attachSocket(s);
    }

    private synchronized void attachSocket(Socket s) throws IOException {
        this.socket = s;
        this.in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
        this.out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));
        startReader();
    }

    private void startReader() {
        readerThread = new Thread(() -> {
            try {
                String line;
                while (!closed && (line = in.readLine()) != null) {
                    handleLine(line);
                }

                if (!closed) {
                    listener.onDisconnected("Opponent disconnected.");
                    close();
                }
            } catch (IOException e) {
                if (!closed) {
                    listener.onDisconnected("Connection lost.");
                    close();
                }
            }
        }, "multiplayer-reader");

        readerThread.setDaemon(true);
        readerThread.start();
    }

    private void handleLine(String line) {
        try {
            String[] parts = line.split("\\|");

            switch (parts[0]) {
                case "WELCOME" -> {
                    int base = Integer.parseInt(parts[1]);
                    int inc = Integer.parseInt(parts[2]);
                    agreedTimeControl = TimeControl.ofMinutes(base / 60, inc);
                    listener.onConnected(
                            twinknight.core.Color.BLACK,
                            agreedTimeControl,
                            socket.getInetAddress().getHostAddress()
                    );
                }

                case "MOVE" -> {
                    Pos from = parsePos(parts[1]);
                    Pos to = parsePos(parts[2]);
                    int white = Integer.parseInt(parts[3]);
                    int black = Integer.parseInt(parts[4]);
                    char promotionType = (parts.length >= 6 && !parts[5].isEmpty())
                            ? parts[5].charAt(0)
                            : 'Q';
                    listener.onRemoteMove(new Move(from, to), white, black, promotionType);
                }

                case "DRAW_OFFER" -> listener.onRemoteDrawOffer();
                case "DRAW_ACCEPT" -> listener.onRemoteDrawAccept();
                case "DRAW_DECLINE" -> listener.onRemoteDrawDecline();
                case "RESIGN" -> listener.onRemoteResign();

                case "LOSE_ON_TIME" -> {
                    twinknight.core.Color loser = twinknight.core.Color.valueOf(parts[1]);
                    listener.onRemoteLoseOnTime(loser);
                }

                case "UNDO_REQUEST" -> listener.onRemoteUndoRequest();
                case "UNDO_ACCEPT" -> {
                    int white = parts.length >= 2 ? Integer.parseInt(parts[1]) : -1;
                    int black = parts.length >= 3 ? Integer.parseInt(parts[2]) : -1;
                    String pliesCsv = parts.length >= 4 ? parts[3] : "";
                    listener.onRemoteUndoAccept(white, black, pliesCsv);
                }
                case "UNDO_DECLINE" -> listener.onRemoteUndoDecline();

                case "NEW_GAME" -> {
                    int base = Integer.parseInt(parts[1]);
                    int inc = Integer.parseInt(parts[2]);
                    TimeControl tc = TimeControl.ofMinutes(base / 60, inc);
                    agreedTimeControl = tc;
                    listener.onRemoteNewGame(tc);
                }

                case "REMATCH_REQUEST" -> listener.onRemoteRematchRequest();
                case "REMATCH_ACCEPT" -> listener.onRemoteRematchAccept();
                case "REMATCH_DECLINE" -> listener.onRemoteRematchDecline();

                case "LEAVE" -> {
                    listener.onDisconnected("Opponent left the match.");
                    close();
                }

                default -> listener.onInfo("Unknown network message: " + line);
            }
        } catch (Exception e) {
            listener.onError("Failed to parse network message: " + line, e);
        }
    }

    private Pos parsePos(String text) {
        int row = text.charAt(0) - '0';
        int col = text.charAt(1) - '0';
        return new Pos(row, col);
    }

    private String encodePos(Pos p) {
        return "" + p.row() + p.col();
    }

    public void sendMove(Move move, int whiteSeconds, int blackSeconds) {
        sendMove(move, whiteSeconds, blackSeconds, 'Q');
    }

    public void sendMove(Move move, int whiteSeconds, int blackSeconds, char promotionType) {
        sendRaw("MOVE|" + encodePos(move.from()) + "|" + encodePos(move.to()) + "|" + whiteSeconds + "|" + blackSeconds + "|" + Character.toUpperCase(promotionType));
    }

    public void sendDrawOffer() {
        sendRaw("DRAW_OFFER");
    }

    public void sendDrawAccept() {
        sendRaw("DRAW_ACCEPT");
    }

    public void sendDrawDecline() {
        sendRaw("DRAW_DECLINE");
    }

    public void sendResign() {
        sendRaw("RESIGN");
    }

    public void sendLoseOnTime(twinknight.core.Color loser) {
        sendRaw("LOSE_ON_TIME|" + loser.name());
    }

    public void sendUndoRequest() {
        sendRaw("UNDO_REQUEST");
    }

    public void sendUndoAccept() {
        sendRaw("UNDO_ACCEPT");
    }

    public void sendUndoAccept(int whiteSeconds, int blackSeconds) {
        sendRaw("UNDO_ACCEPT|" + whiteSeconds + "|" + blackSeconds);
    }

    public void sendUndoAccept(int whiteSeconds, int blackSeconds, String pliesCsv) {
        String payload = pliesCsv == null ? "" : pliesCsv;
        sendRaw("UNDO_ACCEPT|" + whiteSeconds + "|" + blackSeconds + "|" + payload);
    }

    public void sendUndoDecline() {
        sendRaw("UNDO_DECLINE");
    }

    public void sendNewGame(TimeControl tc) {
        agreedTimeControl = tc;
        sendRaw("NEW_GAME|" + tc.baseSeconds() + "|" + tc.incrementSeconds());
    }

    public void sendRematchRequest() {
        sendRaw("REMATCH_REQUEST");
    }

    public void sendRematchAccept() {
        sendRaw("REMATCH_ACCEPT");
    }

    public void sendRematchDecline() {
        sendRaw("REMATCH_DECLINE");
    }

    public void sendLeave() {
        if (closed || leaveSent) return;
        leaveSent = true;
        sendRaw("LEAVE");
    }

    public synchronized void leaveSession() {
        if (closed) return;
        try {
            sendLeave();
        } catch (Exception ignored) {
        }
        close();
    }

    private synchronized void sendRaw(String text) {
        if (closed || out == null) return;
        try {
            out.write(text);
            out.newLine();
            out.flush();
        } catch (IOException e) {
            if (!closed) {
                listener.onError("Failed to send network message.", e);
            }
        }
    }

    @Override
    public synchronized void close() {
        if (closed) return;
        closed = true;

        try {
            if (in != null) in.close();
        } catch (IOException ignored) {
        }

        try {
            if (out != null) out.close();
        } catch (IOException ignored) {
        }

        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {
        }

        try {
            if (serverSocket != null) serverSocket.close();
        } catch (IOException ignored) {
        }
    }
}
