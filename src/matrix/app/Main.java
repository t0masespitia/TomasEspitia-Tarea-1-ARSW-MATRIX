package matrix.app;

import matrix.ui.MatrixFrame;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(MatrixFrame::new);
    }
}
