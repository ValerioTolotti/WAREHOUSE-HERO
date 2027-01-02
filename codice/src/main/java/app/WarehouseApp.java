package app;

import controller.GestorePartita;

import java.nio.file.Path;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import persistence.GestoreSalvataggi;
import view.MagazzinoFrame;

/** Punto d'ingresso dell'applicazione desktop. */
public class WarehouseApp {
    private static final Logger logger = LogManager.getLogger(WarehouseApp.class);

    public static void main(String[] args) {
        logger.info("Avvio di Warehouse Hero");
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
                GestoreSalvataggi salvataggi = new GestoreSalvataggi(Path.of("data", "warehouse-hero.db"));
                new MagazzinoFrame(new GestorePartita(salvataggi)).setVisible(true);
            } catch (Exception e) {
                logger.error("Impossibile avviare Warehouse Hero", e);
                JOptionPane.showMessageDialog(null, "Avvio non riuscito: " + e.getMessage(),
                        "Warehouse Hero", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
