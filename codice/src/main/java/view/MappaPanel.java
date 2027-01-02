package view;

import model.*;
import javax.swing.*;
import java.awt.*;

/** Rendering 2D originale della griglia. Non modifica lo stato della partita. */
public class MappaPanel extends JPanel {
    private Missione missione;

    public MappaPanel() {
        setBackground(Tema.SFONDO);
        setFocusable(true);
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mousePressed(java.awt.event.MouseEvent e) { requestFocusInWindow(); }
        });
        setPreferredSize(new Dimension(690, 475));
        setMinimumSize(new Dimension(340, 250));
    }

    public void mostra(Missione missione) {
        this.missione = missione;
        repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (missione == null) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int cella = Math.max(1, Math.min((getWidth() - 24) / MappaMagazzino.LARGHEZZA,
                (getHeight() - 24) / MappaMagazzino.ALTEZZA));
        int ox = (getWidth() - cella * MappaMagazzino.LARGHEZZA) / 2;
        int oy = (getHeight() - cella * MappaMagazzino.ALTEZZA) / 2;
        for (int y = 0; y < MappaMagazzino.ALTEZZA; y++) {
            for (int x = 0; x < MappaMagazzino.LARGHEZZA; x++) {
                disegnaCella(g, missione.getMappa().getCella(x, y), ox + x * cella, oy + y * cella, cella, x, y);
            }
        }
        for (Camion camion : missione.getCamion()) {
            int x = ox + camion.getPortaX() * cella;
            int y = oy + camion.getPortaY() * cella;
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(9, cella / 3)));
            centro(g, camion.getId(), x, y, cella);
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(8, cella / 4)));
        g.setColor(Color.WHITE);
        centro(g, "DEPOSITO", ox + 7 * cella, oy + cella, 3 * cella, cella);
        centro(g, "SCAN", ox + 8 * cella, oy + 9 * cella, cella);
        disegnaOperatore(g, missione.getOperatore(), ox, oy, cella);
        g.dispose();
    }

    private void disegnaCella(Graphics2D g, TipoCella tipo, int px, int py, int c, int x, int y) {
        Color colore = switch (tipo) {
            case MURO -> new Color(37, 54, 65);
            case PAVIMENTO -> ((x + y) % 2 == 0 ? new Color(78, 97, 108) : new Color(72, 90, 101));
            case SCAFFALE -> new Color(133, 87, 47);
            case CAMION -> new Color(52, 70, 91);
            case PORTA_ARRIVO -> new Color(20, 116, 121);
            case PORTA_PARTENZA -> new Color(160, 101, 28);
            case DEPOSITO -> new Color(65, 98, 154);
            case SCANNER -> new Color(123, 80, 145);
        };
        g.setColor(colore);
        g.fillRect(px, py, c, c);
        g.setColor(new Color(16, 29, 36, 90));
        g.drawRect(px, py, c, c);
        if (tipo == TipoCella.SCAFFALE) {
            g.setColor(new Color(211, 159, 87));
            g.fillRoundRect(px + c/6, py + c/5, c*2/3, c*3/5, 3, 3);
            g.setColor(new Color(117, 75, 39));
            g.drawLine(px+c/2, py+c/5, px+c/2, py+c*4/5);
        } else if (tipo == TipoCella.CAMION) {
            g.setColor(new Color(94, 122, 145));
            g.fillRect(px+c/5, py+c/8, c*3/5, c*3/4);
            g.setColor(new Color(27, 38, 48));
            g.fillRect(px+c/10, py+c/6, c/8, c/3);
            g.fillRect(px+c*4/5, py+c/6, c/8, c/3);
        } else if (tipo == TipoCella.PORTA_ARRIVO || tipo == TipoCella.PORTA_PARTENZA) {
            g.setColor(new Color(255,255,255,100));
            g.drawRect(px+3, py+3, Math.max(0,c-6), Math.max(0,c-6));
        }
    }

    private void disegnaOperatore(Graphics2D g, Operatore op, int ox, int oy, int c) {
        int x = ox + op.getX()*c;
        int y = oy + op.getY()*c;
        g.setColor(new Color(0,0,0,80));
        g.fillOval(x+c/7, y+c/4, c*5/7, c*3/4);
        g.setColor(Tema.ACCENTO);
        g.fillRoundRect(x+c/6, y+c/4, c*2/3, c*2/3, c/4, c/4);
        g.setColor(new Color(253,222,186));
        g.fillOval(x+c/3, y+c/9, c/3, c/3);
        g.setColor(new Color(26,51,65));
        g.fillOval(x+c/3+op.getDirezione().getDx()*c/10,
                y+c/8+op.getDirezione().getDy()*c/10, c/3, c/6);
        if (op.staTrasportandoCollo()) {
            g.setColor(new Color(177,111,52));
            g.fillRoundRect(x+c/3, y+c/2, c/2, c/3, 3, 3);
            g.setColor(new Color(246,219,168));
            g.fillRect(x+c/2, y+c/2, Math.max(2,c/11), c/3);
        }
    }

    private static void centro(Graphics2D g, String testo, int x, int y, int c) { centro(g,testo,x,y,c,c); }
    private static void centro(Graphics2D g, String testo, int x, int y, int w, int h) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(testo, x+(w-fm.stringWidth(testo))/2, y+(h-fm.getHeight())/2+fm.getAscent());
    }
}
