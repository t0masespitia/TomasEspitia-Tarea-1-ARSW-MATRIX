package matrix.ui;

import matrix.concurrency.AgentRunner;
import matrix.concurrency.NeoRunner;
import matrix.core.Agent;
import matrix.core.Board;
import matrix.core.GameState;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class MatrixFrame extends JFrame {

    private static final int TICK_MS = 60;

    private Board board;
    private BoardPanel boardPanel;

    private JPanel modePanel;
    private JSpinner spinSize;

    private JSpinner spinWalls;
    private JSpinner spinPhones;
    private JSpinner spinAgents;
    private JButton btnGenWalls;
    private JButton btnGenPhones;
    private JButton btnGenAgents;
    private JButton btnStart;
    private JButton btnPause;
    private JButton btnReset;
    private JLabel statusLabel;
    private JPanel controls;

    private List<Thread> runners = new ArrayList<>();
    private Timer gameClock;
    private boolean gameOverShown = false;

    public MatrixFrame() {
        super("Matrix Game");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        buildUI();

        int n = (int) spinSize.getValue();
        board = new Board(n, n);
        boardPanel = new BoardPanel(board);
        registerClickCallback();

        gameClock = new Timer(TICK_MS, e -> tick());
        gameClock.start();

        boardPanel.setPreferredSize(new Dimension(n * BoardPanel.CELL, n * BoardPanel.CELL));
        add(modePanel,  BorderLayout.NORTH);
        add(boardPanel, BorderLayout.CENTER);
        add(controls,   BorderLayout.SOUTH);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
        setVisible(true);
    }


    private void buildUI() {
        setLayout(new BorderLayout(0, 0));

        // Top bar
        statusLabel = new JLabel("Haz clic en una celda para colocar a Neo");
        statusLabel.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));

        spinSize = new JSpinner(new SpinnerNumberModel(15, 5, 30, 1));
        ((JSpinner.DefaultEditor) spinSize.getEditor()).getTextField().setColumns(2);
        spinSize.addChangeListener(e -> {
            if (board == null || board.getState() == GameState.EDITING) rebuildBoard();
        });

        modePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        modePanel.setBorder(BorderFactory.createTitledBorder("Configuración"));
        modePanel.add(new JLabel("Tamaño (n×n):"));
        modePanel.add(spinSize);
        modePanel.add(Box.createHorizontalStrut(8));
        modePanel.add(statusLabel);

        // Controls (bottom)
        int maxWalls = 15 * 15 / 2;
        spinWalls  = new JSpinner(new SpinnerNumberModel(10, 1, maxWalls, 1));
        spinPhones = new JSpinner(new SpinnerNumberModel(2, 1, 3, 1));
        spinAgents = new JSpinner(new SpinnerNumberModel(3, 1, 10, 1));
        btnGenWalls  = new JButton("Generar muros");
        btnGenPhones = new JButton("Generar teléfonos");
        btnGenAgents = new JButton("Generar agentes");
        btnStart  = new JButton("Iniciar");
        btnPause  = new JButton("Pausar");
        btnReset  = new JButton("Reiniciar");
        btnPause.setEnabled(false);

        btnGenWalls.addActionListener(e -> {
            board.generateWalls((int) spinWalls.getValue());
            btnGenWalls.setEnabled(false);
            spinWalls.setEnabled(false);
        });
        btnGenPhones.addActionListener(e -> {
            board.generatePhones((int) spinPhones.getValue());
            btnGenPhones.setEnabled(false);
            spinPhones.setEnabled(false);
        });
        btnGenAgents.addActionListener(e -> {
            board.generateAgents((int) spinAgents.getValue());
            btnGenAgents.setEnabled(false);
            spinAgents.setEnabled(false);
        });
        btnStart.addActionListener(e -> startGame());
        btnPause.addActionListener(e -> togglePause());
        btnReset.addActionListener(e -> resetGame());

        controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        controls.add(new JLabel("Muros:"));     controls.add(spinWalls);  controls.add(btnGenWalls);
        controls.add(new JLabel("Teléfonos:")); controls.add(spinPhones); controls.add(btnGenPhones);
        controls.add(new JLabel("Agentes:"));   controls.add(spinAgents); controls.add(btnGenAgents);
        controls.add(btnStart);
        controls.add(btnPause);
        controls.add(btnReset);

    }

    private void registerClickCallback() {
        boardPanel.setOnCellClick((row, col) -> {
            board.placeNeo(row, col);
            boardPanel.repaint();
        });
    }


    private void startGame() {
        if (board.getNeo() == null) {
            JOptionPane.showMessageDialog(this, "Coloca a Neo primero.", "Atención", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (board.getPhones().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Genera al menos un teléfono.", "Atención", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (board.getAgents().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Genera al menos un agente.", "Atención", JOptionPane.WARNING_MESSAGE);
            return;
        }

        board.state = GameState.RUNNING;
        gameOverShown = false;
        runners.clear();

        Thread neoThread = new Thread(new NeoRunner(board), "NeoRunner");
        neoThread.setDaemon(true);
        neoThread.start();
        runners.add(neoThread);

        for (Agent agent : board.getAgents()) {
            Thread t = new Thread(new AgentRunner(agent, board), "AgentRunner");
            t.setDaemon(true);
            t.start();
            runners.add(t);
        }

        setEditingEnabled(false);
        btnStart.setEnabled(false);
        btnPause.setEnabled(true);
    }

    private void togglePause() {
        if (board.getState() == GameState.RUNNING) {
            board.pauseGame();
            btnPause.setText("Reanudar");
            new Thread(() -> {
                try {
                    board.waitUntilAllPaused();
                    int phones  = board.getPhones().size();
                    int agents  = board.getAgents().size();
                    SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(this,
                            "Juego pausado.\nTeléfonos restantes: " + phones +
                            "\nAgentes activos: " + agents,
                            "Pausa", JOptionPane.INFORMATION_MESSAGE));
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }, "PauseWaiter").start();
        } else if (board.getState() == GameState.PAUSED) {
            board.resumeGame();
            btnPause.setText("Pausar");
        }
    }

    private void rebuildBoard() {
        int n = (int) spinSize.getValue();
        board = new Board(n, n);

        int maxWalls = n * n / 2;
        SpinnerNumberModel wallModel = (SpinnerNumberModel) spinWalls.getModel();
        wallModel.setMaximum(maxWalls);
        if ((int) spinWalls.getValue() > maxWalls) spinWalls.setValue(maxWalls);

        remove(boardPanel);
        boardPanel = new BoardPanel(board);
        boardPanel.setPreferredSize(new Dimension(n * BoardPanel.CELL, n * BoardPanel.CELL));
        add(boardPanel, BorderLayout.CENTER);
        registerClickCallback();

        btnGenWalls.setEnabled(true);
        spinWalls.setEnabled(true);
        btnGenPhones.setEnabled(true);
        spinPhones.setEnabled(true);
        btnGenAgents.setEnabled(true);
        spinAgents.setEnabled(true);

        pack();
        setResizable(false);
        revalidate();
        repaint();
    }

    private void resetGame() {
        for (Thread t : runners) t.interrupt();
        runners.clear();

        rebuildBoard();

        setEditingEnabled(true);
        btnStart.setEnabled(true);
        btnPause.setEnabled(false);
        btnPause.setText("Pausar");
        statusLabel.setText("Haz clic en una celda para colocar a Neo");
        gameOverShown = false;
    }


    private void tick() {
        boardPanel.repaint();

        if (gameOverShown) return;
        GameState state = board.getState();
        if (state == GameState.NEO_WINS || state == GameState.AGENTS_WIN) {
            gameOverShown = true;
            gameClock.stop();
            stopRunners();
            String msg = state == GameState.NEO_WINS
                    ? "¡Neo logró escapar!"
                    : "¡Los agentes capturaron a Neo!";
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(this, msg, "Fin del juego", JOptionPane.INFORMATION_MESSAGE);
                resetGame();
                gameClock.start();
            });
        }
    }

    private void stopRunners() {
        for (Thread t : runners) t.interrupt();
    }


    private void setEditingEnabled(boolean enabled) {
        spinSize.setEnabled(enabled);
        spinWalls.setEnabled(enabled);
        spinPhones.setEnabled(enabled);
        spinAgents.setEnabled(enabled);
        btnGenWalls.setEnabled(enabled);
        btnGenPhones.setEnabled(enabled);
        btnGenAgents.setEnabled(enabled);
        if (!enabled) statusLabel.setText("Juego en curso");
    }
}

