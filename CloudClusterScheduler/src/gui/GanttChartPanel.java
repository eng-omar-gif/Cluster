package gui;

import core.ScheduleEvent;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.*;
import java.util.List;

/** Scrollable timeline visualization for actual scheduler events. */
public class GanttChartPanel extends JPanel {
    private List<ScheduleEvent> events = Collections.emptyList();
    private int currentTime = -1;
    private final Map<String, Color> colors = new HashMap<>();
    private static final Color[] PALETTE = {
            new Color(0, 200, 83),
            new Color(0, 150, 90),
            new Color(37, 170, 115),
            new Color(74, 190, 135),
            new Color(0, 130, 105),
            new Color(117, 210, 150),
            new Color(25, 165, 135)
    };

    public GanttChartPanel() {
        setBackground(MainFrame.PANEL);
        setPreferredSize(new Dimension(850, 140));
        setToolTipText("");
        addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseMoved(MouseEvent e) {
                int idx = eventAt(e.getX());
                if (idx >= 0) {
                    ScheduleEvent x = events.get(idx);
                    setToolTipText(x.getEventType() + " · " + x.getProcessId() + " · " + x.getStartTime() + " → " + x.getEndTime());
                } else {
                    setToolTipText(null);
                }
            }
        });
    }

    public void setTimeline(List<ScheduleEvent> timeline) {
        events = new ArrayList<>(timeline);
        colors.clear();
        int i = 0;
        for (ScheduleEvent e : events) {
            if ("RUN".equals(e.getEventType()) && !colors.containsKey(e.getProcessId())) {
                colors.put(e.getProcessId(), PALETTE[i++ % PALETTE.length]);
            }
        }
        setPreferredSize(new Dimension(Math.max(850, getMaxTime() * 58 + 80), 140));
        revalidate();
        repaint();
    }

    public void setCurrentTime(int time) {
        currentTime = time;
        repaint();
    }

    private int getMaxTime() {
        int n = 0;
        for (ScheduleEvent e : events) {
            n = Math.max(n, e.getEndTime());
        }
        return n;
    }

    private int eventAt(int x) {
        int unit = Math.max(22, getWidth() / Math.max(1, getMaxTime()));
        int start = 48;
        for (int i = 0; i < events.size(); i++) {
            ScheduleEvent e = events.get(i);
            int x1 = start + e.getStartTime() * unit, x2 = start + e.getEndTime() * unit;
            if (x >= x1 && x <= x2) return i;
        }
        return -1;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D d = (Graphics2D) g.create();
        d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int max = Math.max(1, getMaxTime()), unit = Math.max(22, getWidth() / Math.max(1, max));
        int x0 = 48, y = 34, h = 42;

        d.setFont(new Font("Monospaced", Font.PLAIN, 10));
        d.setColor(MainFrame.MUTED);
        d.drawString("CPU", 10, y + 26);

        // Event blocks
        for (ScheduleEvent e : events) {
            int x = x0 + e.getStartTime() * unit, w = Math.max(2, (e.getEndTime() - e.getStartTime()) * unit - 2);
            Color c = "RUN".equals(e.getEventType())
                    ? colors.getOrDefault(e.getProcessId(), MainFrame.GREEN)
                    : "CS".equals(e.getEventType())
                    ? MainFrame.YELLOW
                    : new Color(48, 62, 54);

            d.setColor(c);
            d.fillRoundRect(x, y, w, h, 8, 8);
            d.setColor(new Color(5, 13, 9, 100));
            d.drawRoundRect(x, y, w, h, 8, 8);

            if (w > 29) {
                d.setColor("IDLE".equals(e.getEventType()) ? MainFrame.TEXT : new Color(5, 19, 11));
                d.setFont(new Font("Monospaced", Font.BOLD, 11));
                String txt = "RUN".equals(e.getEventType()) ? e.getProcessId() : e.getEventType();
                d.drawString(txt, x + 7, y + 25);
            }
        }

        // Time axis
        d.setColor(MainFrame.BORDER);
        d.drawLine(x0, y + h + 10, x0 + max * unit, y + h + 10);
        int tick = max <= 30 ? 1 : Math.max(1, (int) Math.ceil(max / 30.0));
        for (int t = 0; t <= max; t += tick) {
            int x = x0 + t * unit;
            d.setColor(MainFrame.BORDER);
            d.drawLine(x, y + h + 6, x, y + h + 14);
            d.setColor(MainFrame.SUB);
            d.setFont(new Font("Monospaced", Font.PLAIN, 9));
            d.drawString(Integer.toString(t), x - 3, y + h + 28);
        }

        // Current-time marker
        if (currentTime >= 0) {
            int x = x0 + currentTime * unit;
            d.setColor(MainFrame.SOFT);
            d.setStroke(new BasicStroke(2f));
            d.drawLine(x, y - 7, x, y + h + 14);
            d.fillPolygon(new int[]{x - 5, x + 5, x}, new int[]{y - 7, y - 7, y}, 3);
        }

        d.dispose();
    }
}