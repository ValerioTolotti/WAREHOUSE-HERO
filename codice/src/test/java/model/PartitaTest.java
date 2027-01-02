package model;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import java.util.Random;

class PartitaTest {
    @Test void timerSiFermaInPausa() {
        Partita p = Partita.nuova("Test", new Random(2));
        p.aggiorna(10);
        p.mettiInPausa();
        p.aggiorna(120);
        assertEquals(10, p.getMissione().getTempoTrascorso());
        assertFalse(p.muovi(Direzione.SU));
        p.riprendi();
        p.aggiorna(10);
        assertEquals(20, p.getMissione().getTempoTrascorso());
    }

    @Test void urgenteScadutoRimossoUnaVoltaEGameOver() {
        Partita p = Partita.nuova("Test", new Random(2));
        Missione m = p.getMissione();
        Ordine o = m.getOrdini().stream().filter(Ordine::isUrgente).findFirst().orElseThrow();
        m.getOperatore().muovi(Direzione.GIU, 2, 3);
        assertTrue(p.ritiraCollo(o.getSerialeRichiesto()).riuscita());
        p.aggiorna(o.getScadenza());
        assertFalse(m.getOperatore().staTrasportandoCollo());
        assertEquals(1, m.getUrgentiScaduti());
        p.aggiorna(500);
        assertEquals(StatoPartita.GAME_OVER, p.getStato());
        assertEquals(2, m.getUrgentiScaduti());
        int t = m.getTempoTrascorso();
        p.aggiorna(1);
        assertEquals(t, m.getTempoTrascorso());
    }

    @Test void fineMissioneReportEProgressione() {
        Partita p = Partita.nuova("Test", new Random(4));
        Missione m = p.getMissione();
        for (Ordine o : m.getOrdini()) {
            m.getOperatore().muovi(Direzione.GIU, 2, 3);
            assertTrue(p.ritiraCollo(o.getSerialeRichiesto()).riuscita());
            m.getOperatore().muovi(Direzione.GIU, 14, o.getIdCamion().equals("P1") ? 3 : 7);
            assertTrue(p.consegnaCollo().riuscita());
        }
        assertEquals(StatoPartita.MISSIONE_CONCLUSA, p.getStato());
        assertEquals(4, m.generaReport().consegneCorrette());
        int xp = p.getXp();
        assertTrue(p.creaMissione());
        assertEquals(2, p.getMissione().getNumero());
        assertEquals(xp, p.getXp());
        assertEquals(0, p.getMissione().getConsegneCorrette());
    }
    @Test void erroreRipetutoCausaGameOverEColloRimaneInMano() {
        Partita p = Partita.nuova("Test", new Random(4));
        Missione m = p.getMissione();
        Ordine o = m.getOrdini().get(0);
        m.getOperatore().muovi(Direzione.GIU, 2, 3);
        assertTrue(p.ritiraCollo(o.getSerialeRichiesto()).riuscita());
        m.getOperatore().muovi(Direzione.GIU, 14, o.getIdCamion().equals("P1") ? 7 : 3);
        for (int i=0;i<5;i++) assertFalse(p.consegnaCollo().riuscita());
        assertEquals(StatoPartita.GAME_OVER,p.getStato());
        assertTrue(m.getOperatore().staTrasportandoCollo());
        assertFalse(p.consegnaCollo().riuscita());
        assertEquals(5,m.getErrori());
        assertEquals(0,p.getXp());
    }

    @Test void scadenzaRimuoveGiacenzaEMantieneColliNormali() {
        Partita p = Partita.nuova("Test",new Random(7));
        Missione m = p.getMissione();
        Ordine o = m.getOrdini().stream().filter(Ordine::isUrgente).findFirst().orElseThrow();
        m.getOperatore().muovi(Direzione.GIU,2,3);
        assertTrue(p.ritiraCollo(o.getSerialeRichiesto()).riuscita());
        m.getOperatore().muovi(Direzione.GIU,8,1);
        assertTrue(p.depositaCollo().riuscita());
        p.aggiorna(o.getScadenza());
        assertEquals(0,m.getDeposito().getNumeroColli());
        assertEquals(StatoOrdine.SCADUTO,o.getStato());
        assertEquals(2,m.getColliInArrivo().stream().filter(c -> !c.isUrgente()).count());
    }
}
