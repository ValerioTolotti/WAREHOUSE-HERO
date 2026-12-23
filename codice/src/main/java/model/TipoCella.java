package model;

/** Tipi di celle della griglia, con indicazione della percorribilità. */
public enum TipoCella {
    PAVIMENTO(true), MURO(false), SCAFFALE(false), CAMION(false),
    PORTA_ARRIVO(true), PORTA_PARTENZA(true), DEPOSITO(true), SCANNER(true);

    private final boolean percorribile;
    TipoCella(boolean percorribile) { this.percorribile = percorribile; }
    public boolean isPercorribile() { return percorribile; }
}
