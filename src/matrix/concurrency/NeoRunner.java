package matrix.concurrency;

import matrix.core.BFS;
import matrix.core.Board;
import matrix.core.GameState;
import matrix.core.Position;

import java.util.Comparator;
import java.util.List;

public class NeoRunner implements Runnable {

    private final Board board;

    public NeoRunner(Board board) {
        this.board = board;
    }

    @Override
    public void run() {
        board.registerRunner();
        try {
            while (!Thread.currentThread().isInterrupted()
                    && isActive(board.getState())) {
                board.checkPause();

                List<Position> phones = board.getPhones();
                if (phones.isEmpty()) break;

                Position neoPos = board.getNeo().getPosition();
                Position closest = phones.stream()
                        .min(Comparator.comparingInt(p -> manhattan(neoPos, p)))
                        .orElse(null);
                if (closest == null) break;

                Position next = BFS.nextStep(board, neoPos, closest, true);
                if (next != null) board.tryMoveNeo(next);

                Thread.sleep(300);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            board.unregisterRunner();
        }
    }

    private static boolean isActive(GameState s) {
        return s == GameState.RUNNING || s == GameState.PAUSED;
    }

    private static int manhattan(Position a, Position b) {
        return Math.abs(a.row() - b.row()) + Math.abs(a.col() - b.col());
    }
}

