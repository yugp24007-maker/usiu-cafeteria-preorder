package cafeteria.ui;

import cafeteria.util.Money;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.JPanel;

/** A bar chart of sales per day, painted by hand with Graphics2D (no chart library needed). */
public class BarChartPanel extends JPanel {

    private final List<String> labels = new ArrayList<>();
    private final List<Double> values = new ArrayList<>();

    public BarChartPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(600, 240));
    }

    public void setData(Map<LocalDate, Double> daily) {
        labels.clear();
        values.clear();
        DateTimeFormatter f = DateTimeFormatter.ofPattern("d MMM");
        for (Map.Entry<LocalDate, Double> e : daily.entrySet()) {
            labels.add(e.getKey().format(f));
            values.add(e.getValue());
        }
        repaint();
    }

    /** Rounds a maximum up to a tidy axis top such as 1,000 or 2,500. */
    static double niceMax(double max) {
        if (max <= 0) {
            return 100;
        }
        double pow = Math.pow(10, Math.floor(Math.log10(max)));
        for (double step : new double[]{1, 2, 2.5, 5, 10}) {
            if (max <= step * pow) {
                return step * pow;
            }
        }
        return 10 * pow;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        g2.setFont(Theme.font(java.awt.Font.PLAIN, 11f));
        FontMetrics fm = g2.getFontMetrics();

        if (values.isEmpty()) {
            g2.setColor(Theme.MUTED);
            String msg = "No sales in this period yet";
            g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
            g2.dispose();
            return;
        }
        double max = 0;
        for (double v : values) {
            max = Math.max(max, v);
        }
        double top = niceMax(max);
        int left = 70;
        int right = 12;
        int topPad = 12;
        int bottom = 30;
        int plotW = w - left - right;
        int plotH = h - topPad - bottom;

        // grid lines and y axis labels
        for (int i = 0; i <= 4; i++) {
            int y = topPad + plotH - (int) (plotH * i / 4.0);
            g2.setColor(Theme.LINE);
            g2.drawLine(left, y, w - right, y);
            g2.setColor(Theme.MUTED);
            String s = Money.fmt(top * i / 4.0).replace("KSh ", "").replace(".00", "");
            g2.drawString(s, left - 8 - fm.stringWidth(s), y + fm.getAscent() / 2 - 1);
        }
        // bars
        int n = values.size();
        double slot = plotW / (double) n;
        int barW = (int) Math.max(4, Math.min(48, slot * 0.62));
        int labelEvery = Math.max(1, (int) Math.ceil(fm.stringWidth("00 May") * 1.3 / slot));
        for (int i = 0; i < n; i++) {
            double v = values.get(i);
            int bh = (int) Math.round(plotH * v / top);
            int x = left + (int) (slot * i + (slot - barW) / 2);
            int y = topPad + plotH - bh;
            g2.setColor(v > 0 ? Theme.AMBER : Theme.LINE);
            if (v > 0) {
                g2.fillRoundRect(x, y, barW, Math.max(bh, 3), 6, 6);
                g2.fillRect(x, y + Math.min(bh, 6) / 2 + 1, barW, Math.max(bh - Math.min(bh, 6) / 2 - 1, 0));
            } else {
                g2.fillRect(x, topPad + plotH - 2, barW, 2);
            }
            if (i % labelEvery == 0) {
                g2.setColor(Theme.MUTED);
                String s = labels.get(i);
                g2.drawString(s, x + barW / 2 - fm.stringWidth(s) / 2, h - 10);
            }
        }
        g2.setColor(new Color(0x14213D));
        g2.drawLine(left, topPad + plotH, w - right, topPad + plotH);
        g2.dispose();
    }
}
