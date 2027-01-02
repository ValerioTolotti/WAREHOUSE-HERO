package controller;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import model.*;
import persistence.GestoreSalvataggi;

class GestorePartitaTest {
    @TempDir Path temp;
    private GestorePartita gestore;

    @BeforeEach void prepara() throws Exception {
        gestore = new GestorePartita(new GestoreSalvataggi(temp.resolve("controller.db")));
    }

    private void completaMissione(Partita p) {
        Missione m = p.getMissione();
        for (Ordine o : m.getOrdini()) {
            m.getOperatore().muovi(Direzione.GIU, 2, 3);
            assertTrue(p.ritiraCollo(o.getSerialeRichiesto()).riuscita());
            m.getOperatore().muovi(Direzione.GIU, 14, o.getIdCamion().equals("P1") ? 3 : 7);
            assertTrue(p.consegnaCollo().riuscita());
        }
    }

    @Test void ultimaConsegnaRichiedeSalvataggioAutomatico() throws Exception {
        Partita p = gestore.avviaNuovaPartita("Test");
        completaMissione(p);
        assertEquals(StatoPartita.MISSIONE_CONCLUSA, p.getStato());
        assertTrue(gestore.deveSalvareAutomaticamente());
        gestore.salvaProgressi();
        assertFalse(gestore.deveSalvareAutomaticamente());
        assertEquals(p.getXp(), gestore.caricaPartita(p.getId()).getXp());
    }

    @Test void gameOverDaTimerRichiedeSalvataggioAutomatico() {
        Partita p = gestore.avviaNuovaPartita("Test");
        gestore.aggiorna(500);
        assertEquals(StatoPartita.GAME_OVER, p.getStato());
        assertTrue(gestore.deveSalvareAutomaticamente());
    }

    @Test void nuovaMissioneNonEreditaLaRichiestaDiSalvataggio() {
        Partita p = gestore.avviaNuovaPartita("Test");
        completaMissione(p);
        assertTrue(p.creaMissione());
        assertFalse(gestore.deveSalvareAutomaticamente());
    }

    @Test void partitaPrecedenteNonInfluenzaQuellaAttiva() {
        Partita vecchia = gestore.avviaNuovaPartita("Prima");
        gestore.avviaNuovaPartita("Seconda");
        completaMissione(vecchia);
        assertFalse(gestore.deveSalvareAutomaticamente());
    }

    @Test void senzaPartitaAttivaReportESalvataggioSonoRifiutati() {
        assertThrows(IllegalStateException.class, () -> gestore.visualizzaReport());
        assertThrows(IllegalStateException.class, () -> gestore.salvaProgressi());
    }
}
