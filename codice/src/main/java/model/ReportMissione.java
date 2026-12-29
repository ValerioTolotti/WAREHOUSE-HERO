package model;

/** Riepilogo immutabile delle statistiche del turno. */
public record ReportMissione(int numeroMissione, int consegneCorrette, int errori,
                             int urgentiScaduti, int tempoSecondi, int xpOttenuti, int xpTotali) { }
