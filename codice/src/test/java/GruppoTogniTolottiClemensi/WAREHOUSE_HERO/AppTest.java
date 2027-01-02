package GruppoTogniTolottiClemensi.WAREHOUSE_HERO;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import model.*;
import persistence.GestoreSalvataggi;
import controller.GestorePartita;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

/** Test di integrazione: usa i normali comandi del giocatore lungo percorsi validi. */
class AppTest {
    @TempDir Path temp;

    @Test void turnoCompletoConMovimentoRealePersistenzaEProgressione() throws Exception {
        GestoreSalvataggi db = new GestoreSalvataggi(temp.resolve("integration.db"));
        Partita p = Partita.nuova("Operatore", new Random(11));
        Missione m = p.getMissione();
        boolean primo = true;
        for (Ordine ordine : m.getOrdini()) {
            raggiungi(p, 2, 3);
            assertTrue(p.ritiraCollo(ordine.getSerialeRichiesto()).riuscita());
            if (primo) {
                raggiungi(p, 8, 9);
                assertTrue(p.sparaCollo().riuscita());
                raggiungi(p, 8, 1);
                assertTrue(p.depositaCollo().riuscita());
                assertTrue(p.prelevaCollo(ordine.getSerialeRichiesto()).riuscita());
                primo = false;
            }
            raggiungi(p, 14, ordine.getIdCamion().equals("P1") ? 3 : 7);
            assertTrue(p.consegnaCollo().riuscita());
        }
        assertEquals(StatoPartita.MISSIONE_CONCLUSA, p.getStato());
        assertEquals(m.getOrdini().size(), m.getConsegneCorrette());
        assertEquals(0, m.getColliInArrivo().size());
        int xp = p.getXp();
        db.salva(p);
        Partita caricata = db.carica(p.getId()).orElseThrow();
        assertEquals(StatoPartita.MISSIONE_CONCLUSA, caricata.getStato());
        assertEquals(xp, caricata.getXp());
        assertTrue(caricata.creaMissione());
        assertEquals(2, caricata.getMissione().getNumero());
        assertTrue(caricata.getMissione().getOrdini().size() > m.getOrdini().size());
    }

    @Test void controllerSegnalaSalvataggioAutomaticoDopoGameOver() throws Exception {
        GestoreSalvataggi db = new GestoreSalvataggi(temp.resolve("controller.db"));
        GestorePartita g = new GestorePartita(db);
        Partita p = g.avviaNuovaPartita("Test");
        g.aggiorna(500);
        assertEquals(StatoPartita.GAME_OVER, p.getStato());
        assertTrue(g.deveSalvareAutomaticamente());
        g.salvaProgressi();
        assertFalse(g.deveSalvareAutomaticamente());
        assertEquals(StatoPartita.GAME_OVER,g.caricaPartita(p.getId()).getStato());
        assertEquals(2,g.visualizzaReport().urgentiScaduti());
    }

    /** BFS: costruisce un percorso sulla griglia senza teletrasportare l'operatore. */
    private void raggiungi(Partita p, int tx, int ty) {
        MappaMagazzino m = p.getMissione().getMappa();
        Operatore o = p.getMissione().getOperatore();
        int sx = o.getX(), sy = o.getY();
        Direzione[][] precedente = new Direzione[MappaMagazzino.ALTEZZA][MappaMagazzino.LARGHEZZA];
        boolean[][] visitato = new boolean[MappaMagazzino.ALTEZZA][MappaMagazzino.LARGHEZZA];
        Deque<int[]> coda = new ArrayDeque<>();
        coda.add(new int[]{sx,sy});
        visitato[sy][sx] = true;
        while (!coda.isEmpty() && !visitato[ty][tx]) {
            int[] coord = coda.removeFirst();
            for (Direzione d : Direzione.values()) {
                int x = coord[0]+d.getDx(), y = coord[1]+d.getDy();
                if (m.getCella(x,y).isPercorribile() && !visitato[y][x]) {
                    visitato[y][x] = true;
                    precedente[y][x] = d;
                    coda.add(new int[]{x,y});
                }
            }
        }
        assertTrue(visitato[ty][tx], "Zona irraggiungibile");
        Deque<Direzione> percorso = new ArrayDeque<>();
        int x=tx,y=ty;
        while (x!=sx || y!=sy) {
            Direzione d = precedente[y][x];
            percorso.addFirst(d);
            x-=d.getDx(); y-=d.getDy();
        }
        for (Direzione d : percorso) assertTrue(p.muovi(d));
        assertEquals(tx,o.getX());
        assertEquals(ty,o.getY());
    }
}
