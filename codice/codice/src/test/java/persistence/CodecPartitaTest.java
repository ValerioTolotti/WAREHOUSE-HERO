package persistence;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import model.*;
import java.util.Random;

class CodecPartitaTest {
    @Test void roundTripConGiacenzeXPETimer() throws Exception {
        Partita p = Partita.nuova("Valerio", new Random(12));
        Missione m = p.getMissione();
        Ordine o = m.getOrdini().stream().filter(Ordine::isUrgente).findFirst().orElseThrow();
        m.getOperatore().muovi(Direzione.GIU, 2, 3);
        assertTrue(p.ritiraCollo(o.getSerialeRichiesto()).riuscita());
        m.getOperatore().muovi(Direzione.GIU, 8, 1);
        assertTrue(p.depositaCollo().riuscita());
        p.aggiorna(15);
        p.mettiInPausa();
        Partita copia = new CodecPartita().decodifica(new CodecPartita().codifica(p));
        assertEquals(p.getId(), copia.getId());
        assertEquals(p.getStato(), copia.getStato());
        assertEquals(15, copia.getMissione().getTempoTrascorso());
        assertEquals(1, copia.getMissione().getDeposito().getNumeroColli());
        assertEquals(o.getScadenza() - 15, copia.getMissione().getDeposito().getGiacenze().get(0).getTempoRimanenteSec());
        assertEquals(p.getXp(), copia.getXp());
        assertEquals(8, copia.getMissione().getOperatore().getX());
    }

    @Test void salvataggioMalformatoNonVieneAccettato() {
        assertThrows(java.io.IOException.class, () -> new CodecPartita().decodifica("versione=999"));
    }
}
