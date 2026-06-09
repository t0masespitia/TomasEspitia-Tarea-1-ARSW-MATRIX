package matrix.concurrency;

import matrix.core.Agent;
import matrix.core.BFS;
import matrix.core.Board;
import matrix.core.GameState;
import matrix.core.Position;

public class AgentRunner implements Runnable {

    private final Agent agent;
    private final Board board;

    public AgentRunner(Agent agent, Board board) {
        this.agent = agent;
        this.board = board;
    }

    @Override
    public void run() {
        board.registerRunner();
        try {
            while (!Thread.currentThread().isInterrupted()
                    && isActive(board.getState())) {
                board.checkPause();

                Position neoPos = board.getNeo().getPosition();
                Position next = BFS.nextStep(board, agent.getPosition(), neoPos, false);
                if (next != null) board.tryMoveAgent(agent, next);

                Thread.sleep(400);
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
}

