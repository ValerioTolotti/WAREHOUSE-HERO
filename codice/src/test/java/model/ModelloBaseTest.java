package model;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ModelloBaseTest {
    @Test void urgenzaNonDiventaNegativa() {
        Collo collo = new Collo("001", "Nike", true, 3);
        collo.decrementaTempo(5);
        assertTrue(collo.isScaduto());
        assertEquals(0, collo.getTempoRimanenteSec());
        assertThrows(IllegalArgumentException.class, () -> collo.decrementaTempo(-1));
    }

    @Test void depositoImpedisceDuplicatiESovraccarico() {
        FermoDeposito d = new FermoDeposito(1);
        assertTrue(d.deposita(new Collo("X1", "Nike")));
        assertFalse(d.deposita(new Collo("x1", "Dyson")));
        assertFalse(d.deposita(new Collo("X2", "Dyson")));
        assertEquals(1, d.filtra("nike").size());
        assertTrue(d.prelevaPerSeriale("x1").isPresent());
        assertTrue(d.prelevaPerSeriale("x1").isEmpty());
    }

    @Test void mappaBloccaScaffaliMuriECamion() {
        MappaMagazzino m = new MappaMagazzino();
        Operatore op = new Operatore(5, 4);
        assertFalse(m.muovi(op, Direzione.SU));
        assertEquals(4, op.getY());
        assertTrue(m.muovi(op, Direzione.GIU));
        assertFalse(m.muovi(new Operatore(2, 3), Direzione.SINISTRA));
        assertFalse(m.muovi(new Operatore(1, 1), Direzione.SU));
    }

    @Test void camionEOperatoreRilascianoUnaSolaVolta() {
        Camion c = new Camion("A1", TipoCamion.ARRIVO, 2, 3);
        Collo collo = new Collo("1", "Kinder");
        assertTrue(c.riceviCollo(collo));
        assertFalse(c.riceviCollo(collo));
        Operatore op = new Operatore(2, 3);
        assertTrue(op.raccogliCollo(c.rilasciaCollo("1").orElseThrow()));
        assertFalse(op.raccogliCollo(collo));
        assertTrue(c.getColli().isEmpty());
        assertSame(collo, op.rilasciaCollo());
        assertNull(op.rilasciaCollo());
    }
}
