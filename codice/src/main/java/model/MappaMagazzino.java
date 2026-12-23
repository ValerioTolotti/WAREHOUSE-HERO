package model;

import java.util.List;
import java.util.Objects;

/** Griglia 2D: separa le regole di movimento dalla rappresentazione grafica. */
public class MappaMagazzino {
    public static final int LARGHEZZA = 17;
    public static final int ALTEZZA = 11;
    public static final int START_X = 8;
    public static final int START_Y = 5;
    private final TipoCella[][] celle = new TipoCella[ALTEZZA][LARGHEZZA];

    public MappaMagazzino() {
        for (int y = 0; y < ALTEZZA; y++) {
            for (int x = 0; x < LARGHEZZA; x++) {
                celle[y][x] = x == 0 || y == 0 || x == LARGHEZZA - 1
                        || y == ALTEZZA - 1 ? TipoCella.MURO : TipoCella.PAVIMENTO;
            }
        }
        for (int x = 5; x <= 11; x++) {
            celle[3][x] = TipoCella.SCAFFALE;
            celle[7][x] = TipoCella.SCAFFALE;
        }
        for (int y = 2; y <= 4; y++) {
            celle[y][1] = TipoCella.CAMION;
            celle[y][15] = TipoCella.CAMION;
        }
        for (int y = 6; y <= 8; y++) celle[y][15] = TipoCella.CAMION;
        celle[3][2] = TipoCella.PORTA_ARRIVO;
        celle[3][14] = TipoCella.PORTA_PARTENZA;
        celle[7][14] = TipoCella.PORTA_PARTENZA;
        for (int x = 7; x <= 9; x++) celle[1][x] = TipoCella.DEPOSITO;
        celle[9][8] = TipoCella.SCANNER;
    }

    public TipoCella getCella(int x, int y) {
        if (x < 0 || x >= LARGHEZZA || y < 0 || y >= ALTEZZA) return TipoCella.MURO;
        return celle[y][x];
    }

    /** Muove di una sola cella se non è occupata da un ostacolo. */
    public boolean muovi(Operatore op, Direzione direzione) {
        Objects.requireNonNull(op);
        Objects.requireNonNull(direzione);
        int x = op.getX() + direzione.getDx();
        int y = op.getY() + direzione.getDy();
        if (!getCella(x, y).isPercorribile()) return false;
        op.muovi(direzione, x, y);
        return true;
    }

    public List<Camion> creaCamion() {
        return List.of(new Camion("A1", TipoCamion.ARRIVO, 2, 3),
                new Camion("P1", TipoCamion.PARTENZA, 14, 3),
                new Camion("P2", TipoCamion.PARTENZA, 14, 7));
    }
}
