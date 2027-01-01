package persistence;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import model.*;
import java.nio.file.Path;
import java.util.Random;

class GestoreSalvataggiTest {
    @TempDir Path temp;

    @Test void inserimentoAggiornamentoCaricamentoEClassifica() throws Exception {
        GestoreSalvataggi db = new GestoreSalvataggi(temp.resolve("test.db"));
        Partita p1 = Partita.nuova("Anna", new Random(1));
        Partita p2 = Partita.nuova("Luca", new Random(2));
        db.salva(p1);
        db.salva(p2);
        Ordine o = p2.getMissione().getOrdini().get(0);
        Operatore op = p2.getMissione().getOperatore();
        op.muovi(Direzione.GIU, 2, 3);
        assertTrue(p2.ritiraCollo(o.getSerialeRichiesto()).riuscita());
        op.muovi(Direzione.GIU, 14, o.getIdCamion().equals("P1") ? 3 : 7);
        assertTrue(p2.consegnaCollo().riuscita());
        db.salva(p2);
        assertEquals(2, db.elenco().size());
        assertEquals(p2.getId(), db.classifica().get(0).id());
        Partita ricostruita = db.carica(p2.getId()).orElseThrow();
        assertEquals(p2.getXp(), ricostruita.getXp());
        assertEquals(1, ricostruita.getMissione().getConsegneCorrette());
        assertEquals(StatoPartita.IN_PAUSA, ricostruita.getStato());
        assertTrue(db.carica("inesistente").isEmpty());
    }
}
