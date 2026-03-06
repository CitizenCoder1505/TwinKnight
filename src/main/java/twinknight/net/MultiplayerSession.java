package twinknight.net;

import twinknight.core.Color;
import twinknight.core.Move;
import twinknight.core.Pos;
import twinknight.core.TimeControl;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

public final class MultiplayerSession implements AutoCloseable {

    public interface Listener {
        void onInfo(String text);
        void onConnected(Color localColor, TimeControl tc, String peerAddress);
        void onRemoteMove(Move move, int whiteSeconds, int blackSeconds);
        void onRemoteDrawOffer();
        void onRemoteDrawAccept();
        void onRemoteDrawDecline();
        void onRemoteResign();
        void onRemoteLoseOnTime(Color loser);
        void onRemoteUndoRequest();
        void onRemoteUndoAccept();
        void onRemoteUndoDecline();
        void onRemoteNewGame(TimeControl tc);
        void onDisconnected(String reason);
        void onError(String message, Exception ex);
    }

    private final Listener listener;

    private ServerSocket serverSocket;
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;

    private volatile boolean closed = false;
    private volatile Color localColor;
    private volatile TimeControl timeControl;
    private volatile boolean host;

    private MultiplayerSession(Listener listener) {
        this.listener = listener;
    }

    public static MultiplayerSession host(int port, TimeControl tc, Listener listener) throws IOException {
        MultiplayerSession session = new MultiplayerSession(listener);
        session.host = true;
        session.serverSocket = new ServerSocket(port);

        Thread acceptThread = new Thread(() -> session.acceptClient(tc), "chess-host-accept");
        acceptThread.setDaemon(true);
        acceptThread.start();

        return session;
    }

    public static MultiplayerSession join(String hostIp, int port, Listener listener) throws IOException {
        MultiplayerSession session = new MultiplayerSession(listener);
        session.host = false;

        Socket s = new Socket();
        s.connect(new InetSocketAddress(hostIp, port), 5000);
        session.attachSocket(s);

        listener.onInfo("Connected to host. Waiting for game start...");
        session.startReader();

        return session;
    }

    private void acceptClient(TimeControl tc) {
        try {
            listener.onInfo("Waiting for opponent on port " + serverSocket.getLocalPort() + "...");
            Socket s = serverSocket.accept();
            attachSocket(s);

            localColor = Color.WHITE;
            timeControl = tc;

            sendRaw("START|" + Color.BLACK.name() + "|" + tc.baseSeconds() + "|" + tc.incrementSeconds());
            listener.onConnected(Color.WHITE, tc, socket.getInetAddress().getHostAddress());

            startReader();
        } catch (Exception ex) {
            if (!closed) {
                listener.onError("Failed while waiting for opponent.", ex);
                close();
            }
        }
    }

    private void attachSocket(Socket s) throws IOException {
        this.socket = s;
        this.in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
        this.out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
    }

    private void startReader() {
        Thread reader = new Thread(() -> {
            try {
                String line;
                while (!closed && (line = in.readLine()) != null) {
                    handleLine(line);
                }
                if (!closed) {
                    listener.onDisconnected("Opponent disconnected.");
                    close();
                }
            } catch (Exception ex) {
                if (!closed) {
                    listener.onError("Connection lost.", ex);
                    listener.onDisconnected("Connection lost.");
                    close();
                }
            }
        }, "chess-net-reader");

        reader.setDaemon(true);
        reader.start();
    }

    private void handleLine(String line) {
        String[] p = line.split("\\|");
        if (p.length == 0) return;

        switch (p[0]) {
            case "START" -> {
                // client receives assigned color from host
                localColor = Color.valueOf(p[1]);
                int base = Integer.parseInt(p[2]);
                int inc = Integer.parseInt(p[3]);
                timeControl = new TimeControl(base, inc, (base / 60) + "+" + inc);

                String peer = socket != null ? socket.getInetAddress().getHostAddress() : "unknown";
                listener.onConnected(localColor, timeControl, peer);
            }

            case "MOVE" -> {
                Move move = new Move(
                        new Pos(Integer.parseInt(p[1]), Integer.parseInt(p[2])),
                        new Pos(Integer.parseInt(p[3]), Integer.parseInt(p[4]))
                );
                int whiteSeconds = Integer.parseInt(p[5]);
                int blackSeconds = Integer.parseInt(p[6]);
                listener.onRemoteMove(move, whiteSeconds, blackSeconds);
            }

            case "DRAW_OFFER" -> listener.onRemoteDrawOffer();
            case "DRAW_ACCEPT" -> listener.onRemoteDrawAccept();
            case "DRAW_DECLINE" -> listener.onRemoteDrawDecline();
            case "RESIGN" -> listener.onRemoteResign();
            case "UNDO_REQ" -> listener.onRemoteUndoRequest();
            case "UNDO_ACCEPT" -> listener.onRemoteUndoAccept();
            case "UNDO_DECLINE" -> listener.onRemoteUndoDecline();

            case "TIME_LOSS" -> {
                Color loser = Color.valueOf(p[1]);
                listener.onRemoteLoseOnTime(loser);
            }

            case "NEW_GAME" -> {
                int base = Integer.parseInt(p[1]);
                int inc = Integer.parseInt(p[2]);
                TimeControl tc = new TimeControl(base, inc, (base / 60) + "+" + inc);
                this.timeControl = tc;
                listener.onRemoteNewGame(tc);
            }

            default -> listener.onInfo("Ignoring unknown message: " + line);
        }
    }

    private synchronized void sendRaw(String line) {
        if (closed || out == null) return;
        out.println(line);
        out.flush();
    }

    public void sendMove(Move move, int whiteSeconds, int blackSeconds) {
        sendRaw("MOVE|"
                + move.from().row() + "|" + move.from().col() + "|"
                + move.to().row() + "|" + move.to().col() + "|"
                + whiteSeconds + "|" + blackSeconds);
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

    public void sendUndoRequest() {
        sendRaw("UNDO_REQ");
    }

    public void sendUndoAccept() {
        sendRaw("UNDO_ACCEPT");
    }

    public void sendUndoDecline() {
        sendRaw("UNDO_DECLINE");
    }

    public void sendLoseOnTime(Color loser) {
        sendRaw("TIME_LOSS|" + loser.name());
    }

    public void sendNewGame(TimeControl tc) {
        sendRaw("NEW_GAME|" + tc.baseSeconds() + "|" + tc.incrementSeconds());
    }

    public Color getLocalColor() {
        return localColor;
    }

    public TimeControl getTimeControl() {
        return timeControl;
    }

    public boolean isHost() {
        return host;
    }

    @Override
    public synchronized void close() {
        if (closed) return;
        closed = true;

        try { if (in != null) in.close(); } catch (Exception ignored) {}
        try { if (out != null) out.close(); } catch (Exception ignored) {}
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
        try { if (serverSocket != null) serverSocket.close(); } catch (Exception ignored) {}
    }
}