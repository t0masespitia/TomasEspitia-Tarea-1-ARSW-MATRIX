package matrix.core;

public class Agent {
    private Position position;

    public Agent(Position position) {
        this.position = position;
    }

    public synchronized Position getPosition() {
        return position;
    }

    public synchronized void setPosition(Position p) {
        this.position = p;
    }
}
