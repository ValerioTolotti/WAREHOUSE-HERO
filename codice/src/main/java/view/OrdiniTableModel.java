package view;

import model.*;
import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Adattatore Swing: espone i dati degli ordini senza modificarli. */
public class OrdiniTableModel extends AbstractTableModel {
    private static final String[] COLONNE = {"Seriale","Marca","Porta","Tempo","Stato"};
    private List<Ordine> ordini = List.of();
    private int trascorso;

    public void aggiorna(Missione m, String filtro) {
        String f = filtro == null ? "" : filtro.trim().toLowerCase(Locale.ROOT);
        ordini = new ArrayList<>();
        for (Ordine o : m.getOrdini()) {
            if (o.getSerialeRichiesto().toLowerCase(Locale.ROOT).contains(f)
                    || o.getMarcaRichiesta().toLowerCase(Locale.ROOT).contains(f)) ordini.add(o);
        }
        trascorso = m.getTempoTrascorso();
        fireTableDataChanged();
    }
    public Ordine getOrdine(int riga) { return ordini.get(riga); }
    @Override public int getRowCount() { return ordini.size(); }
    @Override public int getColumnCount() { return COLONNE.length; }
    @Override public String getColumnName(int c) { return COLONNE[c]; }
    @Override public Object getValueAt(int riga, int colonna) {
        Ordine o = ordini.get(riga);
        return switch(colonna) {
            case 0 -> o.getSerialeRichiesto();
            case 1 -> o.getMarcaRichiesta();
            case 2 -> o.getIdCamion();
            case 3 -> o.isUrgente() && o.isAttivo() ? Math.max(0,o.getScadenza()-trascorso) + " s" : "—";
            default -> switch(o.getStato()) {
                case ATTIVO -> o.isUrgente() ? "URGENTE" : "Attivo";
                case COMPLETATO -> "Evaso";
                case SCADUTO -> "Scaduto";
            };
        };
    }
}
