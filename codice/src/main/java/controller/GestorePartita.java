package controller;

import model.*;
import persistence.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/** Controller MVC: coordina ciclo di gioco, salvataggi e classifica. */
public class GestorePartita {
    private final GestoreSalvataggi salvataggi;
    private final ClassificaXP classifica;
    private Partita partita;
    private boolean salvataggioAutomaticoDaFare;
    private final AscoltatoreStatoPartita ascoltatore = this::statoCambiato;

    public GestorePartita(GestoreSalvataggi salvataggi) {
        this.salvataggi = Objects.requireNonNull(salvataggi);
        classifica = new ClassificaXP(salvataggi);
    }

    public Partita avviaNuovaPartita(String nome) {
        registraPartita(Partita.nuova(nome, new Random()));
        return partita;
    }

    public Partita caricaPartita(String id) throws SQLException, IOException {
        registraPartita(salvataggi.carica(id).orElseThrow(() -> new IOException("Partita non trovata.")));
        return partita;
    }

    public Partita getPartita() { return partita; }
    public List<VoceSalvataggio> elencoPartite() throws SQLException { return salvataggi.elenco(); }
    public List<VoceSalvataggio> consultaClassifica() throws SQLException { return classifica.consulta(); }

    public void salvaProgressi() throws SQLException, IOException {
        if (partita == null) throw new IllegalStateException("Nessuna partita attiva");
        salvataggi.salva(partita);
        salvataggioAutomaticoDaFare = false;
    }

    /** Collega l'osservatore alla nuova partita, staccandolo dalla precedente. */
    private void registraPartita(Partita nuova) {
        if (partita != null) partita.rimuoviAscoltatore(ascoltatore);
        partita = nuova;
        partita.aggiungiAscoltatore(ascoltatore);
        salvataggioAutomaticoDaFare = false;
    }

    private void statoCambiato(Partita sorgente, StatoPartita prima, StatoPartita dopo) {
        if (sorgente == partita && prima == StatoPartita.IN_CORSO
                && (dopo == StatoPartita.MISSIONE_CONCLUSA || dopo == StatoPartita.GAME_OVER)) {
            salvataggioAutomaticoDaFare = true;
        } else if (sorgente == partita && prima == StatoPartita.MISSIONE_CONCLUSA) {
            // Nuovo turno: non deve ereditare una richiesta rimasta in sospeso.
            salvataggioAutomaticoDaFare = false;
        }
    }

    public boolean deveSalvareAutomaticamente() { return salvataggioAutomaticoDaFare; }

    public void aggiorna(int secondi) {
        if (partita != null) partita.aggiorna(secondi);
    }

    public ReportMissione visualizzaReport() {
        if (partita == null) throw new IllegalStateException("Nessuna partita attiva");
        return partita.getMissione().generaReport();
    }
}
