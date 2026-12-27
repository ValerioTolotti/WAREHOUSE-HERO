package model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

/** Coordina la logistica del turno: ciascun collo ha un unico contenitore. */
public class Missione {
    private static final String[] MARCHE = {"Kinder", "Samsung", "Dyson", "Mondadori", "Nike"};
    public static final int CAPACITA_DEPOSITO = 20;
    public static final int PENALITA_ERRORE = 10;
    private final int numero;
    private final MappaMagazzino mappa = new MappaMagazzino();
    private final Operatore operatore;
    private final FermoDeposito deposito;
    private final List<Camion> camion;
    private final List<Ordine> ordini;
    private final int xpInizio;
    private int errori;

    private Missione(int numero, Operatore operatore, FermoDeposito deposito, List<Camion> camion,
                     List<Ordine> ordini, int xpInizio, int errori) {
        this.numero = numero;
        this.operatore = Objects.requireNonNull(operatore);
        this.deposito = Objects.requireNonNull(deposito);
        this.camion = List.copyOf(camion);
        this.ordini = List.copyOf(ordini);
        this.xpInizio = xpInizio;
        this.errori = errori;
    }

    /** Genera colli con seriali univoci e ordini corrispondenti. */
    public static Missione genera(int numero, int xp, Random random) {
        if (numero < 1 || xp < 0) throw new IllegalArgumentException("Dati missione non validi");
        List<Camion> camion = new MappaMagazzino().creaCamion();
        Operatore op = new Operatore(MappaMagazzino.START_X, MappaMagazzino.START_Y);
        op.aggiungiXp(xp);
        List<Ordine> ordini = new ArrayList<>();
        int quantita = 4 + Math.min(numero - 1, 4);
        for (int i = 1; i <= quantita; i++) {
            String seriale = String.format("M%03d-%02d", numero, i);
            String marca = MARCHE[random.nextInt(MARCHE.length)];
            String destinazione = random.nextBoolean() ? "P1" : "P2";
            camion.get(0).riceviCollo(new Collo(seriale, marca));
            ordini.add(new Ordine("O-" + seriale, marca, seriale, 40, destinazione, false, 0));
        }
        return new Missione(numero, op, new FermoDeposito(CAPACITA_DEPOSITO), camion, ordini, xp, 0);
    }

    public boolean muovi(Direzione direzione) { return !isConclusa() && mappa.muovi(operatore, direzione); }

    /** Ritira da un camion in arrivo, solo a mani libere e dalla porta. */
    public RisultatoAzione ritiraCollo(String seriale) {
        if (isConclusa()) return RisultatoAzione.errore("Missione terminata.");
        Optional<Camion> origine = camionAllaPorta(TipoCamion.ARRIVO);
        if (origine.isEmpty()) return RisultatoAzione.errore("Raggiungi la porta A1.");
        if (operatore.staTrasportandoCollo()) return RisultatoAzione.errore("Stai già trasportando un collo.");
        Optional<Collo> collo = origine.get().rilasciaCollo(seriale);
        if (collo.isEmpty()) return RisultatoAzione.errore("Collo non disponibile.");
        operatore.raccogliCollo(collo.get());
        return RisultatoAzione.ok("Ritirato " + collo.get());
    }

    /** Trasferisce il collo al deposito soltanto se l'inserimento riesce. */
    public RisultatoAzione depositaCollo() {
        if (isConclusa()) return RisultatoAzione.errore("Missione terminata.");
        if (cellaOperatore() != TipoCella.DEPOSITO) return RisultatoAzione.errore("Raggiungi il Fermo Deposito.");
        Optional<Collo> collo = operatore.getColloTrasportato();
        if (collo.isEmpty()) return RisultatoAzione.errore("Non stai trasportando un collo.");
        if (!deposito.deposita(collo.get())) return RisultatoAzione.errore("Deposito pieno o collo duplicato.");
        operatore.rilasciaCollo();
        return RisultatoAzione.ok("Collo depositato.");
    }

    public RisultatoAzione prelevaCollo(String seriale) {
        if (isConclusa()) return RisultatoAzione.errore("Missione terminata.");
        if (cellaOperatore() != TipoCella.DEPOSITO) return RisultatoAzione.errore("Raggiungi il Fermo Deposito.");
        if (operatore.staTrasportandoCollo()) return RisultatoAzione.errore("Stai già trasportando un collo.");
        Optional<Collo> collo = deposito.prelevaPerSeriale(seriale);
        if (collo.isEmpty()) return RisultatoAzione.errore("Nessuna giacenza per questo seriale.");
        operatore.raccogliCollo(collo.get());
        return RisultatoAzione.ok("Prelevato " + collo.get());
    }

    /** Legge il codice a barre nell'area scanner, senza spostare il collo. */
    public RisultatoAzione sparaCollo() {
        if (isConclusa()) return RisultatoAzione.errore("Missione terminata.");
        if (cellaOperatore() != TipoCella.SCANNER) return RisultatoAzione.errore("Raggiungi lo scanner.");
        Optional<Collo> collo = operatore.getColloTrasportato();
        if (collo.isEmpty()) return RisultatoAzione.errore("Nessun collo da scannerizzare.");
        collo.get().scannerizza();
        return RisultatoAzione.ok("Codice letto: " + collo.get().getCodiceSeriale());
    }

    /** Valida sia il collo, sia il camion associato all'ordine. */
    public RisultatoAzione consegnaCollo() {
        if (isConclusa()) return RisultatoAzione.errore("Missione terminata.");
        Optional<Camion> destinazione = camionAllaPorta(TipoCamion.PARTENZA);
        if (destinazione.isEmpty()) return RisultatoAzione.errore("Raggiungi una porta di partenza.");
        Optional<Collo> collo = operatore.getColloTrasportato();
        if (collo.isEmpty()) return RisultatoAzione.errore("Nessun collo da consegnare.");
        Optional<Ordine> ordine = ordini.stream().filter(o -> o.isAttivo()
                && o.getIdCamion().equals(destinazione.get().getId())
                && o.verificaCorrispondenza(collo.get())).findFirst();
        if (ordine.isEmpty()) {
            errori++;
            operatore.aggiungiXp(-PENALITA_ERRORE);
            return RisultatoAzione.errore("Consegna respinta: camion, marca o seriale errato. -10 XP.");
        }
        if (!destinazione.get().riceviCollo(collo.get())) return RisultatoAzione.errore("Collo già consegnato.");
        operatore.rilasciaCollo();
        ordine.get().segnaCompletato();
        operatore.aggiungiXp(ordine.get().getRicompensaXp());
        return RisultatoAzione.ok("Consegna corretta! +" + ordine.get().getRicompensaXp() + " XP.");
    }

    public Optional<Camion> camionAllaPorta(TipoCamion tipo) {
        return camion.stream().filter(c -> c.getTipo() == tipo && c.allaPorta(operatore)).findFirst();
    }
    public TipoCella cellaOperatore() { return mappa.getCella(operatore.getX(), operatore.getY()); }
    public boolean isConclusa() { return ordini.stream().noneMatch(Ordine::isAttivo); }
    public int getConsegneCorrette() { return (int) ordini.stream().filter(Ordine::isCompletato).count(); }
    public int getErrori() { return errori; }
    public int getXpInizio() { return xpInizio; }
    public int getNumero() { return numero; }
    public MappaMagazzino getMappa() { return mappa; }
    public Operatore getOperatore() { return operatore; }
    public FermoDeposito getDeposito() { return deposito; }
    public List<Camion> getCamion() { return camion; }
    public List<Ordine> getOrdini() { return ordini; }

    public List<Collo> getColliInArrivo() {
        return camion.stream().filter(c -> c.getTipo() == TipoCamion.ARRIVO)
                .flatMap(c -> c.getColli().stream()).toList();
    }
}
