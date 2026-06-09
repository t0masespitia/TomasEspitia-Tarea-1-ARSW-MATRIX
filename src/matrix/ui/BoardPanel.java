package matrix.ui;

import matrix.core.Board;
import matrix.core.CellType;
import matrix.core.GameState;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.BiConsumer;

public class BoardPanel extends JPanel {

    static final int CELL = 28;

    private final Board board;
    private BiConsumer<Integer, Integer> onCellClick;

    public BoardPanel(Board board) {
        this.board = board;
        setPreferredSize(new Dimension(board.cols * CELL, board.rows * CELL));
        setMinimumSize(new Dimension(board.cols * CELL, board.rows * CELL));
        setMaximumSize(new Dimension(board.cols * CELL, board.rows * CELL));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (board.getState() != GameState.EDITING) return;
                int row = e.getY() / CELL;
                int col = e.getX() / CELL;
                if (board.isValid(row, col) && onCellClick != null) {
                    onCellClick.accept(row, col);
                }
            }
        });
    }

    public void setOnCellClick(BiConsumer<Integer, Integer> handler) {
        this.onCellClick = handler;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setFont(new Font("Arial", Font.BOLD, 13));
        CellType[][] grid = board.getGrid();
        FontMetrics fm = g2.getFontMetrics();

        for (int r = 0; r < board.rows; r++) {
            for (int c = 0; c < board.cols; c++) {
                int x = c * CELL;
                int y = r * CELL;
                CellType cell = grid[r][c];

                switch (cell) {
                    case WALL  -> { g2.setColor(Color.DARK_GRAY);  g2.fillRect(x, y, CELL, CELL); }
                    case NEO   -> { g2.setColor(Color.GREEN);      g2.fillRect(x, y, CELL, CELL); drawLabel(g2, fm, "N", x, y); }
                    case AGENT -> { g2.setColor(Color.RED);        g2.fillRect(x, y, CELL, CELL); drawLabel(g2, fm, "A", x, y); }
                    case PHONE -> { g2.setColor(Color.BLUE);       g2.fillRect(x, y, CELL, CELL); drawLabel(g2, fm, "T", x, y); }
                    default    -> {
                        g2.setColor(Color.WHITE);
                        g2.fillRect(x, y, CELL, CELL);
                        g2.setColor(new Color(200, 200, 200));
                        g2.drawRect(x, y, CELL, CELL);
                    }
                }
            }
        }
    }

    private void drawLabel(Graphics2D g2, FontMetrics fm, String label, int x, int y) {
        g2.setColor(Color.WHITE);
        int tx = x + (CELL - fm.stringWidth(label)) / 2;
        int ty = y + (CELL - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(label, tx, ty);
    }
}

