package com.logitrack.ui;

import com.logitrack.engine.DiagnosticsService;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.GeneralPath;

/**
 * Custom anti-aliased Graphics2D scaling chart comparing empirical execution times
 * of sorting all packages ({@code ParcelMergeSort}) vs finding 1 package ({@code ParcelBinarySearch}).
 */
public class BenchmarkChartPanel extends JPanel {

    private DiagnosticsService.BenchmarkSample[] samples = new DiagnosticsService.BenchmarkSample[0];
    private boolean loading = false;
    private boolean dsaMode = false;

    public BenchmarkChartPanel() {
        setOpaque(false);
    }

    public void setDsaMode(boolean dsaMode) {
        this.dsaMode = dsaMode;
        repaint();
    }

    public void setSamples(DiagnosticsService.BenchmarkSample[] samples) {
        this.samples = samples == null ? new DiagnosticsService.BenchmarkSample[0] : samples;
        this.loading = false;
        repaint();
    }

    public void setLoading(boolean loading) {
        this.loading = loading;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.enableHighQuality(g2);

        int w = getWidth();
        int h = getHeight();
        int padLeft = 64;
        int padRight = 32;
        int padTop = 36;
        int padBottom = 82;

        int plotW = Math.max(100, w - padLeft - padRight);
        int plotH = Math.max(80, h - padTop - padBottom);

        if (loading) {
            g2.setFont(Theme.FONT_BODY);
            g2.setColor(Theme.TEXT_SECONDARY);
            drawCenteredString(g2, dsaMode
                    ? "Running empirical benchmarks (System.nanoTime)..."
                    : "Testing speed across up to 100,000 packages...", w / 2, h / 2);
            g2.dispose();
            return;
        }

        if (samples.length < 2) {
            g2.setFont(Theme.FONT_BODY);
            g2.setColor(Theme.TEXT_SECONDARY);
            drawCenteredString(g2, dsaMode
                    ? "Click \"Run Benchmarks\" to plot live O(n log n) vs O(log n) curves."
                    : "Click \"Run Speed Test\" to measure live performance.", w / 2, h / 2);
            g2.dispose();
            return;
        }

        // Subtle vertical grid lines
        int gridLines = 36;
        g2.setColor(Theme.isDarkMode() ? new Color(0x28, 0x35, 0x48) : new Color(0xF3, 0xEF, 0xEA));
        g2.setStroke(new BasicStroke(1.0f));
        for (int i = 0; i <= gridLines; i++) {
            int gx = padLeft + (int) Math.round(i * (plotW / (double) gridLines));
            g2.drawLine(gx, padTop, gx, padTop + plotH);
        }

        double maxMs = 0.5;
        for (DiagnosticsService.BenchmarkSample s : samples) {
            if (s.getMergeSortMs() > maxMs) {
                maxMs = s.getMergeSortMs();
            }
        }
        double yCeiling = maxMs * 1.22;
        int baseY = padTop + plotH;

        // Horizontal reference grid + Y-axis tick labels (0 ms, mid, ceiling)
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        FontMetrics yFm = g2.getFontMetrics();
        double[] tickVals = {0.0, yCeiling * 0.5, yCeiling};
        int[] tickYs = {baseY, padTop + plotH / 2, padTop};
        for (int t = 0; t < tickVals.length; t++) {
            if (t > 0) {
                g2.setColor(Theme.isDarkMode() ? new Color(0x33, 0x41, 0x55) : new Color(0xEE, 0xE9, 0xE3));
                g2.drawLine(padLeft, tickYs[t], padLeft + plotW, tickYs[t]);
            }
            String yTxt = String.format("%.1f ms", tickVals[t]);
            g2.setColor(Theme.TEXT_SECONDARY);
            g2.drawString(yTxt, padLeft - yFm.stringWidth(yTxt) - 8, tickYs[t] + 4);
        }

        // Baseline axis
        g2.setColor(Theme.BORDER_HAIRLINE);
        g2.drawLine(padLeft, baseY, padLeft + plotW, baseY);
        g2.drawLine(padLeft, padTop, padLeft, baseY);

        // Rotated Y-axis title
        AffineTransform oldTransform = g2.getTransform();
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.setColor(Theme.TEXT_SECONDARY);
        String yAxisTitle = "Time (ms \u2014 lower is faster)";
        int yTitleW = g2.getFontMetrics().stringWidth(yAxisTitle);
        g2.rotate(-Math.PI / 2.0, 14, padTop + (plotH + yTitleW) / 2.0);
        g2.drawString(yAxisTitle, 14, (int) Math.round(padTop + (plotH + yTitleW) / 2.0));
        g2.setTransform(oldTransform);

        int nPoints = samples.length;
        double[] xs = new double[nPoints];
        double[] sortYs = new double[nPoints];
        double[] searchYs = new double[nPoints];

        for (int i = 0; i < nPoints; i++) {
            xs[i] = padLeft + (i * (plotW / (double) (nPoints - 1)));
            double sortRatio = samples[i].getMergeSortMs() / yCeiling;
            double searchRatio = Math.max(0.015, samples[i].getBinarySearchMs() / yCeiling);
            sortYs[i] = baseY - Math.max(4, sortRatio * (plotH - 12));
            searchYs[i] = baseY - Math.max(4, searchRatio * (plotH - 12));
        }

        // Smooth shaded gradient fill under MergeSort curve
        GeneralPath areaPath = buildSmoothCurve(xs, sortYs);
        areaPath.lineTo(xs[nPoints - 1], baseY);
        areaPath.lineTo(xs[0], baseY);
        areaPath.closePath();

        g2.setPaint(new GradientPaint(0, padTop, new Color(0xFF, 0x61, 0x00, 68),
                0, baseY, new Color(0xFF, 0x61, 0x00, 5)));
        g2.fill(areaPath);

        // Dark baseline curve: Binary Search
        GeneralPath searchPath = buildSmoothCurve(xs, searchYs);
        g2.setColor(Theme.TEXT_PRIMARY);
        g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(searchPath);

        // Vibrant orange curve: MergeSort
        GeneralPath sortPath = buildSmoothCurve(xs, sortYs);
        g2.setPaint(new GradientPaint((float) xs[0], 0, Theme.ORANGE_START, (float) xs[nPoints - 1], 0, Theme.ORANGE_END));
        g2.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(sortPath);

        // Endpoint highlight dot & floating pill badge
        int lastIdx = nPoints - 1;
        int endX = (int) Math.round(xs[lastIdx]);
        int endY = (int) Math.round(sortYs[lastIdx]);

        g2.setColor(new Color(0xFF, 0x61, 0x00, 55));
        g2.fillOval(endX - 8, endY - 8, 16, 16);
        g2.setColor(Theme.ORANGE_START);
        g2.fillOval(endX - 4, endY - 4, 8, 8);

        String pillText = String.format("%.2f ms", samples[lastIdx].getMergeSortMs());
        g2.setFont(Theme.FONT_SMALL_BOLD);
        FontMetrics fm = g2.getFontMetrics();
        int badgeW = fm.stringWidth(pillText) + 18;
        int badgeH = 24;
        int badgeX = Math.min(w - badgeW - 6, Math.max(padLeft, endX - badgeW / 2));
        int badgeY = Math.max(4, endY - badgeH - 12);

        g2.setPaint(new GradientPaint(badgeX, badgeY, Theme.ORANGE_START, badgeX + badgeW, badgeY, Theme.ORANGE_END));
        g2.fillRoundRect(badgeX, badgeY, badgeW, badgeH, 10, 10);
        g2.setColor(Color.WHITE);
        g2.drawString(pillText, badgeX + 9, badgeY + 16);

        // X-axis tick labels (100, 1,000, 10,000, 100,000)
        g2.setFont(Theme.FONT_SMALL_BOLD);
        g2.setColor(Theme.TEXT_PRIMARY);
        for (int i = 0; i < nPoints; i++) {
            String xLabel = String.format("%,d", samples[i].getDatasetSize());
            int lw = g2.getFontMetrics().stringWidth(xLabel);
            int lx = (int) Math.round(xs[i]) - lw / 2;
            lx = Math.max(padLeft, Math.min(w - padRight - lw, lx));
            g2.drawString(xLabel, lx, baseY + 18);
        }

        // X-axis centered title
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.setColor(Theme.TEXT_SECONDARY);
        String xAxisTitle = "Number of Packages Tested";
        int xTitleW = g2.getFontMetrics().stringWidth(xAxisTitle);
        g2.drawString(xAxisTitle, padLeft + (plotW - xTitleW) / 2, baseY + 37);

        // Mode-aware bottom legend
        int legendY = h - 12;
        g2.setFont(Theme.FONT_SMALL);
        FontMetrics lfm = g2.getFontMetrics();
        String leg1 = dsaMode ? "MergeSort O(n log n)" : "Sorting All Packages";
        String leg2 = dsaMode ? "Binary Search O(log n)" : "Finding 1 Package";
        int totalLegendW = 24 + lfm.stringWidth(leg1) + 28 + 24 + lfm.stringWidth(leg2);
        int startLegendX = Math.max(padLeft, (w - totalLegendW) / 2);

        g2.setColor(Theme.ORANGE_PRIMARY);
        g2.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine(startLegendX, legendY - 4, startLegendX + 16, legendY - 4);
        g2.setColor(Theme.TEXT_PRIMARY);
        g2.drawString(leg1, startLegendX + 22, legendY);

        int leg2X = startLegendX + 24 + lfm.stringWidth(leg1) + 28;
        g2.setColor(Theme.TEXT_PRIMARY);
        g2.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine(leg2X, legendY - 4, leg2X + 16, legendY - 4);
        g2.drawString(leg2, leg2X + 22, legendY);

        g2.dispose();
    }

    private GeneralPath buildSmoothCurve(double[] xs, double[] ys) {
        GeneralPath path = new GeneralPath();
        path.moveTo(xs[0], ys[0]);
        if (xs.length == 2) {
            path.lineTo(xs[1], ys[1]);
            return path;
        }
        int n = xs.length;
        double[] slopes = new double[n - 1];
        for (int i = 0; i < n - 1; i++) {
            double dx = xs[i + 1] - xs[i];
            slopes[i] = dx == 0.0 ? 0.0 : (ys[i + 1] - ys[i]) / dx;
        }
        double[] tangents = new double[n];
        tangents[0] = slopes[0];
        tangents[n - 1] = slopes[n - 2];
        for (int i = 1; i < n - 1; i++) {
            if (slopes[i - 1] * slopes[i] <= 0.0) {
                tangents[i] = 0.0;
            } else {
                tangents[i] = (slopes[i - 1] + slopes[i]) / 2.0;
            }
        }
        for (int i = 0; i < n - 1; i++) {
            double dx = (xs[i + 1] - xs[i]) / 3.0;
            double minY = Math.min(ys[i], ys[i + 1]);
            double maxY = Math.max(ys[i], ys[i + 1]);
            double cx1 = xs[i] + dx;
            double cy1 = Math.max(minY, Math.min(maxY, ys[i] + tangents[i] * dx));
            double cx2 = xs[i + 1] - dx;
            double cy2 = Math.max(minY, Math.min(maxY, ys[i + 1] - tangents[i + 1] * dx));
            path.curveTo(cx1, cy1, cx2, cy2, xs[i + 1], ys[i + 1]);
        }
        return path;
    }

    private void drawCenteredString(Graphics2D g2, String text, int cx, int cy) {
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, cx - fm.stringWidth(text) / 2, cy);
    }
}
