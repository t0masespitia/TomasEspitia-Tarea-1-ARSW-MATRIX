package matrix.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class Board {

    public final int rows;
    public final int cols;
    private CellType[][] grid;
    private Neo neo;
    private List<Agent> agents;
    private List<Position> phones;
    public volatile GameState state;

    private boolean paused;
    private int activeRunners;
    private int waitingRunners;

    private final Random rng = new Random();

    public Board(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;
        this.grid = new CellType[rows][cols];
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++)
                grid[r][c] = CellType.EMPTY;
        this.agents = new ArrayList<>();
        this.phones = new ArrayList<>();
        this.state = GameState.EDITING;
    }

    public synchronized void placeNeo(int row, int col) {
        if (state != GameState.EDITING) return;
        CellType target = grid[row][col];
        if (target != CellType.EMPTY && target != CellType.NEO) return;
        if (neo != null) grid[neo.getPosition().row()][neo.getPosition().col()] = CellType.EMPTY;
        grid[row][col] = CellType.NEO;
        neo = new Neo(new Position(row, col));
    }

    public synchronized void placeWall(int row, int col) {
        if (state != GameState.EDITING) return;
        if (grid[row][col] != CellType.EMPTY) return;
        grid[row][col] = CellType.WALL;
    }

    public synchronized void removeWall(int row, int col) {
        if (state != GameState.EDITING) return;
        if (grid[row][col] == CellType.WALL) grid[row][col] = CellType.EMPTY;
    }

    public synchronized void generateWalls(int n) {
        if (state != GameState.EDITING) return;
        for (int i = 0; i < n; i++) {
            Position p = randomEmpty();
            if (p == null) break;
            grid[p.row()][p.col()] = CellType.WALL;
        }
    }

    public synchronized void generatePhones(int n) {
        if (state != GameState.EDITING) return;
        phones.clear();
        for (int i = 0; i < n; i++) {
            Position p = randomEmpty();
            if (p == null) break;
            grid[p.row()][p.col()] = CellType.PHONE;
            phones.add(p);
        }
    }

    public synchronized void generateAgents(int n) {
        if (state != GameState.EDITING) return;
        agents.clear();
        for (int i = 0; i < n; i++) {
            Position p = randomEmpty();
            if (p == null) break;
            Agent a = new Agent(p);
            grid[p.row()][p.col()] = CellType.AGENT;
            agents.add(a);
        }
    }


    public synchronized void tryMoveNeo(Position next) {
        if (state != GameState.RUNNING) return;
        CellType cell = grid[next.row()][next.col()];
        if (cell == CellType.WALL || cell == CellType.AGENT) return;

        Position cur = neo.getPosition();
        grid[cur.row()][cur.col()] = CellType.EMPTY;

        if (cell == CellType.PHONE) {
            state = GameState.NEO_WINS;
        }

        grid[next.row()][next.col()] = CellType.NEO;
        neo.setPosition(next);
    }

    public synchronized void tryMoveAgent(Agent a, Position next) {
        if (state != GameState.RUNNING) return;
        CellType cell = grid[next.row()][next.col()];
        if (cell != CellType.EMPTY && cell != CellType.NEO) return;

        if (next.equals(neo.getPosition())) {
            state = GameState.AGENTS_WIN;
            return;
        }

        Position cur = a.getPosition();
        grid[cur.row()][cur.col()] = CellType.EMPTY;
        grid[next.row()][next.col()] = CellType.AGENT;
        a.setPosition(next);
    }


    public synchronized void pauseGame() {
        paused = true;
        state = GameState.PAUSED;
    }

    public synchronized void resumeGame() {
        paused = false;
        state = GameState.RUNNING;
        waitingRunners = 0;
        notifyAll();
    }

    public synchronized void checkPause() throws InterruptedException {
        while (paused) {
            waitingRunners++;
            notifyAll();
            wait();
            waitingRunners--;
        }
    }

    public synchronized void waitUntilAllPaused() throws InterruptedException {
        while (waitingRunners < activeRunners) {
            wait();
        }
    }

    public synchronized void registerRunner() {
        activeRunners++;
    }

    public synchronized void unregisterRunner() {
        activeRunners--;
        notifyAll();
    }


    public synchronized GameState getState() {
        return state;
    }

    public synchronized CellType[][] getGrid() {
        CellType[][] copy = new CellType[rows][cols];
        for (int r = 0; r < rows; r++)
            copy[r] = grid[r].clone();
        return copy;
    }

    public synchronized Neo getNeo() {
        return neo;
    }

    public synchronized List<Agent> getAgents() {
        return Collections.unmodifiableList(new ArrayList<>(agents));
    }

    public synchronized List<Position> getPhones() {
        return Collections.unmodifiableList(new ArrayList<>(phones));
    }

    public boolean isValid(int row, int col) {
        return row >= 0 && row < rows && col >= 0 && col < cols;
    }


    private Position randomEmpty() {
        List<Position> empty = new ArrayList<>();
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++)
                if (grid[r][c] == CellType.EMPTY) empty.add(new Position(r, c));
        if (empty.isEmpty()) return null;
        return empty.get(rng.nextInt(empty.size()));
    }
}

