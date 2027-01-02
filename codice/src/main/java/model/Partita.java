package model;

import java.util.Objects;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.function.Supplier;

/** Partita locale: controlla lo stato della missione, la progressione e la pausa. */
public class Partita {
    public static final int SOGLIA_URGENTI_SCADUTI = 2;
    public static final int SOGLIA_ERRORI = 5;
    private final String id;
    private final String nome;
    private final Random random;
    private Missione missione;
    private StatoPartita stato;
    private final List<AscoltatoreStatoPartita> ascoltatori = new ArrayList<>();

    private Partita(String id, String nome, Missione missione, StatoPartita stato, Random random) {
        this.id = Objects.requireNonNull(id);
        this.nome = Objects.requireNonNull(nome);
        this.missione = Objects.requireNonNull(missione);
        this.stato = Objects.requireNonNull(stato);
        this.random = Objects.requireNonNull(random);
    }

    /** Crea una nuova partita con XP azzerati. */
    public static Partita nuova(String nome, Random random) {
        if (nome == null || nome.isBlank()) throw new IllegalArgumentException("Nome obbligatorio");
        return new Partita(UUID.randomUUID().toString(), nome.trim(), Missione.genera(1, 0, random),
                StatoPartita.IN_CORSO, random);
    }

    /** Ricostruisce una partita senza generare una nuova missione. */
    public static Partita ripristina(String id, String nome, Missione missione, StatoPartita stato) {
        if (id.isBlank() || nome.isBlank()) throw new IllegalArgumentException("Identificativo o nome mancante");
        Partita p = new Partita(id, nome, missione, stato, new Random());
        boolean conclusa = missione.isConclusa();
        if (p.verificaGameOver() != (stato == StatoPartita.GAME_OVER)
                || (stato != StatoPartita.GAME_OVER && conclusa != (stato == StatoPartita.MISSIONE_CONCLUSA))) {
            throw new IllegalArgumentException("Stato partita incoerente");
        }
        // Un salvataggio in corso si apre in pausa, evitando di perdere tempo durante il caricamento.
        if (p.stato == StatoPartita.IN_CORSO) p.mettiInPausa();
        return p;
    }

    /** Registra un osservatore: la partita non conosce la vista né il database. */
    public void aggiungiAscoltatore(AscoltatoreStatoPartita ascoltatore) {
        Objects.requireNonNull(ascoltatore);
        if (!ascoltatori.contains(ascoltatore)) ascoltatori.add(ascoltatore);
    }

    public void rimuoviAscoltatore(AscoltatoreStatoPartita ascoltatore) {
        ascoltatori.remove(ascoltatore);
    }

    private void cambiaStato(StatoPartita nuovo) {
        if (stato == nuovo) return;
        StatoPartita precedente = stato;
        stato = nuovo;
        for (AscoltatoreStatoPartita a : List.copyOf(ascoltatori)) {
            a.statoCambiato(this, precedente, nuovo);
        }
    }

    public void mettiInPausa() {
        if (stato == StatoPartita.IN_CORSO) cambiaStato(StatoPartita.IN_PAUSA);
    }
    public void riprendi() {
        if (stato == StatoPartita.IN_PAUSA) cambiaStato(StatoPartita.IN_CORSO);
    }

    /**
     * Aggiorna un secondo per volta, fermandosi nell'istante di fine missione
     * o Game Over (utile anche se il timer grafico arriva in ritardo).
     */
    public void aggiorna(int secondi) {
        if (secondi < 0) throw new IllegalArgumentException("Tempo negativo");
        for (int i = 0; i < secondi && stato == StatoPartita.IN_CORSO; i++) {
            missione.gestisciScadenze(1);
            verificaStato();
        }
    }

    private void verificaStato() {
        if (verificaGameOver()) cambiaStato(StatoPartita.GAME_OVER);
        else if (missione.isConclusa()) cambiaStato(StatoPartita.MISSIONE_CONCLUSA);
    }
    public boolean verificaGameOver() {
        return missione.getUrgentiScaduti() >= SOGLIA_URGENTI_SCADUTI
                || missione.getErrori() >= SOGLIA_ERRORI;
    }

    /** Nuovo turno solo dopo aver terminato quello attuale. */
    public boolean creaMissione() {
        if (stato != StatoPartita.MISSIONE_CONCLUSA) return false;
        missione = Missione.genera(missione.getNumero() + 1, getXp(), random);
        cambiaStato(StatoPartita.IN_CORSO);
        return true;
    }

    public boolean muovi(Direzione direzione) {
        return stato == StatoPartita.IN_CORSO && missione.muovi(direzione);
    }
    private RisultatoAzione esegui(Supplier<RisultatoAzione> comando) {
        if (stato != StatoPartita.IN_CORSO) return RisultatoAzione.errore("Riprendi la partita per giocare.");
        RisultatoAzione risultato = comando.get();
        verificaStato();
        return risultato;
    }
    public RisultatoAzione ritiraCollo(String seriale) { return esegui(() -> missione.ritiraCollo(seriale)); }
    public RisultatoAzione depositaCollo() { return esegui(missione::depositaCollo); }
    public RisultatoAzione prelevaCollo(String seriale) { return esegui(() -> missione.prelevaCollo(seriale)); }
    public RisultatoAzione sparaCollo() { return esegui(missione::sparaCollo); }
    public RisultatoAzione consegnaCollo() { return esegui(missione::consegnaCollo); }

    public String getId() { return id; }
    public String getNome() { return nome; }
    public int getXp() { return missione.getOperatore().getXpTotali(); }
    public int getLivello() { return 1 + getXp() / 200; }
    public Missione getMissione() { return missione; }
    public StatoPartita getStato() { return stato; }
}
