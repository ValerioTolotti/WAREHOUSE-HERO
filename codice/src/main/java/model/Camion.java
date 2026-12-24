package model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Contenitore fisico dei colli e coordinate della porta di accesso. */
public class Camion {
    private final String id;
    private final TipoCamion tipo;
    private final int portaX;
    private final int portaY;
    private final List<Collo> colli = new ArrayList<>();

    public Camion(String id, TipoCamion tipo, int portaX, int portaY) {
        this.id = Objects.requireNonNull(id);
        this.tipo = Objects.requireNonNull(tipo);
        this.portaX = portaX;
        this.portaY = portaY;
    }

    /** Inserisce un collo solo se il seriale non è già presente. */
    public boolean riceviCollo(Collo collo) {
        if (collo == null || colli.stream().anyMatch(c ->
                c.getCodiceSeriale().equalsIgnoreCase(collo.getCodiceSeriale()))) return false;
        return colli.add(collo);
    }

    /** Estrae il collo richiesto, se presente. */
    public Optional<Collo> rilasciaCollo(String seriale) {
        for (int i = 0; i < colli.size(); i++) {
            if (colli.get(i).getCodiceSeriale().equalsIgnoreCase(seriale))
                return Optional.of(colli.remove(i));
        }
        return Optional.empty();
    }

    public String getId() { return id; }
    public TipoCamion getTipo() { return tipo; }
    public int getPortaX() { return portaX; }
    public int getPortaY() { return portaY; }
    public List<Collo> getColli() { return List.copyOf(colli); }
    public boolean allaPorta(Operatore op) {
        return op.getX() == portaX && op.getY() == portaY;
    }
}
