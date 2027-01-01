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

    public GestorePartita(GestoreSalvataggi salvataggi) {
        this.salvataggi = Objects.requireNonNull(salvataggi);
        classifica = new ClassificaXP(salvataggi);
    }

    public Partita avviaNuovaPartita(String nome) {
        this.partita = Partita.nuova(nome, new Random());
        salvataggioAutomaticoDaFare = false;
        return partita;
    }

    public Partita caricaPartita(String id) throws SQLException, IOException {
        this.partita = salvataggi.carica(id).orElseThrow(() -> new IOException("Partita non trovata."));
        salvataggioAutomaticoDaFare = false;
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

    /** Segnala al controller il nuovo stato per salvare automaticamente. */
    public void controllaFineMissione(StatoPartita prima) {
        if (prima == StatoPartita.IN_CORSO && (partita.getStato() == StatoPartita.MISSIONE_CONCLUSA
                || partita.getStato() == StatoPartita.GAME_OVER)) salvataggioAutomaticoDaFare = true;
    }

    public boolean deveSalvareAutomaticamente() { return salvataggioAutomaticoDaFare; }

    public void aggiorna(int secondi) {
        if (partita == null) return;
        StatoPartita prima = partita.getStato();
        partita.aggiorna(secondi);
        controllaFineMissione(prima);
    }

    public ReportMissione visualizzaReport() { return partita.getMissione().generaReport(); }
}
