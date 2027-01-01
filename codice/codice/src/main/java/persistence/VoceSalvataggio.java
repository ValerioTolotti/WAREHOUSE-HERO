package persistence;

import model.StatoPartita;

/** Informazioni della partita consultabili senza caricare l'intero magazzino. */
public record VoceSalvataggio(String id, String nome, int xp, int livello, int missione,
                              StatoPartita stato, String aggiornato) {
    @Override public String toString() {
        return nome + " | Missione " + missione + " | " + xp + " XP | " + stato;
    }
}
