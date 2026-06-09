package matrix.core;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;

public class BFS {

    private static final int[][] DIRS = {{-1,0},{1,0},{0,-1},{0,1}};

    private BFS() {}

    public static Position nextStep(Board board, Position origin, Position target, boolean avoidAgents) {
        CellType[][] grid = board.getGrid();
        Queue<Position> queue = new LinkedList<>();
        Map<Position, Position> parent = new HashMap<>();

        queue.add(origin);
        parent.put(origin, null);

        while (!queue.isEmpty()) {
            Position cur = queue.poll();

            if (cur.equals(target)) {
                return reconstruct(parent, origin, target);
            }

            for (int[] d : DIRS) {
                int nr = cur.row() + d[0];
                int nc = cur.col() + d[1];
                if (!board.isValid(nr, nc)) continue;

                Position next = new Position(nr, nc);
                if (parent.containsKey(next)) continue;

                CellType cell = grid[nr][nc];
                if (cell == CellType.WALL) continue;
                if (avoidAgents && cell == CellType.AGENT) continue;

                parent.put(next, cur);
                queue.add(next);
            }
        }

        return null;
    }

    private static Position reconstruct(Map<Position, Position> parent, Position origin, Position target) {
        Position cur = target;
        while (!parent.get(cur).equals(origin)) {
            cur = parent.get(cur);
        }
        return cur;
    }
}

