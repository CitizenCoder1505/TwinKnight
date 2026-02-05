package twinknight.core;

public class Move {
    private final Pos from;
    private final Pos to;

    public Move(Pos from, Pos to) {
        this.from = from;
        this.to = to;
    }

    public Pos from() { return from; }
    public Pos to() { return to; }
}
