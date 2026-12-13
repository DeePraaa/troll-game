package onemore;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import onemore.view.GamePanel;

// Atribusi AI: dibantu Claude (Anthropic) untuk memperbarui titik masuk: penutupan jendela menghentikan loop dengan aman (syarat 6).
/** Titik masuk aplikasi One More. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            final JFrame frame = new JFrame("One More");
            final GamePanel panel = new GamePanel();
            frame.add(panel);
            frame.pack();
            frame.setResizable(false);
            frame.setLocationRelativeTo(null);
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    panel.shutdown();      // hentikan loop game dengan aman, simpan progres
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
