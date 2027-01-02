package view;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import model.*;
import java.util.Random;
import java.awt.image.BufferedImage;
import java.awt.Graphics2D;
import javax.swing.SwingUtilities;

class VistaTest {
    @Test void mappaRenderizzabileSenzaFinestra() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MappaPanel pannello = new MappaPanel();
            pannello.setSize(800, 540);
            pannello.mostra(Missione.genera(1,0,new Random(3)));
            BufferedImage immagine = new BufferedImage(800,540,BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = immagine.createGraphics();
            pannello.paint(g);
            g.dispose();
            assertNotEquals(immagine.getRGB(0,0),immagine.getRGB(400,270));
        });
    }

    @Test void filtroOrdiniPerMarcaESeriale() {
        Missione m = Missione.genera(1,0,new Random(3));
        Ordine o = m.getOrdini().get(0);
        OrdiniTableModel t = new OrdiniTableModel();
        t.aggiorna(m,o.getSerialeRichiesto().toLowerCase(java.util.Locale.ROOT));
        assertEquals(1,t.getRowCount());
        assertEquals(o.getSerialeRichiesto(),t.getValueAt(0,0));
        t.aggiorna(m,o.getMarcaRichiesta());
        assertTrue(t.getRowCount()>=1);
        t.aggiorna(m,"non presente");
        assertEquals(0,t.getRowCount());
    }
}
