package persistence;

import java.sql.SQLException;
import java.util.List;

/** Espone la classifica locale ordinata per XP. */
public class ClassificaXP {
    private final GestoreSalvataggi salvataggi;
    public ClassificaXP(GestoreSalvataggi salvataggi) { this.salvataggi = salvataggi; }
    public List<VoceSalvataggio> consulta() throws SQLException { return salvataggi.classifica(); }
}
