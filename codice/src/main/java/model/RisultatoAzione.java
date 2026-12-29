package model;

/** Esito di un comando di gioco e messaggio per la vista. */
public record RisultatoAzione(boolean riuscita, String messaggio) {
    public static RisultatoAzione ok(String messaggio) { return new RisultatoAzione(true, messaggio); }
    public static RisultatoAzione errore(String messaggio) { return new RisultatoAzione(false, messaggio); }
}
