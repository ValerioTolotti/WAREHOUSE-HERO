package persistence;

import model.*;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Codifica esplicita e versionata dello stato di gioco.
 * Non utilizza la deserializzazione di oggetti Java; il database contiene solo testo e numeri.
 */
public final class CodecPartita {
    private static final String VERSIONE = "1";

    public String codifica(Partita p) throws IOException {
        Properties dati = new Properties();
        Missione m = p.getMissione();
        Operatore o = m.getOperatore();
        put(dati, "versione", VERSIONE);
        put(dati, "id", p.getId());
        put(dati, "nome", p.getNome());
        put(dati, "stato", p.getStato().name());
        put(dati, "numero", m.getNumero());
        put(dati, "tempo", m.getTempoTrascorso());
        put(dati, "errori", m.getErrori());
        put(dati, "xpInizio", m.getXpInizio());
        put(dati, "xp", p.getXp());
        put(dati, "x", o.getX());
        put(dati, "y", o.getY());
        put(dati, "direzione", o.getDirezione().name());
        put(dati, "ordini.n", m.getOrdini().size());
        for (int i = 0; i < m.getOrdini().size(); i++) {
            Ordine ordine = m.getOrdini().get(i);
            String k = "ordine." + i + ".";
            put(dati, k + "id", ordine.getIdOrdine());
            put(dati, k + "marca", ordine.getMarcaRichiesta());
            put(dati, k + "seriale", ordine.getSerialeRichiesto());
            put(dati, k + "camion", ordine.getIdCamion());
            put(dati, k + "xp", ordine.getRicompensaXp());
            put(dati, k + "urgente", ordine.isUrgente());
            put(dati, k + "scadenza", ordine.getScadenza());
            put(dati, k + "stato", ordine.getStato().name());
        }
        scriviColli(dati, "deposito", m.getDeposito().getGiacenze());
        scriviColli(dati, "operatore", o.getColloTrasportato().stream().toList());
        for (Camion camion : m.getCamion()) scriviColli(dati, camion.getId(), camion.getColli());
        StringWriter out = new StringWriter();
        dati.store(out, "Warehouse Hero - stato partita");
        return out.toString();
    }

    private void scriviColli(Properties dati, String luogo, List<Collo> colli) {
        put(dati, luogo + ".n", colli.size());
        for (int i = 0; i < colli.size(); i++) {
            Collo c = colli.get(i);
            String k = luogo + "." + i + ".";
            put(dati, k + "seriale", c.getCodiceSeriale());
            put(dati, k + "marca", c.getMarca());
            put(dati, k + "urgente", c.isUrgente());
            put(dati, k + "tempo", c.getTempoRimanenteSec());
            put(dati, k + "scannerizzato", c.isScannerizzato());
        }
    }

    public Partita decodifica(String testo) throws IOException {
        try {
            Properties dati = new Properties();
            dati.load(new StringReader(testo));
            if (!VERSIONE.equals(get(dati, "versione"))) throw new IOException("Versione salvataggio incompatibile");
            int tempo = intero(dati, "tempo");
            List<Ordine> ordini = new ArrayList<>();
            Map<String, Ordine> perSeriale = new HashMap<>();
            for (int i = 0; i < quantita(dati, "ordini"); i++) {
                String k = "ordine." + i + ".";
                Ordine o = new Ordine(get(dati, k + "id"), get(dati, k + "marca"), get(dati, k + "seriale"),
                        intero(dati, k + "xp"), get(dati, k + "camion"), bool(dati, k + "urgente"), intero(dati, k + "scadenza"));
                if (!Set.of("P1", "P2").contains(o.getIdCamion())
                        || perSeriale.put(chiave(o.getSerialeRichiesto()), o) != null)
                    throw new IOException("Ordine duplicato o destinazione invalida");
                StatoOrdine stato = StatoOrdine.valueOf(get(dati, k + "stato"));
                if (stato == StatoOrdine.COMPLETATO) o.segnaCompletato();
                if (stato == StatoOrdine.SCADUTO) {
                    if (!o.isUrgente() || o.getScadenza() > tempo) throw new IOException("Scadenza incoerente");
                    o.segnaScaduto();
                }
                if (o.isAttivo() && o.isScaduto(tempo)) throw new IOException("Ordine attivo già scaduto");
                ordini.add(o);
            }
            Operatore op = new Operatore(intero(dati, "x"), intero(dati, "y"));
            op.muovi(Direzione.valueOf(get(dati, "direzione")), op.getX(), op.getY());
            op.aggiungiXp(intero(dati, "xp"));
            Set<String> presenti = new HashSet<>();
            List<Collo> trasportati = leggiColli(dati, "operatore", perSeriale, presenti, tempo);
            if (trasportati.size() > 1) throw new IOException("Operatore oltre capacità");
            if (!trasportati.isEmpty()) op.raccogliCollo(trasportati.get(0));
            FermoDeposito deposito = new FermoDeposito(Missione.CAPACITA_DEPOSITO);
            for (Collo c : leggiColli(dati, "deposito", perSeriale, presenti, tempo)) {
                if (!deposito.deposita(c)) throw new IOException("Deposito non valido");
            }
            List<Camion> camion = new MappaMagazzino().creaCamion();
            for (Camion c : camion) {
                for (Collo collo : leggiColli(dati, c.getId(), perSeriale, presenti, tempo)) {
                    if (!c.riceviCollo(collo)) throw new IOException("Camion non valido");
                }
            }
            for (Ordine o : ordini) {
                boolean atteso = o.getStato() != StatoOrdine.SCADUTO;
                if (presenti.contains(chiave(o.getSerialeRichiesto())) != atteso)
                    throw new IOException("Collo mancante o scaduto ancora presente");
            }
            Missione m = Missione.ripristina(intero(dati, "numero"), op, deposito, camion, ordini,
                    intero(dati, "xpInizio"), intero(dati, "errori"), tempo);
            return Partita.ripristina(get(dati, "id"), get(dati, "nome"), m,
                    StatoPartita.valueOf(get(dati, "stato")));
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IOException("Salvataggio non valido", e);
        }
    }

    private List<Collo> leggiColli(Properties dati, String luogo, Map<String, Ordine> ordini,
                                   Set<String> presenti, int tempo) throws IOException {
        List<Collo> colli = new ArrayList<>();
        for (int i = 0; i < quantita(dati, luogo); i++) {
            String k = luogo + "." + i + ".";
            Collo c = new Collo(get(dati, k + "seriale"), get(dati, k + "marca"),
                    bool(dati, k + "urgente"), intero(dati, k + "tempo"));
            if (bool(dati, k + "scannerizzato")) c.scannerizza();
            Ordine o = ordini.get(chiave(c.getCodiceSeriale()));
            if (o == null || !o.verificaCorrispondenza(c) || c.isUrgente() != o.isUrgente()
                    || !presenti.add(chiave(c.getCodiceSeriale()))) throw new IOException("Collo incoerente o duplicato");
            if (o.isCompletato() ? !luogo.equals(o.getIdCamion()) :
                    (!o.isAttivo() || luogo.startsWith("P"))) throw new IOException("Posizione collo incoerente");
            if (o.isAttivo() && c.isUrgente() && c.getTempoRimanenteSec() != o.getScadenza() - tempo)
                throw new IOException("Timer collo incoerente");
            colli.add(c);
        }
        return colli;
    }

    private static String chiave(String s) { return s.toLowerCase(Locale.ROOT); }
    private static void put(Properties d, String k, Object v) { d.setProperty(k, String.valueOf(v)); }
    private static String get(Properties d, String k) throws IOException {
        String valore = d.getProperty(k);
        if (valore == null) throw new IOException("Dato mancante: " + k);
        return valore;
    }
    private static int intero(Properties d, String k) throws IOException {
        int valore = Integer.parseInt(get(d, k));
        if (valore < 0) throw new IOException("Dato negativo: " + k);
        return valore;
    }
    private static int quantita(Properties d, String k) throws IOException {
        int n = intero(d, k + ".n");
        if (n > 100) throw new IOException("Numero di elementi non valido");
        return n;
    }
    private static boolean bool(Properties d, String k) throws IOException {
        String v = get(d, k);
        if (!v.equals("true") && !v.equals("false")) throw new IOException("Booleano non valido");
        return Boolean.parseBoolean(v);
    }
}
