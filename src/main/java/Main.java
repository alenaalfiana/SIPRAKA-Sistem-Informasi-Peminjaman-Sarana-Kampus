import util.KoneksiDB;
import util.UIStyle;
import ui.LoginFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Titik masuk utama aplikasi desktop SIPRAKA.
 */
public class Main {
    public static void main(String[] args) {
        UIStyle.initLookAndFeel();

        if (!KoneksiDB.testConnection()) {
            JOptionPane.showMessageDialog(
                    null,
                    "Tidak dapat terhubung ke database PostgreSQL (sipraka_db).\n"
                            + "Pastikan PostgreSQL berjalan di localhost:5432 dengan database 'sipraka_db'.",
                    "Kesalahan Koneksi Database",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        });
    }
}
