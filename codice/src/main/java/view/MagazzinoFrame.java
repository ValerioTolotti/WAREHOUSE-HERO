package view;

import controller.GestorePartita;
import model.*;
import persistence.VoceSalvataggio;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.sql.SQLException;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.Comparator;
import javax.swing.table.DefaultTableModel;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** Vista Swing e gestione degli input. Le regole di gioco restano nel modello. */
public class MagazzinoFrame extends JFrame {
    private final GestorePartita gestore;
    private final CardLayout layout = new CardLayout();
    private final JPanel contenuto = new JPanel(layout);
    private final MappaPanel mappa = new MappaPanel();
    private final OrdiniTableModel ordini = new OrdiniTableModel();
    private final JTable tabellaOrdini = new JTable(ordini);
    private final DefaultListModel<Collo> colli = new DefaultListModel<>();
    private final JList<Collo> listaColli = new JList<>(colli);
    private final JTextField filtro = new JTextField();
    private final JLabel riepilogo = Tema.testo(" ", 18, true);
    private final JLabel trasporto = Tema.testo("Mani libere", 14, true);
    private final JLabel ordineAttivo = Tema.testo(" ", 13, true);
    private final JComboBox<String> sorgenteInventario = new JComboBox<>(new String[]{"Auto (zona)", "Camion A1", "Fermo Deposito"});
    private final JLabel statoZona = Tema.testo(" ", 13, false);
    private final JLabel messaggio = Tema.testo(" ", 14, false);
    private final JLabel nomeLista = Tema.testo("Colli in arrivo", 13, true);
    private final JButton pausa = Tema.pulsante("Pausa", this::cambiaPausa);
    private final JButton azione = Tema.pulsante("Interagisci [E]", this::interagisci);
    private final JButton report = Tema.pulsante("Report missione", this::mostraReport);
    private final JButton prossima = Tema.pulsante("Prossima missione", this::prossimaMissione);
    private final EnumSet<Direzione> direzioni = EnumSet.noneOf(Direzione.class);
    private final Set<String> tastiPremuti = new HashSet<>();
    private final Timer timer = new Timer(33, e -> tick());
    private boolean inGioco;
    private long ultimoTick = System.nanoTime(), accumulo, ultimoMovimento;

    public MagazzinoFrame(GestorePartita gestore) {
        super("WAREHOUSE HERO");
        this.gestore = gestore;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(930, 650));
        setSize(1200, 780);
        setLocationRelativeTo(null);
        contenuto.add(creaMenu(), "menu");
        contenuto.add(creaGioco(), "gioco");
        setContentPane(contenuto);
        impostaComandi();
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { esci(); }
            @Override public void windowDeactivated(WindowEvent e) {
                liberaTasti();
                if (inGioco && partita().getStato() == StatoPartita.IN_CORSO) {
                    partita().mettiInPausa();
                    sincronizzaOrologio();
                    aggiornaVista();
                }
            }
        });
        timer.start();
    }

    private JPanel creaMenu() {
        JPanel base = new JPanel(new GridBagLayout());
        base.setBackground(Tema.SFONDO);
        JPanel box = Tema.pannello(new GridLayout(0,1,0,12));
        box.setBorder(new EmptyBorder(32,42,32,42));
        JLabel titolo = Tema.testo("WAREHOUSE HERO", 38, true);
        titolo.setForeground(Tema.ACCENTO);
        box.add(titolo);
        box.add(Tema.testo("Il prossimo turno inizia qui.", 17, false));
        box.add(Tema.pulsante("Nuova partita", this::nuovaPartita));
        box.add(Tema.pulsante("Carica partita", this::caricaPartita));
        box.add(Tema.pulsante("Classifica XP", this::mostraClassifica));
        box.add(Tema.pulsante("Comandi", this::mostraComandi));
        box.add(Tema.pulsante("Esci", this::esci));
        base.add(box);
        return base;
    }

    private JPanel creaGioco() {
        JPanel base = new JPanel(new BorderLayout(10,10));
        base.setBackground(Tema.SFONDO);
        base.setBorder(new EmptyBorder(12,12,12,12));
        JPanel barra = Tema.pannello(new BorderLayout(10, 0));
        barra.add(riepilogo, BorderLayout.CENTER);
        JPanel comandi = new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));
        comandi.setOpaque(false);
        comandi.add(pausa);
        comandi.add(Tema.pulsante("Salva", this::salva));
        comandi.add(Tema.pulsante("Menu", this::tornaMenu));
        barra.add(comandi, BorderLayout.EAST);
        base.add(barra, BorderLayout.NORTH);

        JPanel sinistra = Tema.pannello(new BorderLayout(0,7));
        JLabel cap = Tema.testo("MAGAZZINO  /  MAPPA OPERATIVA", 14, true);
        cap.setForeground(Tema.ACCENTO);
        sinistra.add(cap, BorderLayout.NORTH);
        sinistra.add(mappa, BorderLayout.CENTER);
        JPanel infoMappa = new JPanel(new GridLayout(0,1,0,4));
        infoMappa.setOpaque(false);
        infoMappa.add(Tema.testo("A1 · Arrivo    P1/P2 · Partenze    DEPOSITO · Giacenze    SCAN · Codice a barre", 12, false));
        infoMappa.add(ordineAttivo);
        infoMappa.add(statoZona);
        infoMappa.add(trasporto);
        sinistra.add(infoMappa, BorderLayout.SOUTH);
        base.add(sinistra, BorderLayout.CENTER);

        JPanel destra = Tema.pannello(new BorderLayout(0,9));
        destra.setPreferredSize(new Dimension(415, 0));
        JPanel titolo = new JPanel(new GridLayout(0,1,0,4));
        titolo.setOpaque(false);
        titolo.add(Tema.testo("ORDINI E INVENTARIO", 17, true));
        titolo.add(Tema.testo("Filtra per marca o seriale", 12, false));
        titolo.add(filtro);
        destra.add(titolo, BorderLayout.NORTH);
        tabellaOrdini.setRowHeight(26);
        tabellaOrdini.setFillsViewportHeight(true);
        tabellaOrdini.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabellaOrdini.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        tabellaOrdini.getColumnModel().getColumn(0).setPreferredWidth(92);
        tabellaOrdini.getColumnModel().getColumn(2).setPreferredWidth(42);
        tabellaOrdini.getColumnModel().getColumn(3).setPreferredWidth(55);
        tabellaOrdini.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t,Object v,boolean selected,boolean focus,int row,int col) {
                Component c = super.getTableCellRendererComponent(t,v,selected,focus,row,col);
                if (!selected) {
                    Ordine o = ordini.getOrdine(t.convertRowIndexToModel(row));
                    c.setBackground(o.isAttivo() && o.isUrgente() ? new Color(255,235,203) : row%2==0 ? Color.WHITE : new Color(240,245,247));
                    c.setForeground(o.isAttivo() && o.isUrgente() ? new Color(139,64,10) : new Color(32,53,64));
                }
                return c;
            }
        });
        JPanel inventario = new JPanel(new BorderLayout(0,5));
        inventario.setOpaque(false);
        JPanel filtriInventario = new JPanel(new GridLayout(0,1,0,4));
        filtriInventario.setOpaque(false);
        filtriInventario.add(nomeLista);
        filtriInventario.add(sorgenteInventario);
        sorgenteInventario.addActionListener(e -> aggiornaDati());
        inventario.add(filtriInventario, BorderLayout.NORTH);
        listaColli.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaColli.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,13));
        inventario.add(new JScrollPane(listaColli), BorderLayout.CENTER);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,new JScrollPane(tabellaOrdini),inventario);
        split.setResizeWeight(.54);
        split.setBorder(null);
        split.setOpaque(false); // altrimenti il testo chiaro finisce su sfondo grigio
        destra.add(split, BorderLayout.CENTER);
        JPanel azioni = new JPanel(new GridLayout(0,1,0,6));
        azioni.setOpaque(false);
        azione.setBackground(Tema.ACCENTO);
        azione.setForeground(Tema.SFONDO);
        azioni.add(azione);
        azioni.add(report);
        azioni.add(prossima);
        destra.add(azioni, BorderLayout.SOUTH);
        filtro.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { liberaTasti(); }
        });
        filtro.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { aggiornaDati(); }
            @Override public void removeUpdate(DocumentEvent e) { aggiornaDati(); }
            @Override public void changedUpdate(DocumentEvent e) { aggiornaDati(); }
        });
        base.add(destra, BorderLayout.EAST);
        JPanel piede = Tema.pannello(new BorderLayout());
        piede.add(messaggio, BorderLayout.CENTER);
        piede.add(Tema.testo("Frecce/WASD · E interagisci · P pausa",12,false), BorderLayout.EAST);
        base.add(piede, BorderLayout.SOUTH);
        return base;
    }

    private Partita partita() { return gestore.getPartita(); }

    private void nuovaPartita() {
        String nome = JOptionPane.showInputDialog(this,"Nome operatore:", "Nuova partita", JOptionPane.QUESTION_MESSAGE);
        if (nome == null) return;
        if (nome.isBlank() || nome.length() > 40) {
            JOptionPane.showMessageDialog(this,"Inserisci un nome tra 1 e 40 caratteri.");
            return;
        }
        gestore.avviaNuovaPartita(nome);
        apriGioco();
        feedback("Raggiungi A1 e seleziona un collo.",true);
    }

    private void caricaPartita() {
        try {
            List<VoceSalvataggio> elenco = gestore.elencoPartite();
            if (elenco.isEmpty()) { JOptionPane.showMessageDialog(this,"Nessun salvataggio disponibile."); return; }
            VoceSalvataggio scelta = (VoceSalvataggio) JOptionPane.showInputDialog(this,
                    "Seleziona una partita","Carica",JOptionPane.PLAIN_MESSAGE,null,elenco.toArray(),elenco.get(0));
            if (scelta == null) return;
            gestore.caricaPartita(scelta.id());
            apriGioco();
            feedback("Partita caricata. Premi Riprendi per giocare.",true);
        } catch (IOException | SQLException e) { errore("Caricamento non riuscito",e); }
    }

    private void apriGioco() {
        inGioco = true;
        layout.show(contenuto,"gioco");
        filtro.setText("");
        liberaTasti();
        sorgenteInventario.setSelectedIndex(0);
        azzeraOrologio();
        aggiornaVista();
        SwingUtilities.invokeLater(mappa::requestFocusInWindow);
    }

    private void cambiaPausa() {
        if (!inGioco) return;
        if (partita().getStato() == StatoPartita.IN_CORSO) partita().mettiInPausa();
        else if (partita().getStato() == StatoPartita.IN_PAUSA) partita().riprendi();
        direzioni.clear();
        sincronizzaOrologio();
        aggiornaVista();
        mappa.requestFocusInWindow();
    }

    private void salva() {
        if (!inGioco) return;
        partita().mettiInPausa();
        sincronizzaOrologio();
        liberaTasti();
        aggiornaVista();
        try {
            gestore.salvaProgressi();
            feedback("Progressi salvati.",true);
        } catch (IOException | SQLException e) { errore("Salvataggio non riuscito",e); }
    }

    private void tornaMenu() {
        if (!inGioco) return;
        partita().mettiInPausa();
        sincronizzaOrologio();
        aggiornaVista();
        int scelta = JOptionPane.showConfirmDialog(this,"Salvare i progressi prima di tornare al menu?",
                "Menu", JOptionPane.YES_NO_CANCEL_OPTION);
        if (scelta == JOptionPane.CANCEL_OPTION || scelta == JOptionPane.CLOSED_OPTION) return;
        if (scelta == JOptionPane.YES_OPTION) {
            try { gestore.salvaProgressi(); }
            catch (IOException | SQLException e) { errore("Salvataggio non riuscito",e); return; }
        }
        inGioco = false;
        liberaTasti();
        layout.show(contenuto,"menu");
    }

    private void esci() {
        if (inGioco) {
            tornaMenu();
            if (inGioco) return;
        }
        timer.stop();
        dispose();
    }

    private void prossimaMissione() {
        if (!inGioco || !partita().creaMissione()) return;
        azzeraOrologio();
        feedback("Nuova missione avviata.",true);
        aggiornaVista();
    }

    private void mostraClassifica() {
        try {
            List<VoceSalvataggio> voci = gestore.consultaClassifica();
            DefaultTableModel modello = new DefaultTableModel(
                    new String[]{"Posizione","Operatore","XP","Livello","Missione"},0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            for (int i=0;i<voci.size();i++) {
                VoceSalvataggio v = voci.get(i);
                modello.addRow(new Object[]{i+1, v.nome(), v.xp(), v.livello(), v.missione()});
            }
            if (voci.isEmpty()) { JOptionPane.showMessageDialog(this,"Nessuna partita salvata."); return; }
            JTable t = new JTable(modello);
            t.setRowHeight(26);
            JScrollPane sc = new JScrollPane(t);
            sc.setPreferredSize(new Dimension(560,320));
            JOptionPane.showMessageDialog(this,sc,"Classifica · Miglior Dipendente",JOptionPane.PLAIN_MESSAGE);
        } catch (SQLException e) { errore("Classifica non disponibile",e); }
    }

    private void mostraComandi() {
        JOptionPane.showMessageDialog(this, "Frecce o WASD: movimento\nE: interagisci con la zona\n"
                + "P: pausa / riprendi\nA1: ritira il collo selezionato\n"
                + "DEPOSITO: deposita o preleva il collo selezionato\nSCAN: leggi il codice a barre\n"
                + "P1 e P2: consegna alla porta indicata dall'ordine\n"
                + "Ogni consegna errata: -10 XP; ogni urgente scaduto: -20 XP.",
                "Come giocare", JOptionPane.INFORMATION_MESSAGE);
    }

    private void mostraReport() {
        if (!inGioco) return;
        // Il riepilogo è accessibile anche dopo aver ricaricato una partita terminata.
        if (partita().getStato() == StatoPartita.IN_CORSO) {
            partita().mettiInPausa();
            sincronizzaOrologio();
        }
        liberaTasti();
        aggiornaVista();
        ReportMissione r = gestore.visualizzaReport();
        String titolo = switch(partita().getStato()) {
            case GAME_OVER -> "GAME OVER";
            case MISSIONE_CONCLUSA -> "Missione completata";
            default -> "Report missione";
        };
        JOptionPane.showMessageDialog(this,"Consegne: " + r.consegneCorrette()
                + "\nErrori: " + r.errori() + "\nUrgenti scaduti: " + r.urgentiScaduti()
                + "\nTempo: " + r.tempoSecondi() + " s\nXP missione: " + r.xpOttenuti()
                + "\nTotale XP: " + r.xpTotali(),titolo,JOptionPane.INFORMATION_MESSAGE);
    }

    private void interagisci() {
        if (!inGioco || partita().getStato() != StatoPartita.IN_CORSO) return;
        Missione m = partita().getMissione();
        TipoCella cella = m.cellaOperatore();
        boolean listaDeposito = mostraDeposito();
        if ((cella == TipoCella.PORTA_ARRIVO && listaDeposito)
                || (cella == TipoCella.DEPOSITO && !m.getOperatore().staTrasportandoCollo() && !listaDeposito)) {
            sorgenteInventario.setSelectedIndex(0);
            feedback("Seleziona il collo nella lista della zona, poi interagisci.",false);
            return;
        }
        String seriale = listaColli.getSelectedValue() == null ? null : listaColli.getSelectedValue().getCodiceSeriale();
        switch (cella) {
            case PORTA_ARRIVO -> esegui(() -> partita().ritiraCollo(seriale));
            case PORTA_PARTENZA -> esegui(() -> partita().consegnaCollo());
            case DEPOSITO -> {
                if (m.getOperatore().staTrasportandoCollo()) esegui(() -> partita().depositaCollo());
                else esegui(() -> partita().prelevaCollo(seriale));
            }
            case SCANNER -> esegui(() -> partita().sparaCollo());
            default -> feedback("Raggiungi una zona operativa per interagire.",false);
        }
    }

    private void esegui(Supplier<RisultatoAzione> fn) {
        RisultatoAzione r = fn.get();
        feedback(r.messaggio(),r.riuscita());
        gestisciFine();
        aggiornaVista();
    }

    private void gestisciFine() {
        if (!gestore.deveSalvareAutomaticamente()) return;
        try { gestore.salvaProgressi(); }
        catch (IOException | SQLException e) { errore("Salvataggio automatico fallito: usa Salva per riprovare",e); }
        mostraReport();
    }

    private void tick() {
        long adesso = System.nanoTime();
        long delta = adesso - ultimoTick;
        ultimoTick = adesso;
        if (!inGioco || partita().getStato() != StatoPartita.IN_CORSO) return;
        accumulo += Math.max(0,delta);
        int secondi = (int)Math.min(Integer.MAX_VALUE, accumulo/1_000_000_000L);
        if (secondi > 0) {
            accumulo %= 1_000_000_000L;
            gestore.aggiorna(secondi);
            gestisciFine();
            aggiornaVista();
        }
        if (!direzioni.isEmpty() && adesso-ultimoMovimento >= 95_000_000L) {
            ultimoMovimento = adesso;
            if (partita().muovi(direzioni.iterator().next())) aggiornaVista();
        }
        mappa.repaint();
    }

    private void sincronizzaOrologio() { ultimoTick = System.nanoTime(); }
    private void azzeraOrologio() { sincronizzaOrologio(); accumulo=0; }
    private void liberaTasti() { direzioni.clear(); tastiPremuti.clear(); }

    private void aggiornaVista() {
        if (!inGioco) return;
        Missione m = partita().getMissione();
        riepilogo.setText("Missione " + m.getNumero() + " | Liv. " + partita().getLivello()
                + " | " + partita().getXp() + " XP | " + m.getConsegneCorrette() + "/" + m.getOrdini().size()
                + " | " + m.getTempoTrascorso() + " s");
        trasporto.setText(m.getOperatore().getColloTrasportato().map(c -> "Trasporti: " + c
                + (c.isScannerizzato() ? " [letto]" : "")).orElse("Mani libere"));
        statoZona.setText("Zona: " + m.cellaOperatore().name().replace('_',' ')
                + "    |    Errori: " + m.getErrori() + "/" + Partita.SOGLIA_ERRORI
                + "    |    Scaduti: " + m.getUrgentiScaduti() + "/" + Partita.SOGLIA_URGENTI_SCADUTI);
        Ordine attivo = m.getOperatore().getColloTrasportato()
                .flatMap(c -> m.getOrdini().stream().filter(o -> o.isAttivo() && o.verificaCorrispondenza(c)).findFirst())
                .orElseGet(() -> m.getOrdini().stream().filter(Ordine::isAttivo)
                        .min(Comparator.comparingInt(o -> o.isUrgente() ? o.getScadenza() : Integer.MAX_VALUE)).orElse(null));
        ordineAttivo.setText(attivo == null ? "Nessun ordine attivo" :
                "Ordine: " + attivo.getSerialeRichiesto() + " · " + attivo.getMarcaRichiesta()
                        + " → " + attivo.getIdCamion() + (attivo.isUrgente() ?
                        " · " + Math.max(0,attivo.getScadenza()-m.getTempoTrascorso()) + " s" : ""));
        ordineAttivo.setForeground(attivo != null && attivo.isUrgente() ? Tema.ACCENTO : Tema.TESTO);
        mappa.mostra(m);
        StatoPartita s = partita().getStato();
        pausa.setText(s == StatoPartita.IN_PAUSA ? "Riprendi" : "Pausa");
        if (s == StatoPartita.IN_PAUSA) riepilogo.setText(riepilogo.getText() + " · PAUSA");
        if (s == StatoPartita.GAME_OVER) riepilogo.setText(riepilogo.getText() + " · GAME OVER");
        if (s == StatoPartita.MISSIONE_CONCLUSA) riepilogo.setText(riepilogo.getText() + " · FINE TURNO");
        pausa.setEnabled(s == StatoPartita.IN_CORSO || s == StatoPartita.IN_PAUSA);
        azione.setEnabled(s == StatoPartita.IN_CORSO);
        prossima.setEnabled(s == StatoPartita.MISSIONE_CONCLUSA);
        prossima.setVisible(s == StatoPartita.MISSIONE_CONCLUSA);
        aggiornaDati();
    }

    private boolean mostraDeposito() {
        return sorgenteInventario.getSelectedIndex() == 2 ||
                (sorgenteInventario.getSelectedIndex() == 0 && partita().getMissione().cellaOperatore() == TipoCella.DEPOSITO);
    }

    private void aggiornaDati() {
        if (!inGioco || partita() == null) return;
        Missione m = partita().getMissione();
        ordini.aggiorna(m,filtro.getText());
        boolean deposito = mostraDeposito();
        List<Collo> sorgente = deposito ? m.getDeposito().getGiacenze() : m.getColliInArrivo();
        nomeLista.setText(deposito ? "Giacenze (" + m.getDeposito().getNumeroColli() + "/" + Missione.CAPACITA_DEPOSITO + ")"
                : "Colli in arrivo | Giacenze: " + m.getDeposito().getNumeroColli());
        String precedente = listaColli.getSelectedValue() == null ? "" : listaColli.getSelectedValue().getCodiceSeriale();
        String testo = filtro.getText().trim().toLowerCase(Locale.ROOT);
        colli.clear();
        sorgente = sorgente.stream().sorted(Comparator.comparingInt(c ->
                c.isUrgente() ? c.getTempoRimanenteSec() : Integer.MAX_VALUE)).toList();
        for (Collo c : sorgente) if (c.getCodiceSeriale().toLowerCase(Locale.ROOT).contains(testo)
                || c.getMarca().toLowerCase(Locale.ROOT).contains(testo)) colli.addElement(c);
        int selezione = -1;
        for (int i=0;i<colli.size();i++) if (colli.get(i).getCodiceSeriale().equals(precedente)) selezione = i;
        if (selezione>=0) listaColli.setSelectedIndex(selezione);
        else if (!colli.isEmpty()) listaColli.setSelectedIndex(0);
    }

    private void feedback(String testo, boolean ok) {
        messaggio.setText(testo);
        messaggio.setForeground(ok ? Tema.VERDE : Tema.ROSSO);
    }

    private void errore(String titolo, Exception e) {
        org.apache.logging.log4j.LogManager.getLogger(MagazzinoFrame.class).error(titolo, e);
        JOptionPane.showMessageDialog(this,titolo + ": " + e.getMessage(),"Warehouse Hero",JOptionPane.ERROR_MESSAGE);
        feedback(titolo,false);
    }

    private void impostaComandi() {
        associa("UP",Direzione.SU); associa("W",Direzione.SU);
        associa("DOWN",Direzione.GIU); associa("S",Direzione.GIU);
        associa("LEFT",Direzione.SINISTRA); associa("A",Direzione.SINISTRA);
        associa("RIGHT",Direzione.DESTRA); associa("D",Direzione.DESTRA);
        comandoSingolo("E",this::interagisci);
        comandoSingolo("P",this::cambiaPausa);
    }

    private void comandoSingolo(String tasto, Runnable r) {
        comando("pressed "+tasto,"azione-"+tasto,() -> {
            if (tastiPremuti.add(tasto)) r.run();
        });
        comando("released "+tasto,"su-"+tasto,() -> tastiPremuti.remove(tasto));
    }

    private void associa(String tasto, Direzione direzione) {
        comando("pressed "+tasto,"giu-"+tasto,() -> {
            if (inGioco && partita().getStato()==StatoPartita.IN_CORSO) direzioni.add(direzione);
        });
        comando("released "+tasto,"su-"+tasto,() -> direzioni.remove(direzione));
    }

    private void comando(String tasto,String nome,Runnable r) {
        JRootPane root = getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(tasto),nome);
        root.getActionMap().put(nome,new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                if (KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner() instanceof JTextField) {
                    if (nome.startsWith("su-")) r.run();
                    return;
                }
                r.run();
            }
        });
    }
}
