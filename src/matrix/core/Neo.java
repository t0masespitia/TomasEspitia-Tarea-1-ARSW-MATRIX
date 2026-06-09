package matrix.core;

public class Neo {
    private Position position;

    public Neo(Position position) {
        this.position = position;
    }

    public synchronized Position getPosition() {
        return position;
    }

    public synchronized void setPosition(Position p) {
        this.position = p;
    }
}
