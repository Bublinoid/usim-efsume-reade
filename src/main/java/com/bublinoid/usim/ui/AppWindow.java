package com.bublinoid.usim.ui;

import com.bublinoid.usim.service.SimReaderService;
import com.bublinoid.usim.service.SimReaderServiceImpl;

import javax.smartcardio.CardTerminal;
import jnasmartcardio.Smartcardio;

import javax.smartcardio.TerminalFactory;
import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;


public class AppWindow extends JFrame {

    private final JComboBox<CardTerminal> cbReaders = new JComboBox<>();
    private final JButton btnRead = new JButton("Read EFSUME");
    private final JTextArea out = new JTextArea();

    public AppWindow() {
        super("USIM EFSUME Reader");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(900, 650);

        out.setEditable(false);
        out.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Reader:"));
        top.add(cbReaders);

        JButton btnRefresh = new JButton("Refresh");
        top.add(btnRefresh);
        top.add(btnRead);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(out), BorderLayout.CENTER);

        btnRefresh.addActionListener(e -> refreshReaders());
        btnRead.addActionListener(e -> readEfSume());

        refreshReaders();
        setLocationRelativeTo(null);
    }

    private void refreshReaders() {
        cbReaders.removeAllItems();
        try {
            // 1) Try jnasmartcardio (PC/SC via JNA)
            TerminalFactory tf = TerminalFactory.getInstance("PC/SC", null, new Smartcardio());
            List<CardTerminal> list = tf.terminals().list();
            for (CardTerminal t : list) cbReaders.addItem(t);
            out.append("Provider: " + tf.getProvider() + "\n");
            if (list.isEmpty())
                out.append("No PC/SC readers found.\n");
            return;
        } catch (Throwable jnaFail) {
            out.append("JNA2PCSC failed, fallback to default. Cause: " + jnaFail + "\n");
        }
        try {
            // 2) Fallback: SunPCSC (JDK built-in)
            TerminalFactory tf = TerminalFactory.getDefault();
            List<CardTerminal> list = tf.terminals().list();
            for (CardTerminal t : list) cbReaders.addItem(t);
            out.append("Provider: " + tf.getProvider() + "\n");
            if (list.isEmpty())
                out.append("No readers via default provider.\n");
        } catch (Exception e2) {
            var sw = new StringWriter();
            e2.printStackTrace(new PrintWriter(sw));
            out.append("List readers error (default provider):\n" + sw + "\n");
        }
    }

    private void readEfSume() {
        CardTerminal term = (CardTerminal) cbReaders.getSelectedItem();
        if (term == null) {
            out.append("Select a reader.\n");
            return;
        }
        btnRead.setEnabled(false);

        SimReaderService service = new SimReaderServiceImpl();

        new SwingWorker<Void, String>() {
            @Override protected Void doInBackground() {
                SimReaderService.ReadResult res = service.readEfSume(term);
                publish(res.log());
                publish(res.parsedDump());
                return null;
            }
            @Override protected void process(List<String> chunks) {
                chunks.forEach(out::append);
            }
            @Override protected void done() {
                btnRead.setEnabled(true);
            }
        }.execute();
    }
}
