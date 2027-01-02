package persistence;

import model.Partita;
import model.StatoPartita;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Persistenza SQLite locale. Un aggiornamento atomico conserva l'intera partita. */
public class GestoreSalvataggi {
    /** Sempre tre decimali: le date restano ordinabili come testo nelle query. */
    private static final DateTimeFormatter FORMATO_DATA =
            new DateTimeFormatterBuilder().appendInstant(3).toFormatter();
    private final String url;
    private final CodecPartita codec = new CodecPartita();

    public GestoreSalvataggi(Path file) throws IOException, SQLException {
        Path assoluto = file.toAbsolutePath().normalize();
        if (assoluto.getParent() != null) Files.createDirectories(assoluto.getParent());
        url = "jdbc:sqlite:" + assoluto;
        try (Connection c = apri(); Statement s = c.createStatement()) {
            s.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS partite (
                        id TEXT PRIMARY KEY, nome TEXT NOT NULL,
                        xp INTEGER NOT NULL CHECK(xp >= 0),
                        livello INTEGER NOT NULL CHECK(livello >= 1),
                        missione INTEGER NOT NULL CHECK(missione >= 1),
                        stato TEXT NOT NULL, aggiornato TEXT NOT NULL,
                        snapshot TEXT NOT NULL
                    )
                    """);
        }
    }

    private Connection apri() throws SQLException { return DriverManager.getConnection(url); }

    /** Inserisce o aggiorna la partita in un'unica transazione; rollback in caso di errore. */
    public void salva(Partita partita) throws SQLException, IOException {
        String snapshot = codec.codifica(partita);
        try (Connection c = apri()) {
            c.setAutoCommit(false);
            try (PreparedStatement p = c.prepareStatement("""
                    INSERT INTO partite(id,nome,xp,livello,missione,stato,aggiornato,snapshot)
                    VALUES(?,?,?,?,?,?,?,?)
                    ON CONFLICT(id) DO UPDATE SET nome=excluded.nome,xp=excluded.xp,
                    livello=excluded.livello,missione=excluded.missione,stato=excluded.stato,
                    aggiornato=excluded.aggiornato,snapshot=excluded.snapshot
                    """)) {
                p.setString(1, partita.getId());
                p.setString(2, partita.getNome());
                p.setInt(3, partita.getXp());
                p.setInt(4, partita.getLivello());
                p.setInt(5, partita.getMissione().getNumero());
                p.setString(6, partita.getStato().name());
                p.setString(7, FORMATO_DATA.format(Instant.now()));
                p.setString(8, snapshot);
                p.executeUpdate();
                c.commit();
            } catch (SQLException e) {
                try { c.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
                throw e;
            }
        }
    }

    /** Carica una partita per identificativo, senza SQL costruito con input dell'utente. */
    public Optional<Partita> carica(String id) throws SQLException, IOException {
        try (Connection c = apri(); PreparedStatement p = c.prepareStatement("SELECT snapshot FROM partite WHERE id=?")) {
            p.setString(1, id);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? Optional.of(codec.decodifica(rs.getString(1))) : Optional.empty();
            }
        }
    }

    public List<VoceSalvataggio> elenco() throws SQLException {
        return consulta("SELECT id,nome,xp,livello,missione,stato,aggiornato FROM partite ORDER BY aggiornato DESC,id");
    }

    public List<VoceSalvataggio> classifica() throws SQLException {
        return consulta("SELECT id,nome,xp,livello,missione,stato,aggiornato FROM partite ORDER BY xp DESC,missione DESC,aggiornato DESC,id");
    }

    private List<VoceSalvataggio> consulta(String sql) throws SQLException {
        List<VoceSalvataggio> lista = new ArrayList<>();
        try (Connection c = apri(); Statement s = c.createStatement(); ResultSet rs = s.executeQuery(sql)) {
            while (rs.next()) {
                lista.add(new VoceSalvataggio(rs.getString("id"), rs.getString("nome"), rs.getInt("xp"),
                        rs.getInt("livello"), rs.getInt("missione"), StatoPartita.valueOf(rs.getString("stato")),
                        rs.getString("aggiornato")));
            }
        }
        return List.copyOf(lista);
    }
}
