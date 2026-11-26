package gui;

import asc.AcsScheduler;
import core.Process;
import core.ProcessMetrics;
import core.QueueSnapshot;
import core.ScheduleEvent;
import core.SimulationResult;
import shared.MetricsCalculator;
import srtf.SrtfScheduler;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

/** Main Swing dashboard. Scheduling is delegated to the existing scheduler classes. */
public class MainFrame extends JFrame {
    private static final int SPACE_1 = 4, SPACE_2 = 8, SPACE_3 = 12, SPACE_4 = 16, PAGE_GUTTER = 30;

    static final Color BG = new Color(8, 13, 11), PANEL = new Color(17, 28, 22), ELEV = new Color(23, 37, 29);
    static final Color GREEN = new Color(0, 230, 118), SOFT = new Color(105, 240, 174), TEXT = new Color(232, 245, 236);
    static final Color SUB = new Color(145, 166, 154), MUTED = new Color(99, 119, 107), BORDER = new Color(32, 55, 42);
    static final Color RED = new Color(255, 82, 82), YELLOW = new Color(255, 213, 79);

    private final CardLayout pages = new CardLayout();
    private final JPanel content = new JPanel(pages);
    private final List<Process> inputs = new ArrayList<>();
    private String algorithm = "SRTF";
    private int cs = 0, quantum = 3, aging = 4;
    private SimulationResult result;
    private List<Process> completedInputs = Collections.emptyList();
    private MetricsCalculator metrics;
    private String currentPage = "Dashboard";
    private JLabel pageHeading;
    private JLabel pageDescription;
    private final JLabel status = new JLabel("  READY");
    private final Map<String, JButton> navigation = new LinkedHashMap<>();
    private final Dashboard dashboard = new Dashboard();
    private final Setup setup = new Setup();
    private final Results results = new Results();
    private final Analysis analysis = new Analysis();
    private final Simulation simulation = new Simulation();

    static void configureThemeDefaults() {
        UIManager.put("Panel.background", PANEL);
        UIManager.put("OptionPane.background", PANEL);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("Button.background", ELEV);
        UIManager.put("Button.foreground", TEXT);
        UIManager.put("Button.select", new Color(22, 59, 39));
        UIManager.put("TextField.background", ELEV);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextField.caretForeground", SOFT);
        UIManager.put("Spinner.background", ELEV);
        UIManager.put("Spinner.foreground", TEXT);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("ScrollBar.background", BG);
        UIManager.put("ScrollBar.thumb", new Color(53, 78, 61));
        UIManager.put("ScrollBar.track", BG);
        UIManager.put("Table.background", PANEL);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("Table.selectionBackground", new Color(22, 59, 39));
        UIManager.put("Table.selectionForeground", TEXT);
    }

    public MainFrame() {
        super("CLUSTER");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 680));
        setSize(1400, 900);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout());
        add(sidebar(), BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(BG);
        main.add(header(), BorderLayout.NORTH);

        content.setBackground(BG);
        content.add(dashboard, "Dashboard");
        content.add(setup, "New Simulation");
        content.add(results, "Simulation Results");
        content.add(analysis, "Scheduling Analysis");
        content.add(simulation, "Simulation");

        main.add(content, BorderLayout.CENTER);
        add(main, BorderLayout.CENTER);

        showPage("Dashboard");
        setup.refresh();
        dashboard.refresh();
    }

    private JPanel sidebar() {
        JPanel s = new JPanel();
        s.setBackground(new Color(11, 19, 14));
        s.setPreferredSize(new Dimension(245, 1));
        s.setBorder(new MatteBorder(0, 0, 0, 1, BORDER));
        s.setLayout(new BoxLayout(s, BoxLayout.Y_AXIS));

        JPanel brand = new JPanel(new BorderLayout(12, 0));
        brand.setOpaque(false);
        brand.setBorder(new EmptyBorder(25, 20, 30, 16));

        JLabel mark = label("▦", new Font("Dialog", 1, 25), GREEN);
        mark.setHorizontalAlignment(0);
        mark.setPreferredSize(new Dimension(42, 42));
        mark.setOpaque(true);
        mark.setBackground(ELEV);
        mark.setBorder(new LineBorder(BORDER, 1, true));

        JPanel name = new JPanel();
        name.setOpaque(false);
        name.setLayout(new BoxLayout(name, BoxLayout.Y_AXIS));
        name.add(label("CLUSTER", new Font("Dialog", 1, 19), TEXT));
        name.add(label("<html>CPU SCHEDULING<br>SIMULATOR</html>", mono(9), MUTED));

        brand.add(mark, BorderLayout.WEST);
        brand.add(name, BorderLayout.CENTER);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, brand.getPreferredSize().height));
        s.add(brand);

        JPanel section = new JPanel(new BorderLayout());
        section.setOpaque(false);
        section.setBorder(new EmptyBorder(0, 19, 0, 16));
        section.add(label("WORKSPACE", mono(10), SUB), BorderLayout.WEST);
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, section.getPreferredSize().height));
        s.add(section);
        s.add(Box.createVerticalStrut(9));

        nav(s, "Dashboard", "⌂");
        nav(s, "New Simulation", "＋");
        nav(s, "Simulation Results", "▤");
        nav(s, "Scheduling Analysis", "⌁");
        s.add(Box.createVerticalGlue());

        JPanel foot = new JPanel();
        foot.setOpaque(false);
        foot.setLayout(new BoxLayout(foot, BoxLayout.Y_AXIS));
        foot.setBorder(new EmptyBorder(14, 11, 20, 12));
        foot.setAlignmentX(Component.LEFT_ALIGNMENT);
        foot.add(label("SYSTEM STATUS", mono(9), MUTED));
        foot.add(Box.createVerticalStrut(8));

        JLabel ready = label("●  ONLINE", new Font("Dialog", Font.PLAIN, 12), SOFT);
        foot.add(ready);
        foot.add(Box.createVerticalStrut(SPACE_3));
        foot.add(label("<html>CS241 ·<br>OPERATING SYSTEM</html>", new Font("Dialog", Font.PLAIN, 10), SUB));
        foot.setMaximumSize(new Dimension(Integer.MAX_VALUE, foot.getPreferredSize().height));
        s.add(foot);
        return s;
    }

    private void nav(JPanel s, String title, String icon) {
        JButton b = navButton(icon + "   " + title);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setFont(new Font("Dialog", 0, 13));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        b.setPreferredSize(new Dimension(208, 44));

        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(0, 10, 0, 10));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        row.add(b, BorderLayout.CENTER);

        b.addActionListener(e -> showPage(title));
        navigation.put(title, b);
        s.add(row);
        s.add(Box.createVerticalStrut(4));
    }

    private JPanel header() {
        JPanel h = new JPanel(new BorderLayout());
        h.setOpaque(false);
        h.setBorder(new EmptyBorder(20, 30, 18, 30));

        JPanel l = new JPanel();
        l.setOpaque(false);
        l.setLayout(new BoxLayout(l, BoxLayout.Y_AXIS));
        pageHeading = label(currentPage, new Font("Dialog", 1, 20), TEXT);
        pageDescription = label(pageDescriptionFor(currentPage), new Font("Dialog", 0, 12), SUB);
        l.add(pageHeading);
        l.add(pageDescription);

        h.add(l, BorderLayout.WEST);
        JPanel r = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        r.setOpaque(false);

        status.setFont(mono(10));
        status.setForeground(SOFT);
        status.setBorder(new CompoundBorder(new LineBorder(BORDER, 1, true), new EmptyBorder(8, 10, 8, 10)));
        r.add(status);

        JLabel theme = label("◐  DARK MODE", mono(10), SUB);
        theme.setBorder(new CompoundBorder(new LineBorder(BORDER, 1, true), new EmptyBorder(8, 10, 8, 10)));
        r.add(theme);

        h.add(r, BorderLayout.EAST);
        return h;
    }

    private static String pageDescriptionFor(String page) {
        switch (page) {
            case "Dashboard":
                return "Monitor workloads and performance.";
            case "New Simulation":
                return "Scheduler and process settings.";
            case "Simulation":
                return "Inspect timeline events and queue snapshots.";
            case "Simulation Results":
                return "Metrics from the latest scheduler run.";
            case "Scheduling Analysis":
                return "Explore measured performance across configurations.";
            default:
                return "CPU scheduling workspace.";
        }
    }

    private void showPage(String page) {
        currentPage = page;
        pageHeading.setText(page);
        pageDescription.setText(pageDescriptionFor(page));
        pages.show(content, page);
        navigation.forEach((name, button) -> ((StyledButton) button).setActive(name.equals(page)));
    }

    private void startSetup(String algo) {
        algorithm = algo;
        setup.setAlgorithm(algo);
        showPage("New Simulation");
    }

    private void runSimulation() {
        String error = validateInputs();
        if (error != null) {
            setup.errorLabel.setText(error);
            return;
        }

        final List<Process> copy = new ArrayList<>();
        for (Process p : inputs) {
            copy.add(new Process(p.getProcessId(), p.getArrivalTime(), p.getBurstTime(), p.getPriority()));
        }

        final String selected = algorithm;
        final int q = quantum, c = cs, a = aging;
        setup.run.setEnabled(false);
        status.setText("  RUNNING");

        new SwingWorker<SimulationResult, Void>() {
            protected SimulationResult doInBackground() {
                return selected.equals("ACS") ? new AcsScheduler(q, c, a).run(copy) : new SrtfScheduler().schedule(copy, c);
            }

            protected void done() {
                setup.run.setEnabled(true);
                try {
                    result = get();
                    completedInputs = copy;
                    metrics = new MetricsCalculator(completedInputs, result);
                    metrics.calculateAll();
                    results.refresh();
                    analysis.refresh();
                    simulation.load();
                    dashboard.refresh();
                    status.setText("  COMPLETE");
                    showPage("Simulation");
                } catch (Exception ex) {
                    status.setText("  READY");
                    showStyledNotice("Simulation failed", ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage());
                }
            }
        }.execute();
    }

    private String validateInputs() {
        if (cs < 0) return "Context switch time cannot be negative.";
        if ("ACS".equals(algorithm)) {
            if (quantum <= 0) return "Time quantum must be a positive integer.";
            if (aging <= 0) return "Aging interval must be a positive integer.";
        }
        if (inputs.isEmpty()) return "Add at least one process before running a simulation.";

        Set<String> ids = new HashSet<>();
        for (Process p : inputs) {
            String id = p.getProcessId().trim();
            if (id.isEmpty()) return "Process IDs cannot be empty.";
            if (!ids.add(id.toLowerCase(Locale.ROOT))) return "Process IDs must be unique.";
            if (p.getArrivalTime() < 0) return id + ": arrival time must be non-negative.";
            if (p.getBurstTime() <= 0) return id + ": burst time must be positive.";
            if (p.getPriority() < 0) return id + ": priority must be zero or greater.";
        }
        return null;
    }

    private JDialog newStyledDialog(String title) {
        JDialog dialog = new JDialog(this, title, true);
        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.getContentPane().setBackground(PANEL);
        dialog.getRootPane().setBorder(new LineBorder(BORDER, 1));
        dialog.setResizable(false);
        return dialog;
    }

    private boolean confirmAction(String title, String detail, String action) {
        JDialog dialog = newStyledDialog(title);
        JPanel root = new JPanel(new BorderLayout(SPACE_3, SPACE_3));
        root.setBackground(PANEL);
        root.setBorder(new EmptyBorder(20, 22, 18, 22));
        root.add(label(title.toUpperCase(Locale.ROOT), new Font("Dialog", Font.BOLD, 17), TEXT), BorderLayout.NORTH);

        JPanel message = card();
        message.add(label(detail, new Font("Dialog", Font.PLAIN, 13), SUB));
        root.add(message, BorderLayout.CENTER);

        boolean[] confirmed = {false};
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, SPACE_2, 0));
        actions.setOpaque(false);
        JButton cancel = secondary("CANCEL"), confirm = destructive(action);
        actions.add(cancel);
        actions.add(confirm);
        root.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(root);

        cancel.addActionListener(e -> dialog.dispose());
        confirm.addActionListener(e -> {
            confirmed[0] = true;
            dialog.dispose();
        });
        dialog.getRootPane().setDefaultButton(cancel);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(420, 170));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
        return confirmed[0];
    }

    private void showStyledNotice(String title, String message) {
        JDialog dialog = newStyledDialog(title);
        JPanel root = new JPanel(new BorderLayout(SPACE_3, SPACE_3));
        root.setBackground(PANEL);
        root.setBorder(new EmptyBorder(20, 22, 18, 22));
        root.add(label(title.toUpperCase(Locale.ROOT), new Font("Dialog", Font.BOLD, 17), TEXT), BorderLayout.NORTH);

        JPanel body = card();
        body.add(label(message, new Font("Dialog", Font.PLAIN, 13), SUB));
        root.add(body, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        JButton ok = primary("OK");
        actions.add(ok);
        root.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(root);

        ok.addActionListener(e -> dialog.dispose());
        dialog.getRootPane().setDefaultButton(ok);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(420, 160));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // ------------------------------------------------------------------
    // Dashboard page
    // ------------------------------------------------------------------
    private class Dashboard extends JPanel {
        private final JPanel statRow = new JPanel(new GridLayout(1, 4, 12, 0));
        private final JLabel recentSummary = label("No simulation recorded in this session yet.", new Font("Dialog", Font.PLAIN, 13), SUB);

        Dashboard() {
            super(new BorderLayout());
            setOpaque(false);
            JPanel body = pageBody();

            body.add(sectionTitle("CONTROL CENTER", "Simulate, monitor, and analyze intelligent CPU scheduling strategies."));
            body.add(Box.createVerticalStrut(23));

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
            actions.setOpaque(false);

            JButton go = primary("＋  NEW SIMULATION");
            go.addActionListener(e -> startSetup("SRTF"));
            actions.add(go);

            JButton view = secondary("VIEW LAST RESULTS");
            view.addActionListener(e -> {
                if (result != null) showPage("Simulation Results");
            });
            actions.add(view);
            body.add(actions);

            body.add(Box.createVerticalStrut(24));
            body.add(label("LIVE OVERVIEW", mono(11), SUB));
            body.add(Box.createVerticalStrut(10));
            statRow.setOpaque(false);
            body.add(statRow);

            body.add(Box.createVerticalStrut(24));
            body.add(label("SCHEDULING ALGORITHMS", mono(11), SUB));
            body.add(Box.createVerticalStrut(10));

            JPanel cards = new JPanel(new GridLayout(1, 2, 14, 0));
            cards.setOpaque(false);
            cards.add(algoCard("Preemptive Shortest Job First", "SRTF", "Continuously selects the ready process with the least remaining execution time.", "PREEMPTIVE  ·  SHORTEST REMAINING TIME"));
            cards.add(algoCard("Adaptive Container Scheduler", "ACS", "Round Robin entry tier, priority-based execution, and aging for long waits.", "ROUND ROBIN  ·  PRIORITY  ·  AGING"));
            body.add(cards);

            body.add(Box.createVerticalStrut(20));
            JPanel note = card();
            note.setLayout(new BorderLayout(0, 9));
            note.add(label("RECENT SIMULATION", mono(10), MUTED), BorderLayout.NORTH);
            note.add(recentSummary, BorderLayout.CENTER);
            body.add(note);

            add(new JScrollPane(body) {
                {
                    setBorder(null);
                    getViewport().setOpaque(false);
                    setOpaque(false);
                }
            }, BorderLayout.CENTER);
            refresh();
        }

        JPanel algoCard(String title, String key, String description, String tags) {
            JPanel c = card();
            c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
            c.add(label(key.equals("ACS") ? "CUSTOM ALGORITHM" : "PREEMPTIVE SCHEDULER", mono(9), key.equals("ACS") ? SOFT : SUB));
            c.add(Box.createVerticalStrut(13));
            c.add(label(title, new Font("Dialog", 1, 19), TEXT));
            c.add(Box.createVerticalStrut(8));
            c.add(wrap(description));
            c.add(Box.createVerticalStrut(15));
            c.add(label(tags, mono(9), MUTED));
            c.add(Box.createVerticalStrut(15));

            JButton b = primary("START WITH " + key + "  →");
            b.addActionListener(e -> startSetup(key));
            c.add(b);
            return c;
        }

        void refresh() {
            if (statRow == null) return;
            statRow.removeAll();
            statRow.add(stat("TOTAL PROCESSES", inputs.size(), "Configured workload"));
            statRow.add(stat("COMPLETED", result == null ? "—" : completedInputs.size(), result == null ? "Run a simulation" : "Latest run"));
            statRow.add(stat("AVG WAITING TIME", metrics == null ? "—" : fmt(metrics.getAverageWaitingTime()), metrics == null ? "No simulation data" : "Time units"));
            statRow.add(stat("AVG TURNAROUND", metrics == null ? "—" : fmt(metrics.getAverageTurnaroundTime()), metrics == null ? "No simulation data" : "Time units"));
            recentSummary.setText(result == null
                    ? "No simulation recorded in this session yet."
                    : algorithm + " · " + completedInputs.size() + " processes · " + fmt(metrics.getAverageWaitingTime()) + " average wait · " + fmt(metrics.getAverageTurnaroundTime()) + " average turnaround");
            statRow.revalidate();
            statRow.repaint();
        }
    }

    // ------------------------------------------------------------------
    // Setup page (New Simulation)
    // ------------------------------------------------------------------
    private class Setup extends JPanel {
        final DefaultTableModel model = new DefaultTableModel(new Object[]{"PROCESS ID", "ARRIVAL", "BURST", "PRIORITY"}, 0) {
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        final JTable table = new JTable(model);
        final JButton run = primary("▶  RUN SIMULATION");
        final JLabel algoLabel = label("", mono(10), SOFT);
        final JSpinner csSpin = spinner(0), qSpin = spinner(3), aSpin = spinner(4);
        final JPanel algoCards = new JPanel(new GridLayout(1, 2, 10, 0));
        final JPanel optionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 8));
        final Map<String, JPanel> algorithmCardMap = new LinkedHashMap<>();
        final JLabel errorLabel = label("", new Font("Dialog", 0, 12), RED);

        Setup() {
            super(new BorderLayout());
            setOpaque(false);
            JPanel b = pageBody();

            b.add(sectionTitle("WORKLOAD SETUP", "Choose a scheduler and define process inputs."));
            b.add(Box.createVerticalStrut(SPACE_4));

            b.add(label("SELECT ALGORITHM", mono(11), SUB));
            b.add(Box.createVerticalStrut(9));
            algoCards.setOpaque(false);
            algoCards.add(selectCard("Preemptive SJF", "SRTF", "Shortest remaining time first"));
            algoCards.add(selectCard("Adaptive Container Scheduler", "ACS", "Round Robin + priority with aging"));
            b.add(algoCards);

            b.add(Box.createVerticalStrut(15));
            JPanel cfg = card();
            cfg.setLayout(new BorderLayout());
            cfg.add(label("SCHEDULER CONFIGURATION", mono(10), SUB), BorderLayout.NORTH);
            optionRow.setOpaque(false);
            styleSpinner(csSpin);
            styleSpinner(qSpin);
            styleSpinner(aSpin);
            optionRow.add(field("Context switch", csSpin));
            optionRow.add(field("Time quantum", qSpin));
            optionRow.add(field("Aging interval", aSpin));
            cfg.add(optionRow, BorderLayout.CENTER);
            b.add(cfg);

            b.add(Box.createVerticalStrut(17));
            JPanel procHead = new JPanel(new BorderLayout());
            procHead.setOpaque(false);
            procHead.add(label("PROCESS EDITOR", mono(11), SUB), BorderLayout.WEST);

            JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            btns.setOpaque(false);
            JButton sample = secondary("LOAD SAMPLE"), add = secondary("＋ ADD"), edit = secondary("EDIT"), del = destructive("DELETE"), clear = destructive("CLEAR");
            btns.add(sample);
            btns.add(add);
            btns.add(edit);
            btns.add(del);
            btns.add(clear);
            procHead.add(btns, BorderLayout.EAST);
            b.add(procHead);
            b.add(Box.createVerticalStrut(9));

            styleTable(table);
            JScrollPane sc = themedScroll(table);
            sc.setPreferredSize(new Dimension(750, 185));
            b.add(sc);
            b.add(Box.createVerticalStrut(12));

            JPanel bottom = new JPanel(new BorderLayout(12, 0));
            bottom.setOpaque(false);
            JPanel labels = new JPanel();
            labels.setOpaque(false);
            labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
            labels.add(algoLabel);
            labels.add(errorLabel);
            bottom.add(labels, BorderLayout.WEST);

            run.addActionListener(e -> {
                String configError = readConfiguration();
                if (configError != null) {
                    errorLabel.setText(configError);
                    return;
                }
                errorLabel.setText(" ");
                runSimulation();
            });
            bottom.add(run, BorderLayout.EAST);
            b.add(bottom);

            sample.addActionListener(e -> {
                inputs.clear();
                inputs.add(new Process("P1", 0, 8, 2));
                inputs.add(new Process("P2", 1, 4, 1));
                inputs.add(new Process("P3", 2, 2, 3));
                inputs.add(new Process("P4", 3, 1, 2));
                refresh();
            });

            add.addActionListener(e -> editProcess(null));

            edit.addActionListener(e -> {
                int i = table.getSelectedRow();
                if (i >= 0) editProcess(inputs.get(table.convertRowIndexToModel(i)));
            });

            del.addActionListener(e -> {
                int i = table.getSelectedRow();
                if (i >= 0) {
                    int modelRow = table.convertRowIndexToModel(i);
                    Process selected = inputs.get(modelRow);
                    if (confirmAction("Delete process", "Remove " + selected.getProcessId() + " from this workload?", "DELETE")) {
                        inputs.remove(modelRow);
                        refresh();
                        dashboard.refresh();
                    }
                }
            });

            clear.addActionListener(e -> {
                if (!inputs.isEmpty() && confirmAction("Clear process list", "Remove all " + inputs.size() + " configured processes?", "CLEAR ALL")) {
                    inputs.clear();
                    refresh();
                    dashboard.refresh();
                }
            });

            add(new JScrollPane(b) {
                {
                    setBorder(null);
                    getViewport().setOpaque(false);
                    setOpaque(false);
                }
            }, BorderLayout.CENTER);
            setAlgorithm("SRTF");
            refresh();
        }

        JPanel selectCard(String title, String key, String desc) {
            JPanel p = card();
            algorithmCardMap.put(key, p);
            p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
            p.add(label(key, mono(10), SOFT));
            p.add(Box.createVerticalStrut(8));
            p.add(label(title, new Font("Dialog", 1, 15), TEXT));
            p.add(label(desc, new Font("Dialog", 0, 12), SUB));

            JButton x = secondary("SELECT " + key);
            x.setAlignmentX(LEFT_ALIGNMENT);
            x.addActionListener(e -> setAlgorithm(key));
            p.add(Box.createVerticalStrut(10));
            p.add(x);
            return p;
        }

        void setAlgorithm(String a) {
            algorithm = a;
            algoLabel.setText("SELECTED  /  " + a);
            qSpin.setEnabled(true);
            aSpin.setEnabled(true);
            algorithmCardMap.forEach((key, p) -> {
                boolean active = key.equals(a);
                p.setBorder(new CompoundBorder(new LineBorder(active ? new Color(0, 145, 76) : BORDER, 1, true), new EmptyBorder(16, 17, 16, 17)));
                p.setBackground(active ? new Color(19, 36, 26) : PANEL);
            });
        }

        String readConfiguration() {
            try {
                csSpin.commitEdit();
                if ("ACS".equals(algorithm)) {
                    qSpin.commitEdit();
                    aSpin.commitEdit();
                }
            } catch (java.text.ParseException | IllegalArgumentException ex) {
                return "Enter whole-number scheduler settings within the allowed range.";
            }

            cs = ((Number) csSpin.getValue()).intValue();
            if ("ACS".equals(algorithm)) {
                quantum = ((Number) qSpin.getValue()).intValue();
                aging = ((Number) aSpin.getValue()).intValue();
            }
            return validateInputs();
        }

        void refresh() {
            model.setRowCount(0);
            for (Process p : inputs) {
                model.addRow(new Object[]{p.getProcessId(), p.getArrivalTime(), p.getBurstTime(), p.getPriority()});
            }
            String issue = validateInputs();
            errorLabel.setText(issue == null ? " " : issue);
        }

        void editProcess(Process old) {
            Process edited = showProcessDialog(old);
            if (edited != null) {
                if (old == null) inputs.add(edited);
                else inputs.set(inputs.indexOf(old), edited);
                refresh();
                dashboard.refresh();
            }
        }

        private Process showProcessDialog(Process old) {
            boolean adding = old == null;
            JDialog dialog = newStyledDialog(adding ? "Add process" : "Edit process");

            JPanel root = new JPanel(new BorderLayout(SPACE_3, SPACE_3));
            root.setBackground(PANEL);
            root.setBorder(new EmptyBorder(20, 22, 18, 22));

            JPanel heading = new JPanel();
            heading.setOpaque(false);
            heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
            heading.add(label(adding ? "ADD PROCESS" : "EDIT PROCESS", new Font("Dialog", Font.BOLD, 18), TEXT));
            heading.add(Box.createVerticalStrut(SPACE_1));
            heading.add(label("Define the process inputs for this simulation.", new Font("Dialog", Font.PLAIN, 12), SUB));
            root.add(heading, BorderLayout.NORTH);

            JTextField id = new JTextField(adding ? "P" + (inputs.size() + 1) : old.getProcessId());
            JSpinner arrival = spinner(adding ? 0 : old.getArrivalTime()),
                    burst = spinner(adding ? 1 : old.getBurstTime()),
                    priority = spinner(adding ? 1 : old.getPriority());
            for (JSpinner field : Arrays.asList(arrival, burst, priority)) {
                field.setPreferredSize(new Dimension(280, 32));
                styleSpinner(field);
            }
            id.setPreferredSize(new Dimension(280, 32));
            styleInput(id);

            JPanel form = new JPanel(new GridBagLayout());
            form.setOpaque(false);
            String[] captions = {"Process ID", "Arrival time", "Burst time", "Initial priority"};
            JComponent[] fields = {id, arrival, burst, priority};
            for (int row = 0; row < captions.length; row++) {
                GridBagConstraints lc = new GridBagConstraints();
                lc.gridx = 0;
                lc.gridy = row;
                lc.weightx = 0;
                lc.anchor = GridBagConstraints.LINE_START;
                lc.insets = new Insets(SPACE_2, 0, SPACE_2, SPACE_3);
                form.add(dialogLabel(captions[row]), lc);

                GridBagConstraints fc = new GridBagConstraints();
                fc.gridx = 1;
                fc.gridy = row;
                fc.weightx = 1;
                fc.fill = GridBagConstraints.HORIZONTAL;
                fc.insets = new Insets(SPACE_2, 0, SPACE_2, 0);
                form.add(fields[row], fc);
            }
            root.add(form, BorderLayout.CENTER);

            JLabel validation = label(" ", new Font("Dialog", Font.PLAIN, 12), RED);
            JPanel footer = new JPanel(new BorderLayout());
            footer.setOpaque(false);
            footer.add(validation, BorderLayout.WEST);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, SPACE_2, 0));
            actions.setOpaque(false);
            JButton cancel = secondary("CANCEL"), ok = primary("OK");
            actions.add(cancel);
            actions.add(ok);
            footer.add(actions, BorderLayout.EAST);
            root.add(footer, BorderLayout.SOUTH);
            dialog.setContentPane(root);

            final Process[] accepted = {null};
            cancel.addActionListener(e -> dialog.dispose());
            ok.addActionListener(e -> {
                String pid = id.getText().trim();
                if (pid.isEmpty()) {
                    validation.setText("Enter a process ID.");
                    id.requestFocusInWindow();
                    return;
                }
                if ((Integer) burst.getValue() <= 0) {
                    validation.setText("Burst time must be positive.");
                    burst.requestFocusInWindow();
                    return;
                }
                for (Process p : inputs) {
                    if (p != old && p.getProcessId().equalsIgnoreCase(pid)) {
                        validation.setText("That process ID is already in use.");
                        id.requestFocusInWindow();
                        return;
                    }
                }
                accepted[0] = new Process(pid, (Integer) arrival.getValue(), (Integer) burst.getValue(), (Integer) priority.getValue());
                dialog.dispose();
            });

            dialog.getRootPane().setDefaultButton(ok);
            dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
            dialog.pack();
            dialog.setMinimumSize(new Dimension(430, 340));
            dialog.setLocationRelativeTo(MainFrame.this);
            SwingUtilities.invokeLater(id::requestFocusInWindow);
            dialog.setVisible(true);
            return accepted[0];
        }
    }

    // ------------------------------------------------------------------
    // Simulation page (timeline playback)
    // ------------------------------------------------------------------
    private class Simulation extends JPanel {
        private final GanttChartPanel gantt = new GanttChartPanel();
        private final JLabel timeLabel = label("TIME  0", mono(12), SOFT),
                running = label("CPU  ·  —", mono(12), TEXT),
                event = label("No simulation loaded", new Font("Dialog", 0, 13), SUB);
        private final DefaultListModel<String> t1 = new DefaultListModel<>(), t2 = new DefaultListModel<>();
        private final JList<String> l1 = new JList<>(t1), l2 = new JList<>(t2);
        private final JSlider scrub = new JSlider();
        private final JSlider speed = new JSlider(1, 10, 5);
        private javax.swing.Timer timer;
        private int index = 0;

        Simulation() {
            super(new BorderLayout());
            setOpaque(false);
            JPanel b = pageBody();

            b.add(sectionTitle("TIMELINE PLAYBACK", "Step through recorded scheduler decisions."));
            b.add(Box.createVerticalStrut(SPACE_4));
            styleSlider(scrub);
            styleSlider(speed);

            JPanel control = card();
            control.setLayout(new BorderLayout(12, 0));
            JPanel bs = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            bs.setOpaque(false);
            JButton back = secondary("◀ STEP"), play = primary("▶  PLAY"), pause = secondary("Ⅱ PAUSE"), next = secondary("STEP ▶");
            bs.add(back);
            bs.add(play);
            bs.add(pause);
            bs.add(next);
            control.add(bs, BorderLayout.WEST);

            JPanel sp = new JPanel(new BorderLayout());
            sp.setOpaque(false);
            sp.add(label("PLAYBACK SPEED", mono(9), MUTED), BorderLayout.WEST);
            sp.add(speed, BorderLayout.CENTER);
            control.add(sp, BorderLayout.EAST);
            b.add(control);

            back.addActionListener(e -> step(-1));
            next.addActionListener(e -> step(1));
            pause.addActionListener(e -> stop());
            play.addActionListener(e -> play());
            speed.setOpaque(false);

            b.add(Box.createVerticalStrut(12));
            JPanel meta = new JPanel(new BorderLayout());
            meta.setOpaque(false);
            meta.add(timeLabel, BorderLayout.WEST);
            meta.add(running, BorderLayout.EAST);
            b.add(meta);
            b.add(Box.createVerticalStrut(8));

            JPanel chart = card();
            chart.setLayout(new BorderLayout());
            chart.add(gantt, BorderLayout.CENTER);
            b.add(chart);
            b.add(Box.createVerticalStrut(8));
            b.add(scrub);
            scrub.addChangeListener(e -> {
                if (!scrub.getValueIsAdjusting() && result != null) {
                    index = scrub.getValue();
                    renderSnapshot();
                }
            });

            JPanel queues = new JPanel(new GridLayout(1, 2, 12, 0));
            queues.setOpaque(false);
            queues.add(queueCard("TIER 1  /  ROUND ROBIN", l1, t1));
            queues.add(queueCard("TIER 2  /  PRIORITY + AGING", l2, t2));
            b.add(queues);
            b.add(Box.createVerticalStrut(10));

            JPanel ev = card();
            ev.add(label("SCHEDULER EVENT", mono(9), MUTED));
            ev.add(event);
            b.add(ev);

            add(new JScrollPane(b) {
                {
                    setBorder(null);
                    getViewport().setOpaque(false);
                    setOpaque(false);
                }
            }, BorderLayout.CENTER);
        }

        JPanel queueCard(String title, JList<String> list, DefaultListModel<String> model) {
            JPanel p = card();
            p.setLayout(new BorderLayout(0, 8));
            p.add(label(title, mono(10), SUB), BorderLayout.NORTH);
            list.setBackground(PANEL);
            list.setForeground(TEXT);
            list.setFont(mono(11));
            JScrollPane sp = themedScroll(list);
            sp.setPreferredSize(new Dimension(300, 96));
            p.add(sp);
            return p;
        }

        void load() {
            gantt.setTimeline(result.getTimeline());
            List<QueueSnapshot> s = result.getSnapshots();
            scrub.setMinimum(0);
            scrub.setMaximum(Math.max(0, s.size() - 1));
            index = 0;
            renderSnapshot();
        }

        void renderSnapshot() {
            if (result == null) return;
            List<QueueSnapshot> s = result.getSnapshots();
            if (s.isEmpty()) return;

            index = Math.max(0, Math.min(index, s.size() - 1));
            QueueSnapshot q = s.get(index);
            timeLabel.setText("TIME  " + q.getTime() + " / " + (result.getTimeline().isEmpty() ? 0 : result.getTimeline().get(result.getTimeline().size() - 1).getEndTime()));
            running.setText("CPU  ·  " + q.getRunningProcess());
            t1.clear();
            t2.clear();
            for (String x : q.getTier1Queue()) t1.addElement(x);
            for (String x : q.getTier2Queue()) t2.addElement(x);
            event.setText(describe(q));
            scrub.setValue(index);
            gantt.setCurrentTime(q.getTime());
        }

        String describe(QueueSnapshot q) {
            if (q.getRunningProcess().startsWith("CS")) return "Context switch in progress · " + q.getRunningProcess();
            if ("IDLE".equals(q.getRunningProcess())) return "CPU idle · waiting for the next arrival";
            if ("DONE".equals(q.getRunningProcess())) return "All processes completed";
            if (algorithm.equals("ACS") && q.getTier2Queue().stream().anyMatch(v -> v.startsWith(q.getRunningProcess() + " "))) {
                return "Tier 2 · non-preemptive priority scheduling";
            }
            return "Executing " + q.getRunningProcess() + " · queues reflect the scheduler snapshot";
        }

        void step(int d) {
            stop();
            index += d;
            renderSnapshot();
        }

        void stop() {
            if (timer != null) timer.stop();
            timer = null;
        }

        void play() {
            if (result == null) return;
            stop();
            timer = new javax.swing.Timer(Math.max(70, 1100 - speed.getValue() * 95), e -> {
                if (index >= result.getSnapshots().size() - 1) {
                    stop();
                    return;
                }
                index++;
                renderSnapshot();
            });
            timer.start();
        }
    }

    // ------------------------------------------------------------------
    // Results page
    // ------------------------------------------------------------------
    private class Results extends JPanel {
        final JPanel stats = new JPanel(new GridLayout(1, 4, 10, 0));
        final DefaultTableModel model = new DefaultTableModel(new Object[]{"PROCESS", "ARRIVAL", "BURST", "FINISH", "WAITING", "TURNAROUND", "RESPONSE"}, 0) {
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        final JTable table = new JTable(model);
        final JLabel details = label("Run a simulation to see actual scheduler output.", new Font("Dialog", 0, 13), SUB);

        Results() {
            super(new BorderLayout());
            setOpaque(false);
            JPanel b = pageBody();

            b.add(sectionTitle("RUN SUMMARY", "Review process completion and measured wait metrics."));
            b.add(Box.createVerticalStrut(SPACE_4));
            stats.setOpaque(false);
            b.add(stats);
            b.add(Box.createVerticalStrut(SPACE_4));
            b.add(label("PROCESS METRICS", mono(11), SUB));
            b.add(Box.createVerticalStrut(SPACE_2));

            styleTable(table);
            JScrollPane sc = themedScroll(table);
            sc.setPreferredSize(new Dimension(800, 270));
            b.add(sc);
            b.add(Box.createVerticalStrut(SPACE_3));

            JPanel d = card();
            d.add(label("RUN CONFIGURATION", mono(10), MUTED));
            d.add(details);
            b.add(d);

            add(new JScrollPane(b) {
                {
                    setBorder(null);
                    getViewport().setOpaque(false);
                    setOpaque(false);
                }
            }, BorderLayout.CENTER);
        }

        void refresh() {
            stats.removeAll();
            model.setRowCount(0);
            if (result == null) {
                for (String x : new String[]{"AVG WAITING", "AVG TURNAROUND", "AVG RESPONSE", "TOTAL TIME"}) {
                    stats.add(stat(x, "—", "No simulation data"));
                }
                return;
            }

            stats.add(stat("AVG WAITING", fmt(metrics.getAverageWaitingTime()), "Time units"));
            stats.add(stat("AVG TURNAROUND", fmt(metrics.getAverageTurnaroundTime()), "Time units"));
            stats.add(stat("AVG RESPONSE", fmt(metrics.getAverageResponseTime()), "Time units"));
            int total = result.getTimeline().stream().mapToInt(ScheduleEvent::getEndTime).max().orElse(0);
            stats.add(stat("TOTAL TIME", total, "Time units"));

            for (Process p : completedInputs) {
                ProcessMetrics m = result.getProcessMetrics().get(p.getProcessId());
                if (m != null) {
                    model.addRow(new Object[]{p.getProcessId(), p.getArrivalTime(), p.getBurstTime(), m.getFinishTime(), m.getWaitingTime(), m.getTurnaroundTime(), m.getResponseTime()});
                }
            }

            long switches = result.getTimeline().stream().filter(e -> "CS".equals(e.getEventType())).count();
            int overhead = result.getTimeline().stream().filter(e -> "CS".equals(e.getEventType())).mapToInt(e -> e.getEndTime() - e.getStartTime()).sum();
            details.setText(algorithm + "  ·  " + completedInputs.size() + " processes  ·  " + switches + " context switches  ·  " + overhead + " time units overhead"
                    + (algorithm.equals("ACS") ? "  ·  quantum " + quantum + "  ·  aging " + aging : "  ·  context switch " + cs));
            stats.revalidate();
            stats.repaint();
        }
    }

    // ------------------------------------------------------------------
    // Analysis page
    // ------------------------------------------------------------------
    private class Analysis extends JPanel {
        private final JPanel body = pageBody();
        private final JPanel latest = new JPanel(new GridLayout(1, 3, 10, 0));

        Analysis() {
            super(new BorderLayout());
            setOpaque(false);
            body.add(sectionTitle("PERFORMANCE COMPARISON", "Compare multiple simulation configurations."));
            body.add(Box.createVerticalStrut(SPACE_4));

            JPanel empty = card();
            empty.setLayout(new BoxLayout(empty, BoxLayout.Y_AXIS));
            empty.add(label("COMPARISON DATA", mono(10), SOFT));
            empty.add(Box.createVerticalStrut(SPACE_3));
            empty.add(label("No historical simulations yet", new Font("Dialog", 1, 20), TEXT));
            empty.add(Box.createVerticalStrut(SPACE_2));
            empty.add(wrap("Run multiple configurations to compare waiting, turnaround, response time, context switching, quantum, and ACS demotion trade-offs. This workspace currently has no saved simulation history, so no comparison chart can be shown."));
            empty.add(Box.createVerticalStrut(SPACE_4));

            JButton go = primary("＋  CONFIGURE A SIMULATION");
            go.addActionListener(e -> startSetup("SRTF"));
            empty.add(go);
            body.add(empty);

            body.add(Box.createVerticalStrut(SPACE_4));
            body.add(label("LATEST MEASURED RUN", mono(10), SUB));
            latest.setOpaque(false);
            body.add(latest);

            add(new JScrollPane(body) {
                {
                    setBorder(null);
                    getViewport().setOpaque(false);
                    setOpaque(false);
                }
            }, BorderLayout.CENTER);
            refresh();
        }

        void refresh() {
            latest.removeAll();
            if (result != null) {
                latest.add(stat("WAITING", fmt(metrics.getAverageWaitingTime()), "Average"));
                latest.add(stat("TURNAROUND", fmt(metrics.getAverageTurnaroundTime()), "Average"));
                latest.add(stat("RESPONSE", fmt(metrics.getAverageResponseTime()), "Average"));
            }
            latest.revalidate();
            latest.repaint();
        }
    }

    // ------------------------------------------------------------------
    // Layout helpers
    // ------------------------------------------------------------------
    private static JPanel pageBody() {
        return new PageBody();
    }

    /** A scrollable vertical page column: every section fills the available width and starts at the same left edge. */
    private static final class PageBody extends JPanel implements Scrollable {
        PageBody() {
            super(new LeadingColumnLayout());
            setOpaque(false);
            setBorder(new EmptyBorder(SPACE_2, PAGE_GUTTER, 28, PAGE_GUTTER));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(48, (orientation == SwingConstants.VERTICAL ? visibleRect.height : visibleRect.width) - 48);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private static final class LeadingColumnLayout implements LayoutManager2 {
        @Override
        public void addLayoutComponent(Component component, Object constraints) {
        }

        @Override
        public void addLayoutComponent(String name, Component component) {
        }

        @Override
        public void removeLayoutComponent(Component component) {
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            return measure(parent, false);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return measure(parent, true);
        }

        private Dimension measure(Container parent, boolean minimum) {
            synchronized (parent.getTreeLock()) {
                Insets in = parent.getInsets();
                int width = 0, height = 0;
                for (Component c : parent.getComponents()) {
                    if (!c.isVisible()) continue;
                    Dimension d = minimum ? c.getMinimumSize() : c.getPreferredSize();
                    width = Math.max(width, d.width);
                    height += d.height;
                }
                return new Dimension(width + in.left + in.right, height + in.top + in.bottom);
            }
        }

        @Override
        public Dimension maximumLayoutSize(Container parent) {
            return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
        }

        @Override
        public float getLayoutAlignmentX(Container target) {
            return 0f;
        }

        @Override
        public float getLayoutAlignmentY(Container target) {
            return 0f;
        }

        @Override
        public void invalidateLayout(Container target) {
        }

        @Override
        public void layoutContainer(Container parent) {
            synchronized (parent.getTreeLock()) {
                Insets in = parent.getInsets();
                int width = Math.max(0, parent.getWidth() - in.left - in.right);
                int y = in.top;
                for (Component c : parent.getComponents()) {
                    if (!c.isVisible()) continue;
                    Dimension d = c.getPreferredSize();
                    c.setBounds(in.left, y, width, d.height);
                    y += d.height;
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Component factories
    // ------------------------------------------------------------------
    private static JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(PANEL);
        p.setBorder(new CompoundBorder(new LineBorder(BORDER, 1, true), new EmptyBorder(16, 17, 16, 17)));
        return p;
    }

    private static JPanel stat(String title, Object value, String caption) {
        JPanel p = card();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.add(label(title, mono(9), MUTED));
        p.add(Box.createVerticalStrut(9));
        p.add(label(String.valueOf(value), mono(24), TEXT));
        p.add(Box.createVerticalStrut(5));
        p.add(label(caption, new Font("Dialog", 0, 11), SUB));
        return p;
    }

    private static JPanel sectionTitle(String title, String desc) {
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));

        JLabel heading = label(title, new Font("Dialog", 1, 26), TEXT), description = label(desc, new Font("Dialog", 0, 13), SUB);
        heading.setHorizontalAlignment(SwingConstants.LEFT);
        description.setHorizontalAlignment(SwingConstants.LEFT);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        description.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(heading);
        stack.add(Box.createVerticalStrut(5));
        stack.add(description);

        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(stack, BorderLayout.WEST);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, stack.getPreferredSize().height));
        return p;
    }

    private static JLabel label(String s, Font f, Color c) {
        JLabel l = new JLabel(s);
        l.setFont(f);
        l.setForeground(c);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setHorizontalAlignment(SwingConstants.LEFT);
        l.setMaximumSize(new Dimension(Integer.MAX_VALUE, l.getPreferredSize().height));
        return l;
    }

    private static JLabel wrap(String s) {
        JLabel l = label("<html><div style='width:390px'>" + s + "</div></html>", new Font("Dialog", 0, 12), SUB);
        return l;
    }

    private static Font mono(int size) {
        return new Font("Monospaced", Font.PLAIN, Math.max(12, size));
    }

    // ------------------------------------------------------------------
    // Styled button
    // ------------------------------------------------------------------
    private enum ButtonKind {PRIMARY, SECONDARY, DESTRUCTIVE, NAV}

    private static class StyledButton extends JButton {
        private final ButtonKind kind;
        private boolean active;

        StyledButton(String text, ButtonKind kind) {
            super(text);
            this.kind = kind;
            setFont(kind == ButtonKind.NAV ? new Font("Dialog", Font.PLAIN, 13) : mono(11));
            setForeground(kind == ButtonKind.PRIMARY ? new Color(4, 20, 12) : kind == ButtonKind.DESTRUCTIVE ? new Color(255, 170, 170) : TEXT);
            setMargin(new Insets(kind == ButtonKind.NAV ? 0 : 9, kind == ButtonKind.NAV ? 15 : 12, kind == ButtonKind.NAV ? 0 : 9, 12));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setRolloverEnabled(true);
        }

        void setActive(boolean value) {
            active = value;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D d = (Graphics2D) g.create();
            d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            ButtonModel m = getModel();
            Color fill;

            if (!isEnabled()) fill = new Color(31, 43, 36);
            else if (kind == ButtonKind.PRIMARY) fill = m.isPressed() ? new Color(0, 180, 92) : m.isRollover() ? new Color(105, 240, 174) : GREEN;
            else if (kind == ButtonKind.DESTRUCTIVE) fill = m.isRollover() ? new Color(75, 35, 38) : new Color(45, 27, 29);
            else if (kind == ButtonKind.NAV) fill = active ? new Color(19, 48, 32) : m.isRollover() ? new Color(19, 34, 25) : new Color(11, 19, 14);
            else fill = m.isPressed() ? new Color(18, 48, 30) : m.isRollover() ? new Color(34, 57, 42) : ELEV;

            d.setColor(fill);
            d.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, kind == ButtonKind.NAV ? 9 : 8, kind == ButtonKind.NAV ? 9 : 8);

            if (kind == ButtonKind.NAV && active) {
                d.setColor(GREEN);
                d.fillRoundRect(0, 5, 3, getHeight() - 10, 3, 3);
            }

            d.setStroke(new BasicStroke(isFocusOwner() ? 1.7f : 1f));
            d.setColor(isFocusOwner() ? SOFT : kind == ButtonKind.DESTRUCTIVE ? new Color(110, 57, 59) : kind == ButtonKind.NAV && active ? new Color(36, 91, 55) : BORDER);
            d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, kind == ButtonKind.NAV ? 9 : 8, kind == ButtonKind.NAV ? 9 : 8);
            d.dispose();

            setForeground(!isEnabled() ? new Color(139, 153, 144)
                    : kind == ButtonKind.PRIMARY ? new Color(4, 20, 12)
                    : kind == ButtonKind.DESTRUCTIVE ? new Color(255, 184, 184)
                    : kind == ButtonKind.NAV && active ? SOFT
                    : kind == ButtonKind.NAV ? SUB
                    : TEXT);
            super.paintComponent(g);
        }
    }

    private static JButton navButton(String s) {
        return new StyledButton(s, ButtonKind.NAV);
    }

    private static JButton primary(String s) {
        return new StyledButton(s, ButtonKind.PRIMARY);
    }

    private static JButton secondary(String s) {
        return new StyledButton(s, ButtonKind.SECONDARY);
    }

    private static JButton destructive(String s) {
        return new StyledButton(s, ButtonKind.DESTRUCTIVE);
    }

    // ------------------------------------------------------------------
    // Input styling
    // ------------------------------------------------------------------
    private static JSpinner spinner(int v) {
        JSpinner s = new JSpinner(new SpinnerNumberModel(v, 0, 100000, 1));
        s.setPreferredSize(new Dimension(94, 30));
        return s;
    }

    private static JPanel field(String title, JSpinner input) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        p.add(label(title, new Font("Dialog", 0, 12), SUB), BorderLayout.WEST);
        p.add(input, BorderLayout.EAST);
        return p;
    }

    private static JLabel dialogLabel(String text) {
        JLabel l = label(text, new Font("Dialog", Font.PLAIN, 13), TEXT);
        return l;
    }

    private static void styleInput(JTextField f) {
        f.setBackground(ELEV);
        f.setForeground(TEXT);
        f.setCaretColor(SOFT);
        f.setSelectionColor(new Color(31, 83, 53));
        f.setBorder(new CompoundBorder(new LineBorder(BORDER, 1, true), new EmptyBorder(5, 8, 5, 8)));
        f.setFont(new Font("Dialog", Font.PLAIN, 13));
    }

    private static void styleSpinner(JSpinner s) {
        s.setUI(new javax.swing.plaf.basic.BasicSpinnerUI());
        s.setOpaque(false);
        s.setBackground(ELEV);
        s.setForeground(TEXT);
        s.setBorder(new LineBorder(BORDER, 1, true));

        JComponent editor = s.getEditor();
        if (editor instanceof JSpinner.DefaultEditor) {
            JTextField f = ((JSpinner.DefaultEditor) editor).getTextField();
            styleInput(f);
        }

        for (Component child : s.getComponents()) {
            if (child instanceof AbstractButton) {
                AbstractButton b = (AbstractButton) child;
                b.setBackground(ELEV);
                b.setForeground(SOFT);
                b.setBorder(new EmptyBorder(0, 5, 0, 5));
                b.setOpaque(true);
                b.setFocusPainted(false);
            }
        }
    }

    private static class AccentSliderUI extends javax.swing.plaf.basic.BasicSliderUI {
        AccentSliderUI(JSlider slider) {
            super(slider);
        }

        @Override
        protected Dimension getThumbSize() {
            return new Dimension(14, 16);
        }

        @Override
        public void paintTrack(Graphics g) {
            Graphics2D d = (Graphics2D) g.create();
            d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            d.setColor(BORDER);
            int y = trackRect.y + trackRect.height / 2 - 2;
            d.fillRoundRect(trackRect.x, y, trackRect.width, 4, 4, 4);
            d.dispose();
        }

        @Override
        public void paintThumb(Graphics g) {
            Graphics2D d = (Graphics2D) g.create();
            d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            d.setColor(SOFT);
            d.fillRoundRect(thumbRect.x, thumbRect.y, thumbRect.width, thumbRect.height, 7, 7);
            d.setColor(GREEN);
            d.drawRoundRect(thumbRect.x, thumbRect.y, thumbRect.width - 1, thumbRect.height - 1, 7, 7);
            d.dispose();
        }
    }

    private static void styleSlider(JSlider slider) {
        slider.setOpaque(false);
        slider.setBackground(PANEL);
        slider.setForeground(GREEN);
        slider.setFocusable(true);
        slider.setUI(new AccentSliderUI(slider));
    }

    private static JScrollPane themedScroll(Component view) {
        JScrollPane sc = new JScrollPane(view);
        sc.setOpaque(true);
        sc.setBackground(PANEL);
        sc.setBorder(new LineBorder(BORDER, 1));
        sc.getViewport().setOpaque(true);
        sc.getViewport().setBackground(PANEL);
        sc.getVerticalScrollBar().setBackground(BG);
        sc.getVerticalScrollBar().setForeground(new Color(53, 78, 61));
        sc.getHorizontalScrollBar().setBackground(BG);
        sc.getHorizontalScrollBar().setForeground(new Color(53, 78, 61));
        return sc;
    }

    private static void styleTable(JTable t) {
        t.setBackground(PANEL);
        t.setForeground(TEXT);
        t.setGridColor(new Color(29, 44, 35));
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setRowHeight(34);
        t.setFont(new Font("Dialog", Font.PLAIN, 13));
        t.setSelectionBackground(new Color(22, 59, 39));
        t.setSelectionForeground(TEXT);
        t.setFillsViewportHeight(true);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        for (int i = 0; i < t.getColumnModel().getColumnCount(); i++) {
            javax.swing.table.TableColumn col = t.getColumnModel().getColumn(i);
            col.setPreferredWidth(i == 0 ? 150 : 105);
            col.setMinWidth(i == 0 ? 92 : 76);
        }

        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int column) {
                JLabel c = (JLabel) super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                c.setBorder(new EmptyBorder(0, SPACE_2, 0, SPACE_2));
                c.setVerticalAlignment(SwingConstants.CENTER);
                if (!selected) c.setBackground(row % 2 == 0 ? PANEL : new Color(15, 25, 19));
                c.setForeground(TEXT);
                c.setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.CENTER);
                return c;
            }
        });

        JTableHeader header = t.getTableHeader();
        header.setOpaque(true);
        header.setBackground(ELEV);
        header.setForeground(TEXT);
        header.setFont(mono(11));
        header.setPreferredSize(new Dimension(1, 38));
        header.setBorder(new MatteBorder(0, 0, 1, 0, BORDER));
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int column) {
                JLabel c = (JLabel) super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                c.setOpaque(true);
                c.setBackground(ELEV);
                c.setForeground(TEXT);
                c.setVerticalAlignment(SwingConstants.CENTER);
                c.setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.CENTER);
                c.setBorder(new EmptyBorder(0, SPACE_2, 0, SPACE_2));
                return c;
            }
        });
    }

    private static String fmt(double n) {
        return String.format(Locale.US, "%.2f", n);
    }
}