package model;

/** Observer: riceve notifiche solo quando cambia lo stato della partita. */
@FunctionalInterface
public interface AscoltatoreStatoPartita {
    void statoCambiato(Partita partita, StatoPartita precedente, StatoPartita nuovo);
}
