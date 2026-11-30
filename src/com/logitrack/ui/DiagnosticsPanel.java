package com.logitrack.ui;

import com.logitrack.engine.DiagnosticsService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingWorker;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

/**
 * Tab 3 ("Speed &amp; Checks" / "Diagnostics &amp; Benchmarks") running automated
 * verification rules and empirical {@code System.nanoTime()} benchmarks up to 100,000 parcels.
 */
public class DiagnosticsPanel extends JPanel {

    private final JLabel pageTitleLabel;
    private final JLabel pageSubtitleLabel;
    private final UiWidgets.InfoBanner introBanner;

    private final UiWidgets.MetricCard mergeSortCard;
    private final UiWidgets.MetricCard binarySearchCard;
    private final UiWidgets.MetricCard testSuiteCard;

    private final JComboBox<String> scaleCombo;
    private final UiWidgets.PillButton runTestsBtn;
    private final UiWidgets.PillButton runBenchmarksBtn;

    private final JLabel chartTitleLabel;
    private final BenchmarkChartPanel chartPanel;
    private final JLabel takeawayLabel;
    private final JLabel testsTitleLabel;
    private final JPanel testListPanel;

    private boolean dsaMode = false;
    private boolean initializedOnce = false;
    private DiagnosticsService.BenchmarkSample[] lastSamples = new DiagnosticsService.BenchmarkSample[0];
    private DiagnosticsService.TestCaseResult[] lastTestResults = new DiagnosticsService.TestCaseResult[0];
    private volatile double lastTestElapsedMs = -1;

    public DiagnosticsPanel() {
        setBackground(Theme.CANVAS_BG);
        setLayout(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(18, 22, 16, 22));

        // --- Header + Intro Banner ---
        JPanel northStack = new JPanel();
        northStack.setOpaque(false);
        northStack.setLayout(new BoxLayout(northStack, BoxLayout.Y_AXIS));

        JPanel headerBar = new JPanel(new BorderLayout(16, 0));
        headerBar.setOpaque(false);
        headerBar.setAlignmentX(LEFT_ALIGNMENT);

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));

        pageTitleLabel = new JLabel("Speed & Checks");
        pageTitleLabel.setFont(Theme.FONT_PAGE_TITLE);
        pageTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        pageTitleLabel.setAlignmentX(LEFT_ALIGNMENT);

        pageSubtitleLabel = new JLabel("Test system speed at large scale and verify delivery rules");
        pageSubtitleLabel.setFont(Theme.FONT_SMALL);
        pageSubtitleLabel.setForeground(Theme.TEXT_SECONDARY);
        pageSubtitleLabel.setAlignmentX(LEFT_ALIGNMENT);

        titleStack.add(pageTitleLabel);
        titleStack.add(Box.createVerticalStrut(2));
        titleStack.add(pageSubtitleLabel);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightActions.setOpaque(false);

        scaleCombo = new JComboBox<>(new String[]{
                "Test Scale: 100 to 100,000 Packages",
                "Test Scale: 100 to 10,000 Packages (Quick)"
        });
        UiWidgets.styleComboBox(scaleCombo);

        runTestsBtn = new UiWidgets.PillButton("Run System Checks", UiWidgets.PillButton.Variant.OUTLINE);
        runTestsBtn.addActionListener(e -> executeUnitTestsAsync());

        runBenchmarksBtn = new UiWidgets.PillButton("Run Speed Test", UiWidgets.PillButton.Variant.PRIMARY_ORANGE);
        runBenchmarksBtn.addActionListener(e -> executeBenchmarksAsync());

        rightActions.add(scaleCombo);
        rightActions.add(runTestsBtn);
        rightActions.add(runBenchmarksBtn);

        headerBar.add(titleStack, BorderLayout.WEST);
        headerBar.add(rightActions, BorderLayout.EAST);

        introBanner = new UiWidgets.InfoBanner(
                "Stress test: Simulates up to 100,000 packages to prove LogiTrack stays instant at nationwide courier scale.");
        introBanner.setAlignmentX(LEFT_ALIGNMENT);
        introBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        northStack.add(headerBar);
        northStack.add(Box.createVerticalStrut(10));
        northStack.add(introBanner);

        // --- 3 Top Metric Cards ---
        JPanel metricsStrip = new JPanel(new GridLayout(1, 3, 14, 0));
        metricsStrip.setOpaque(false);

        mergeSortCard = new UiWidgets.MetricCard("Sort 100,000 Packages", "-- ms", "Faster than a human blink");
        binarySearchCard = new UiWidgets.MetricCard("Find 1 Package in 100K", "-- checks", "Instant lookup");
        testSuiteCard = new UiWidgets.MetricCard("System Health Checks", "-- / --", "Ready");

        metricsStrip.add(mergeSortCard);
        metricsStrip.add(binarySearchCard);
        metricsStrip.add(testSuiteCard);

        // --- Bottom 2-Column Content (Chart + Verification Cases) ---
        JPanel bottomGrid = new JPanel(new GridBagLayout());
        bottomGrid.setOpaque(false);

        UiWidgets.RoundedPanel chartCard = new UiWidgets.RoundedPanel(18, () -> Theme.SURFACE_WHITE, () -> Theme.BORDER_HAIRLINE);
        chartCard.setDrawShadow(true);
        chartCard.setLayout(new BorderLayout(0, 10));
        chartCard.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

        chartTitleLabel = new JLabel("Speed Test: Sorting vs. Finding Packages");
        chartTitleLabel.setFont(Theme.FONT_SECTION_TITLE);
        chartTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        chartCard.add(chartTitleLabel, BorderLayout.NORTH);

        chartPanel = new BenchmarkChartPanel();
        chartCard.add(chartPanel, BorderLayout.CENTER);

        UiWidgets.RoundedPanel takeawayCard = new UiWidgets.RoundedPanel(12, () -> Theme.SURFACE_WARM_TINT, () -> Theme.BORDER_HAIRLINE);
        takeawayCard.setLayout(new BorderLayout());
        takeawayCard.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        takeawayLabel = new JLabel("<html>Run the speed test above to see plain-English timing results.</html>");
        takeawayLabel.setFont(Theme.FONT_SMALL);
        takeawayLabel.setForeground(Theme.TEXT_PRIMARY);
        takeawayCard.add(takeawayLabel, BorderLayout.CENTER);
        chartCard.add(takeawayCard, BorderLayout.SOUTH);

        UiWidgets.RoundedPanel testsCard = new UiWidgets.RoundedPanel(18, () -> Theme.SURFACE_WHITE, () -> Theme.BORDER_HAIRLINE);
        testsCard.setDrawShadow(true);
        testsCard.setLayout(new BorderLayout(0, 10));
        testsCard.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

        testsTitleLabel = new JLabel("System Reliability Checks");
        testsTitleLabel.setFont(Theme.FONT_SECTION_TITLE);
        testsTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        testsCard.add(testsTitleLabel, BorderLayout.NORTH);

        testListPanel = new UiWidgets.ScrollableStackPanel();
        testListPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));

        JScrollPane testsScroll = new JScrollPane(testListPanel);
        testsScroll.setBorder(BorderFactory.createEmptyBorder());
        testsScroll.setOpaque(false);
        testsScroll.getViewport().setOpaque(false);
        testsScroll.getVerticalScrollBar().setUnitIncrement(14);
        testsScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        testsCard.add(testsScroll, BorderLayout.CENTER);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        gbc.gridx = 0;
        gbc.weightx = 0.57;
        gbc.insets = new Insets(0, 0, 0, 14);
        bottomGrid.add(chartCard, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.43;
        gbc.insets = new Insets(0, 0, 0, 0);
        bottomGrid.add(testsCard, gbc);

        JPanel bodyWrap = new JPanel(new BorderLayout(0, 14));
        bodyWrap.setOpaque(false);
        bodyWrap.add(metricsStrip, BorderLayout.NORTH);
        bodyWrap.add(bottomGrid, BorderLayout.CENTER);

        add(northStack, BorderLayout.NORTH);
        add(bodyWrap, BorderLayout.CENTER);
    }

    public void applyTheme() {
        setBackground(Theme.CANVAS_BG);
        pageTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        pageSubtitleLabel.setForeground(Theme.TEXT_SECONDARY);
        introBanner.applyTheme();
        UiWidgets.refreshComboBoxTheme(scaleCombo);
        mergeSortCard.applyTheme();
        binarySearchCard.applyTheme();
        testSuiteCard.applyTheme();
        chartTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        takeawayLabel.setForeground(Theme.TEXT_PRIMARY);
        testsTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        chartPanel.repaint();
        if (lastTestResults.length > 0) {
            renderTestResults(lastTestResults);
        }
        repaint();
    }

    public void setDsaMode(boolean dsaMode) {
        this.dsaMode = dsaMode;
        if (dsaMode) {
            pageSubtitleLabel.setText("Diagnostics & Benchmarks");
            introBanner.setText("Empirical Big-O verification using System.nanoTime() across 10^2 to 10^5 synthetic parcels.");
            runTestsBtn.setText("Run Unit Tests");
            runBenchmarksBtn.setText("Run Benchmarks");
            mergeSortCard.setTitle("MergeSort (100K)");
            binarySearchCard.setTitle("Binary Search Avg");
            testSuiteCard.setTitle("Automated Test Suite");
            chartTitleLabel.setText("Empirical Complexity Scaling");
            testsTitleLabel.setText("Verification Test Cases");
        } else {
            pageSubtitleLabel.setText("Test system speed at large scale and verify delivery rules");
            introBanner.setText("Stress test: Simulates up to 100,000 packages to prove LogiTrack stays instant at nationwide courier scale.");
            runTestsBtn.setText("Run System Checks");
            runBenchmarksBtn.setText("Run Speed Test");
            mergeSortCard.setTitle("Sort 100,000 Packages");
            binarySearchCard.setTitle("Find 1 Package in 100K");
            testSuiteCard.setTitle("System Health Checks");
            chartTitleLabel.setText("Speed Test: Sorting vs. Finding Packages");
            testsTitleLabel.setText("System Reliability Checks");
        }
        chartPanel.setDsaMode(dsaMode);
        updateBenchmarkMetricsDisplay();
        if (lastTestResults.length > 0) {
            renderTestResults(lastTestResults);
        }
    }

    /**
     * Automatically runs tests and initial benchmarks the first time the tab is opened.
     */
    public void ensureInitialDiagnosticsLoaded() {
        if (!initializedOnce) {
            initializedOnce = true;
            executeUnitTestsAsync();
            executeBenchmarksAsync();
        }
    }

    private void executeUnitTestsAsync() {
        runTestsBtn.setEnabled(false);
        runTestsBtn.setText("Running...");
        testSuiteCard.setContent(
                lastTestResults.length > 0 ? "-- / " + lastTestResults.length : "-- / --",
                "Running...");
        SwingWorker<DiagnosticsService.TestCaseResult[], Void> worker =
                new SwingWorker<DiagnosticsService.TestCaseResult[], Void>() {
                    @Override
                    protected DiagnosticsService.TestCaseResult[] doInBackground() {
                        long startNs = System.nanoTime();
                        DiagnosticsService.TestCaseResult[] results = DiagnosticsService.runAllVerificationTests();
                        lastTestElapsedMs = (System.nanoTime() - startNs) / 1_000_000.0;
                        return results;
                    }

                    @Override
                    protected void done() {
                        try {
                            renderTestResults(get());
                        } catch (Exception ex) {
                            testSuiteCard.setContent("Error", ex.getMessage());
                        } finally {
                            runTestsBtn.setText(dsaMode ? "Run Unit Tests" : "Run System Checks");
                            runTestsBtn.setEnabled(true);
                        }
                    }
                };
        worker.execute();
    }

    private void executeBenchmarksAsync() {
        runBenchmarksBtn.setEnabled(false);
        chartPanel.setLoading(true);
        boolean quick = scaleCombo.getSelectedIndex() == 1;
        int[] sizes = quick ? DiagnosticsService.QUICK_BENCHMARK_SIZES : DiagnosticsService.DEFAULT_BENCHMARK_SIZES;

        SwingWorker<DiagnosticsService.BenchmarkSample[], Void> worker =
                new SwingWorker<DiagnosticsService.BenchmarkSample[], Void>() {
                    @Override
                    protected DiagnosticsService.BenchmarkSample[] doInBackground() {
                        return DiagnosticsService.runComplexityBenchmarks(sizes);
                    }

                    @Override
                    protected void done() {
                        try {
                            lastSamples = get();
                            chartPanel.setSamples(lastSamples);
                            updateBenchmarkMetricsDisplay();
                        } catch (Exception ex) {
                            chartPanel.setLoading(false);
                            mergeSortCard.setContent("Error", ex.getMessage());
                        } finally {
                            runBenchmarksBtn.setEnabled(true);
                        }
                    }
                };
        worker.execute();
    }

    private void updateBenchmarkMetricsDisplay() {
        if (lastSamples == null || lastSamples.length == 0) {
            return;
        }
        DiagnosticsService.BenchmarkSample last = lastSamples[lastSamples.length - 1];
        String formattedMaxN = String.format("%,d", last.getDatasetSize());
        String sortMs = String.format("%.2f", last.getMergeSortMs());
        String searchMs = String.format("%.4f", last.getBinarySearchMs());
        long approxSteps = Math.round(last.getAvgBinarySearchSteps());

        if (dsaMode) {
            mergeSortCard.setTitle(last.getDatasetSize() >= 100_000 ? "MergeSort (100K)" : "MergeSort (" + formattedMaxN + ")");
            mergeSortCard.setContent(sortMs + " ms", "O(n log n)");
            binarySearchCard.setContent(searchMs + " ms",
                    String.format("O(log n) \u2022 %.1f steps", last.getAvgBinarySearchSteps()));
        } else {
            mergeSortCard.setTitle("Sort " + formattedMaxN + " Packages");
            mergeSortCard.setContent(sortMs + " ms", "Faster than a human blink");
            binarySearchCard.setTitle("Find 1 Package in " + (last.getDatasetSize() >= 100_000 ? "100K" : formattedMaxN));
            binarySearchCard.setContent("~" + approxSteps + " checks", searchMs + " ms per lookup");
        }

        takeawayLabel.setText(String.format(
                "<html><body style='width:440px'><b>What this means:</b> Sorting %s packages took %s ms. "
                        + "Finding 1 specific package took only ~%d checks (%s ms).</body></html>",
                formattedMaxN, sortMs, approxSteps, searchMs));
        takeawayLabel.revalidate();
    }

    private void renderTestResults(DiagnosticsService.TestCaseResult[] results) {
        this.lastTestResults = results == null ? new DiagnosticsService.TestCaseResult[0] : results;
        testListPanel.removeAll();
        int passed = 0;
        for (int i = 0; i < lastTestResults.length; i++) {
            DiagnosticsService.TestCaseResult res = lastTestResults[i];
            if (res.isPassed()) {
                passed++;
            }

            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setOpaque(false);
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, i < lastTestResults.length - 1 ? 1 : 0, 0, Theme.BORDER_HAIRLINE),
                    BorderFactory.createEmptyBorder(8, 2, 8, 2)
            ));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
            row.setToolTipText(res.getName() + " (" + res.getDetail() + ")");

            JComponent statusIcon = new JComponent() {
                @Override
                public Dimension getPreferredSize() {
                    return new Dimension(22, 22);
                }

                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    Theme.enableHighQuality(g2);
                    g2.setColor(res.isPassed() ? Theme.PASS_FG : Theme.FAIL_FG);
                    g2.fillOval(1, 1, 20, 20);

                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    if (res.isPassed()) {
                        g2.drawLine(6, 11, 9, 14);
                        g2.drawLine(9, 14, 15, 7);
                    } else {
                        g2.drawLine(7, 7, 15, 15);
                        g2.drawLine(15, 7, 7, 15);
                    }
                    g2.dispose();
                }
            };

            JPanel textStack = new JPanel();
            textStack.setOpaque(false);
            textStack.setLayout(new BoxLayout(textStack, BoxLayout.Y_AXIS));

            JLabel primaryLbl = new JLabel("<html><body style='width:225px'>" + res.getFriendlyTitle() + "</body></html>");
            primaryLbl.setFont(Theme.FONT_SMALL_BOLD);
            primaryLbl.setForeground(Theme.TEXT_PRIMARY);
            primaryLbl.setAlignmentX(LEFT_ALIGNMENT);

            JLabel subLbl = new JLabel("<html><body style='width:225px'>"
                    + (dsaMode ? res.getCategory() : res.getPlainDescription()) + "</body></html>");
            subLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            subLbl.setForeground(Theme.TEXT_SECONDARY);
            subLbl.setAlignmentX(LEFT_ALIGNMENT);

            textStack.add(primaryLbl);
            textStack.add(Box.createVerticalStrut(2));
            textStack.add(subLbl);

            UiWidgets.BadgeLabel pill = new UiWidgets.BadgeLabel(
                    res.isPassed() ? "PASS" : "FAIL",
                    res.isPassed() ? Theme.PASS_BG : Theme.FAIL_BG,
                    res.isPassed() ? Theme.PASS_FG : Theme.FAIL_FG,
                    res.isPassed() ? Theme.PASS_BORDER : Theme.FAIL_BORDER,
                    16
            );

            JPanel iconWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
            iconWrap.setOpaque(false);
            iconWrap.add(statusIcon);

            JPanel pillWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
            pillWrap.setOpaque(false);
            pillWrap.add(pill);

            row.add(iconWrap, BorderLayout.WEST);
            row.add(textStack, BorderLayout.CENTER);
            row.add(pillWrap, BorderLayout.EAST);

            testListPanel.add(row);
        }

        String statusText = dsaMode
                ? (passed == lastTestResults.length ? "Passed" : (lastTestResults.length - passed) + " Failed")
                : (passed == lastTestResults.length ? "All Rules Verified" : (lastTestResults.length - passed) + " Attention Needed");
        String sub = lastTestElapsedMs >= 0
                ? String.format("%s \u2022 %.1f ms", statusText, lastTestElapsedMs)
                : statusText;
        testSuiteCard.setContent(passed + " / " + lastTestResults.length, sub);
        testListPanel.revalidate();
        testListPanel.repaint();
    }
}
