package model;

import java.util.Objects;

/** Richiesta di spedizione verso uno specifico camion in partenza. */
public class Ordine {
    private final String idOrdine, marcaRichiesta, serialeRichiesto, idCamion;
    private final int ricompensaXp, scadenza;
    private final boolean urgente;
    private StatoOrdine stato = StatoOrdine.ATTIVO;

    public Ordine(String idOrdine, String marcaRichiesta, String serialeRichiesto, int ricompensaXp) {
        this(idOrdine, marcaRichiesta, serialeRichiesto, ricompensaXp, "P1", false, 0);
    }

    public Ordine(String idOrdine, String marcaRichiesta, String serialeRichiesto,
                  int ricompensaXp, String idCamion, boolean urgente, int scadenza) {
        this.idOrdine = Objects.requireNonNull(idOrdine);
        this.marcaRichiesta = Objects.requireNonNull(marcaRichiesta);
        this.serialeRichiesto = Objects.requireNonNull(serialeRichiesto);
        this.ricompensaXp = Math.max(0, ricompensaXp);
        this.idCamion = Objects.requireNonNull(idCamion);
        this.urgente = urgente;
        this.scadenza = urgente ? Math.max(0, scadenza) : 0;
    }

    /** Confronta seriale e marca, indipendentemente da maiuscole e minuscole. */
    public boolean verificaCorrispondenza(Collo collo) {
        return collo != null && marcaRichiesta.equalsIgnoreCase(collo.getMarca())
                && serialeRichiesto.equalsIgnoreCase(collo.getCodiceSeriale());
    }
    public boolean isScaduto(long istante) {
        return stato == StatoOrdine.SCADUTO
                || (stato == StatoOrdine.ATTIVO && urgente && istante >= scadenza);
    }
    public String getIdOrdine() { return idOrdine; }
    public String getMarcaRichiesta() { return marcaRichiesta; }
    public String getSerialeRichiesto() { return serialeRichiesto; }
    public int getRicompensaXp() { return ricompensaXp; }
    public String getIdCamion() { return idCamion; }
    public boolean isUrgente() { return urgente; }
    public int getScadenza() { return scadenza; }
    public StatoOrdine getStato() { return stato; }
    public boolean isCompletato() { return stato == StatoOrdine.COMPLETATO; }
    public boolean isAttivo() { return stato == StatoOrdine.ATTIVO; }
    public void segnaCompletato() { if (isAttivo()) stato = StatoOrdine.COMPLETATO; }
    public void segnaScaduto() { if (isAttivo()) stato = StatoOrdine.SCADUTO; }
}
