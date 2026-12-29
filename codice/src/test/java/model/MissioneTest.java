package model;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Random;
import org.junit.jupiter.api.Test;

class MissioneTest {
    private Missione missione() { return Missione.genera(1, 20, new Random(42)); }
    private void vai(Missione m, int x, int y) {
        // Posizione impostata direttamente per isolare le regole logistiche.
        m.getOperatore().muovi(Direzione.GIU, x, y);
    }

    @Test void trasferimentiNonDuplicanoColli() {
        Missione m = missione();
        String seriale = m.getOrdini().get(0).getSerialeRichiesto();
        assertFalse(m.ritiraCollo(seriale).riuscita());
        vai(m, 2, 3);
        assertTrue(m.ritiraCollo(seriale).riuscita());
        assertFalse(m.ritiraCollo(m.getOrdini().get(1).getSerialeRichiesto()).riuscita());
        assertEquals(3, m.getColliInArrivo().size());
        vai(m, 8, 1);
        assertTrue(m.depositaCollo().riuscita());
        assertFalse(m.getOperatore().staTrasportandoCollo());
        assertEquals(1, m.getDeposito().getNumeroColli());
        assertTrue(m.prelevaCollo(seriale).riuscita());
        assertEquals(0, m.getDeposito().getNumeroColli());
        vai(m, 8, 9);
        assertTrue(m.sparaCollo().riuscita());
        assertTrue(m.getOperatore().getColloTrasportato().orElseThrow().isScannerizzato());
    }

    @Test void consegnaVerificaDestinazioneEPremiaUnaSolaVolta() {
        Missione m = missione();
        Ordine o = m.getOrdini().get(0);
        vai(m, 2, 3);
        assertTrue(m.ritiraCollo(o.getSerialeRichiesto()).riuscita());
        vai(m, 14, o.getIdCamion().equals("P1") ? 7 : 3);
        assertFalse(m.consegnaCollo().riuscita());
        assertEquals(10, m.getOperatore().getXpTotali());
        assertTrue(m.getOperatore().staTrasportandoCollo());
        vai(m, 14, o.getIdCamion().equals("P1") ? 3 : 7);
        assertTrue(m.consegnaCollo().riuscita());
        assertTrue(o.isCompletato());
        assertFalse(m.consegnaCollo().riuscita());
        assertEquals(10 + o.getRicompensaXp(), m.getOperatore().getXpTotali());
        assertEquals(1, m.getConsegneCorrette());
        assertEquals(1, m.getErrori());
    }
}
