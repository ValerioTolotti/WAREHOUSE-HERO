package view;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Colori e componenti condivisi dall'interfaccia Swing. */
final class Tema {
    static final Color SFONDO = new Color(18, 30, 40);
    static final Color SUPERFICIE = new Color(29, 46, 60);
    static final Color TESTO = new Color(240, 246, 247);
    static final Color SECONDARIO = new Color(176, 196, 205);
    static final Color ACCENTO = new Color(252, 190, 75);
    static final Color VERDE = new Color(78, 201, 168);
    static final Color ROSSO = new Color(247, 126, 117);
    private Tema() { }

    static JPanel pannello(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBackground(SUPERFICIE);
        p.setBorder(new EmptyBorder(10, 12, 10, 12));
        return p;
    }
    static JLabel testo(String s, int size, boolean bold) {
        JLabel l = new JLabel(s);
        l.setForeground(TESTO);
        l.setFont(new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, size));
        return l;
    }
    static JButton pulsante(String s, Runnable azione) {
        JButton b = new JButton(s);
        b.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        b.setBackground(new Color(53, 78, 94));
        b.setForeground(TESTO);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(9, 12, 9, 12));
        b.addActionListener(e -> azione.run());
        return b;
    }
}
