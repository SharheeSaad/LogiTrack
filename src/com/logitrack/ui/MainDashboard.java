package com.logitrack.ui;

import com.logitrack.engine.LogiTrackEngine;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;

/**
 * Top-level Swing application frame hosting the custom left sidebar, centralized
 * {@code dsaMode} and {@code darkMode} toggles, and three synchronized operational tabs.
 */
public class MainDashboard extends JFrame {

    private final LogiTrackEngine engine;
    private final SidebarPanel sidebarPanel;
    private final CardLayout cardLayout;
    private final JPanel contentContainer;

    private final LiveHubPanel liveHubPanel;
    private final ManifestSortPanel manifestSortPanel;
    private final DiagnosticsPanel diagnosticsPanel;

    private boolean dsaMode = true;   // examiners should see Min-Heap / BST / O(n) terms from the start
    private boolean darkMode = false;

    public MainDashboard() {
        super("LogiTrack \u2014 Smart Parcel Hub & Dynamic Dispatch Engine");
        configureLookAndFeel();
        Theme.setDarkMode(false);

        this.engine = new LogiTrackEngine();
        this.engine.seedDemoData();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1360, 860);
        setMinimumSize(new Dimension(1120, 710));
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.CANVAS_BG);
        setLayout(new BorderLayout());

        cardLayout = new CardLayout();
        contentContainer = new JPanel(cardLayout);
        contentContainer.setBackground(Theme.CANVAS_BG);

        sidebarPanel = new SidebarPanel(
                this::switchTab,
                () -> new HowItWorksDialog(this).setVisible(true),
                this::setDsaMode,
                this::setDarkMode
        );

        manifestSortPanel = new ManifestSortPanel(engine);
        diagnosticsPanel = new DiagnosticsPanel();
        liveHubPanel = new LiveHubPanel(engine, () -> {
            sidebarPanel.updateHubStatusSummary(engine.getTotalParcelCount(), engine.getQueuedCount());
            manifestSortPanel.refreshData();
        });

        contentContainer.add(liveHubPanel, SidebarPanel.NavTab.LIVE_HUB.name());
        contentContainer.add(manifestSortPanel, SidebarPanel.NavTab.MANIFEST_SORT.name());
        contentContainer.add(diagnosticsPanel, SidebarPanel.NavTab.DIAGNOSTICS.name());

        sidebarPanel.updateHubStatusSummary(engine.getTotalParcelCount(), engine.getQueuedCount());

        add(sidebarPanel, BorderLayout.WEST);
        add(contentContainer, BorderLayout.CENTER);
        setDsaMode(true);
        setDarkMode(false);
        switchTab(SidebarPanel.NavTab.LIVE_HUB);
    }

    public boolean isDsaMode() {
        return dsaMode;
    }

    public void setDsaMode(boolean enabled) {
        this.dsaMode = enabled;
        sidebarPanel.setDsaMode(enabled);
        liveHubPanel.setDsaMode(enabled);
        manifestSortPanel.setDsaMode(enabled);
        diagnosticsPanel.setDsaMode(enabled);
    }

    public boolean isDarkMode() {
        return darkMode;
    }

    public void setDarkMode(boolean enabled) {
        this.darkMode = enabled;
        Theme.setDarkMode(enabled);
        getContentPane().setBackground(Theme.CANVAS_BG);
        contentContainer.setBackground(Theme.CANVAS_BG);
        sidebarPanel.setDarkMode(enabled);
        liveHubPanel.applyTheme();
        manifestSortPanel.applyTheme();
        diagnosticsPanel.applyTheme();
        repaint();
    }

    private void switchTab(SidebarPanel.NavTab tab) {
        sidebarPanel.setActiveTab(tab);
        cardLayout.show(contentContainer, tab.name());
        if (tab == SidebarPanel.NavTab.LIVE_HUB) {
            liveHubPanel.refreshAll();
        } else if (tab == SidebarPanel.NavTab.MANIFEST_SORT) {
            manifestSortPanel.refreshData();
        } else if (tab == SidebarPanel.NavTab.DIAGNOSTICS) {
            diagnosticsPanel.ensureInitialDiagnosticsLoaded();
        }
    }

    private static void configureLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
    }
}
