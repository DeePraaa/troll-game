package onemore;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import onemore.view.GamePanel;

/** Titik masuk aplikasi One More. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("One More");
            GamePanel panel = new GamePanel();
            frame.add(panel);
            frame.pack();
            frame.setResizable(false);
            frame.setLocationRelativeTo(null);
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    panel.stop();            // hentikan game loop dulu, baru keluar
                    frame.dispose();
                    System.exit(0);
                }
            });
            frame.setVisible(true);
            panel.requestFocusInWindow();
            panel.start();
        });
    }
}
