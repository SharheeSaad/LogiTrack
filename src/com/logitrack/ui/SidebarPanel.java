package com.logitrack.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/**
 * Custom left navigation rail featuring the LogiTrack brand emblem,
 * mode-aware navigation tabs, How It Works trigger, DSA Mode and Dark Mode switches,
 * and live hub status summary card.
 */
public class SidebarPanel extends JPanel {

    public enum NavTab {
        LIVE_HUB("1. Dispatch Hub", "Priority Queue, BST & Bays"),
        MANIFEST_SORT("2. All Shipments", "MergeSort & Binary Search"),
        DIAGNOSTICS("3. Speed & Checks", "Diagnostics & Benchmarks");

        private final String primaryLabel;
        private final String dsaSubtitle;

        NavTab(String primaryLabel, String dsaSubtitle) {
            this.primaryLabel = primaryLabel;
            this.dsaSubtitle = dsaSubtitle;
        }

        public String getPrimaryLabel() {
            return primaryLabel;
        }

        public String getDsaSubtitle() {
            return dsaSubtitle;
        }
    }

    public interface NavigationListener {
        void onTabSelected(NavTab tab);
    }

    private final JLabel brandTitle;
    private final NavButton liveHubButton;
    private final NavButton manifestButton;
    private final NavButton diagnosticsButton;
    private final UiWidgets.DsaToggleSwitch dsaToggleSwitch;
    private final UiWidgets.DsaToggleSwitch darkToggleSwitch;
    private final UiWidgets.RoundedPanel statusCard;
    private final JLabel statusTitleLabel;
    private final JLabel statusSubLabel;
    private final NavigationListener listener;

    private boolean dsaMode = false;
    private int lastTotalParcels = 0;
    private int lastQueuedCount = 0;

    public SidebarPanel(NavigationListener listener,
                        Runnable onHelpRequested,
                        Consumer<Boolean> onDsaModeToggled,
                        Consumer<Boolean> onDarkModeToggled) {
        this.listener = listener;
        setPreferredSize(new Dimension(240, 0));
        setBackground(Theme.SURFACE_WHITE);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER_HAIRLINE));

        // Top branding header
        JPanel brandPanel = new JPanel();
        brandPanel.setOpaque(false);
        brandPanel.setLayout(new BoxLayout(brandPanel, BoxLayout.X_AXIS));
        brandPanel.setBorder(BorderFactory.createEmptyBorder(22, 20, 22, 16));

        JComponent logoCube = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(28, 28);
            }

            @Override
            public Dimension getMaximumSize() {
                return getPreferredSize();
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.enableHighQuality(g2);
                int cx = 14;
                int cy = 14;

                Polygon topFace = new Polygon(
                        new int[]{cx, cx + 11, cx, cx - 11},
                        new int[]{cy - 12, cy - 6, cy, cy - 6}, 4);
                Polygon leftFace = new Polygon(
                        new int[]{cx - 11, cx, cx, cx - 11},
                        new int[]{cy - 6, cy, cy + 12, cy + 6}, 4);
                Polygon rightFace = new Polygon(
                        new int[]{cx, cx + 11, cx + 11, cx},
                        new int[]{cy, cy - 6, cy + 6, cy + 12}, 4);

                g2.setColor(new Color(0xFF, 0x8A, 0x3D));
                g2.fill(topFace);
                g2.setColor(Theme.ORANGE_START);
                g2.fill(leftFace);
                g2.setColor(Theme.ORANGE_END);
                g2.fill(rightFace);

                g2.setColor(new Color(255, 255, 255, 190));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawLine(cx - 5, cy - 9, cx + 5, cy - 3);
                g2.dispose();
            }
        };

        brandTitle = new JLabel("LogiTrack");
        brandTitle.setFont(Theme.FONT_BRAND);
        brandTitle.setForeground(Theme.TEXT_PRIMARY);

        brandPanel.add(logoCube);
        brandPanel.add(Box.createHorizontalStrut(10));
        brandPanel.add(brandTitle);

        // Navigation links
        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(BorderFactory.createEmptyBorder(4, 0, 12, 10));

        liveHubButton = new NavButton(NavTab.LIVE_HUB);
        manifestButton = new NavButton(NavTab.MANIFEST_SORT);
        diagnosticsButton = new NavButton(NavTab.DIAGNOSTICS);

        navList.add(liveHubButton);
        navList.add(Box.createVerticalStrut(6));
        navList.add(manifestButton);
        navList.add(Box.createVerticalStrut(6));
        navList.add(diagnosticsButton);

        JPanel topWrapper = new JPanel(new BorderLayout());
        topWrapper.setOpaque(false);
        topWrapper.add(brandPanel, BorderLayout.NORTH);
        topWrapper.add(navList, BorderLayout.CENTER);

        // Bottom utilities + Hub Summary card
        JPanel bottomWrapper = new JPanel();
        bottomWrapper.setOpaque(false);
        bottomWrapper.setLayout(new BoxLayout(bottomWrapper, BoxLayout.Y_AXIS));
        bottomWrapper.setBorder(BorderFactory.createEmptyBorder(10, 16, 18, 16));

        UiWidgets.PillButton howItWorksBtn = new UiWidgets.PillButton("How It Works (?)", UiWidgets.PillButton.Variant.OUTLINE, 20);
        howItWorksBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        howItWorksBtn.setAlignmentX(LEFT_ALIGNMENT);
        howItWorksBtn.addActionListener(e -> {
            if (onHelpRequested != null) {
                onHelpRequested.run();
            }
        });

        UiWidgets.RoundedPanel dsaToggleCard = new UiWidgets.RoundedPanel(
                12, () -> Theme.SURFACE_SOFT_ROW, () -> Theme.BORDER_HAIRLINE);
        dsaToggleCard.setLayout(new BorderLayout());
        dsaToggleCard.setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 8));
        dsaToggleCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        dsaToggleCard.setAlignmentX(LEFT_ALIGNMENT);

        dsaToggleSwitch = new UiWidgets.DsaToggleSwitch("DSA Mode", enabled -> {
            if (onDsaModeToggled != null) {
                onDsaModeToggled.accept(enabled);
            }
        });
        dsaToggleCard.add(dsaToggleSwitch, BorderLayout.CENTER);

        UiWidgets.RoundedPanel darkToggleCard = new UiWidgets.RoundedPanel(
                12, () -> Theme.SURFACE_SOFT_ROW, () -> Theme.BORDER_HAIRLINE);
        darkToggleCard.setLayout(new BorderLayout());
        darkToggleCard.setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 8));
        darkToggleCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        darkToggleCard.setAlignmentX(LEFT_ALIGNMENT);

        darkToggleSwitch = new UiWidgets.DsaToggleSwitch("Dark Mode", enabled -> {
            if (onDarkModeToggled != null) {
                onDarkModeToggled.accept(enabled);
            }
        });
        darkToggleCard.add(darkToggleSwitch, BorderLayout.CENTER);

        statusCard = new UiWidgets.RoundedPanel(
                14,
                () -> Theme.ORANGE_SOFT_BG,
                () -> Theme.isDarkMode() ? Theme.BANNER_BORDER : new Color(0xF6, 0xD2, 0xB2));
        statusCard.setLayout(new BoxLayout(statusCard, BoxLayout.Y_AXIS));
        statusCard.setBorder(BorderFactory.createEmptyBorder(11, 10, 11, 10));
        statusCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        statusCard.setAlignmentX(LEFT_ALIGNMENT);

        statusTitleLabel = new JLabel("Hub Summary", JLabel.CENTER);
        statusTitleLabel.setFont(Theme.FONT_SMALL_BOLD);
        statusTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        statusTitleLabel.setAlignmentX(CENTER_ALIGNMENT);
        statusTitleLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

        statusSubLabel = new JLabel("0 Total \u2022 0 Waiting", JLabel.CENTER);
        statusSubLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        statusSubLabel.setForeground(Theme.ORANGE_SOFT_TEXT);
        statusSubLabel.setAlignmentX(CENTER_ALIGNMENT);
        statusSubLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

        statusCard.add(statusTitleLabel);
        statusCard.add(Box.createVerticalStrut(2));
        statusCard.add(statusSubLabel);

        bottomWrapper.add(howItWorksBtn);
        bottomWrapper.add(Box.createVerticalStrut(8));
        bottomWrapper.add(dsaToggleCard);
        bottomWrapper.add(Box.createVerticalStrut(6));
        bottomWrapper.add(darkToggleCard);
        bottomWrapper.add(Box.createVerticalStrut(10));
        bottomWrapper.add(statusCard);

        add(topWrapper, BorderLayout.NORTH);
        add(bottomWrapper, BorderLayout.SOUTH);

        setActiveTab(NavTab.LIVE_HUB);
        setDsaMode(false);
    }

    public void setActiveTab(NavTab tab) {
        liveHubButton.setActive(tab == NavTab.LIVE_HUB);
        manifestButton.setActive(tab == NavTab.MANIFEST_SORT);
        diagnosticsButton.setActive(tab == NavTab.DIAGNOSTICS);
        repaint();
    }

    public void setDsaMode(boolean enabled) {
        this.dsaMode = enabled;
        dsaToggleSwitch.setSelected(enabled);
        liveHubButton.setDsaMode(enabled);
        manifestButton.setDsaMode(enabled);
        diagnosticsButton.setDsaMode(enabled);
        updateHubStatusSummary(lastTotalParcels, lastQueuedCount);
        revalidate();
        repaint();
    }

    public void setDarkMode(boolean enabled) {
        darkToggleSwitch.setSelected(enabled);
        applyTheme();
    }

    public void applyTheme() {
        setBackground(Theme.SURFACE_WHITE);
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER_HAIRLINE));
        brandTitle.setForeground(Theme.TEXT_PRIMARY);
        statusTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        statusSubLabel.setForeground(Theme.ORANGE_SOFT_TEXT);
        liveHubButton.applyTheme();
        manifestButton.applyTheme();
        diagnosticsButton.applyTheme();
        repaint();
    }

    public void updateHubStatusSummary(int totalParcels, int queuedCount) {
        this.lastTotalParcels = totalParcels;
        this.lastQueuedCount = queuedCount;
        if (dsaMode) {
            statusTitleLabel.setText("Optimized Hub Status");
            statusSubLabel.setText(totalParcels + " Indexed \u2022 " + queuedCount + " Queued (3 DS)");
        } else {
            statusTitleLabel.setText("Hub Summary");
            statusSubLabel.setText(totalParcels + " Total \u2022 " + queuedCount + " Waiting");
        }
        statusCard.revalidate();
        statusCard.repaint();
    }

    private class NavButton extends JPanel {
        private final NavTab tab;
        private final JPanel labelStack;
        private final JLabel primaryLabel;
        private final JLabel subtitleLabel;
        private boolean active;
        private boolean hovered;

        NavButton(NavTab tab) {
            this.tab = tab;
            setOpaque(false);
            setLayout(new BorderLayout(10, 0));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 10));
            setMaximumSize(new Dimension(240, 44));

            JComponent icon = new JComponent() {
                @Override
                public Dimension getPreferredSize() {
                    return new Dimension(18, 18);
                }

                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    Theme.enableHighQuality(g2);
                    g2.setColor(active ? Theme.TEXT_PRIMARY : Theme.TEXT_MUTED);
                    drawTabIcon(g2, tab);
                    g2.dispose();
                }
            };

            labelStack = new JPanel();
            labelStack.setOpaque(false);
            labelStack.setLayout(new BoxLayout(labelStack, BoxLayout.Y_AXIS));

            primaryLabel = new JLabel(tab.getPrimaryLabel());
            primaryLabel.setFont(Theme.FONT_SMALL);
            primaryLabel.setForeground(Theme.TEXT_SECONDARY);
            primaryLabel.setAlignmentX(LEFT_ALIGNMENT);
            primaryLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

            subtitleLabel = new JLabel(tab.getDsaSubtitle());
            subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            subtitleLabel.setForeground(Theme.TEXT_SECONDARY);
            subtitleLabel.setAlignmentX(LEFT_ALIGNMENT);
            subtitleLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
            subtitleLabel.setVisible(false);

            labelStack.add(primaryLabel);
            labelStack.add(Box.createVerticalStrut(2));
            labelStack.add(subtitleLabel);

            add(icon, BorderLayout.WEST);
            add(labelStack, BorderLayout.CENTER);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (listener != null) {
                        listener.onTabSelected(tab);
                    }
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            applyTheme();
            labelStack.revalidate();
            revalidate();
            repaint();
        }

        void applyTheme() {
            primaryLabel.setFont(active ? Theme.FONT_BODY_BOLD : Theme.FONT_SMALL);
            primaryLabel.setForeground(active ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY);
            subtitleLabel.setForeground(Theme.TEXT_SECONDARY);
            repaint();
        }

        void setDsaMode(boolean enabled) {
            subtitleLabel.setVisible(enabled);
            setMaximumSize(new Dimension(240, enabled ? 62 : 44));
            labelStack.revalidate();
            revalidate();
            if (getParent() != null) {
                getParent().revalidate();
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.enableHighQuality(g2);

            if (active || hovered) {
                Color bg = active ? Theme.SURFACE_WARM_TINT : Theme.SURFACE_SOFT_ROW;
                g2.setColor(bg);
                g2.fillRoundRect(10, 2, getWidth() - 12, getHeight() - 4, 12, 12);
            }

            if (active) {
                g2.setPaint(new GradientPaint(0, 6, Theme.ORANGE_START, 0, getHeight() - 6, Theme.ORANGE_END));
                g2.fillRoundRect(0, 7, 4, getHeight() - 14, 4, 4);
            }

            g2.dispose();
            super.paintComponent(g);
        }

        private void drawTabIcon(Graphics2D g2, NavTab tab) {
            g2.setStroke(new BasicStroke(1.6f));
            switch (tab) {
                case LIVE_HUB:
                    Polygon roof = new Polygon(new int[]{2, 9, 16}, new int[]{8, 2, 8}, 3);
                    g2.fillPolygon(roof);
                    g2.fillRect(4, 8, 10, 8);
                    break;
                case MANIFEST_SORT:
                    g2.fillRect(2, 3, 3, 3);
                    g2.drawLine(7, 4, 16, 4);
                    g2.fillRect(2, 8, 3, 3);
                    g2.drawLine(7, 9, 16, 9);
                    g2.fillRect(2, 13, 3, 3);
                    g2.drawLine(7, 14, 16, 14);
                    break;
                case DIAGNOSTICS:
                    g2.fillOval(2, 2, 14, 14);
                    g2.setColor(Theme.SURFACE_WHITE);
                    g2.drawLine(9, 5, 9, 10);
                    g2.fillRect(8, 12, 2, 2);
                    break;
            }
        }
    }
}
