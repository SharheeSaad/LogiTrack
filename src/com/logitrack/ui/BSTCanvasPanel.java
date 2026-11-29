package com.logitrack.ui;

import com.logitrack.datastructures.ParcelBST;
import com.logitrack.engine.LogiTrackEngine;
import com.logitrack.model.Parcel;
import com.logitrack.model.ParcelStatus;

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
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.QuadCurve2D;

/**
 * Custom anti-aliased Graphics2D Binary Search Tree visualizer for the Package Lookup Map.
 * Features directional guidance, status-colored node rings, hover tooltips,
 * golden-green active search ring, a selected parcel detail card, and in-order scan controls.
 */
public class BSTCanvasPanel extends JPanel {

    public interface SelectionActionListener {
        void onNodeSelected(Parcel parcel);
        void onDeleteRequested(int trackingId);
        void onInOrderRequested();
    }

    private static final int MAX_RENDERED_NODES = 256;

    private final LogiTrackEngine engine;
    private final SelectionActionListener actionListener;
    private final TreeDrawingSurface drawingSurface;

    private final UiWidgets.RoundedPanel directionPill;
    private final JLabel dirLabel;
    private final JLabel[] legendTextLabels = new JLabel[3];

    private final UiWidgets.RoundedPanel detailCard;
    private final JLabel detailPrimaryLabel;
    private final UiWidgets.BadgeLabel detailStatusBadge;
    private final JLabel detailSecondaryLabel;

    private final UiWidgets.RoundedPanel navPill;
    private final JLabel prevArrow;
    private final JLabel nextArrow;
    private final JLabel navStatusLabel;
    private final UiWidgets.PillButton inOrderBtn;
    private final UiWidgets.PillButton deleteBtn;

    private boolean dsaMode = false;
    private int highlightedTrackingId = -1;
    private String searchMetricText = "";

    public BSTCanvasPanel(LogiTrackEngine engine, SelectionActionListener actionListener) {
        this.engine = engine;
        this.actionListener = actionListener;
        setOpaque(false);
        setLayout(new BorderLayout(0, 8));

        // --- Top Legend Strip ---
        JPanel legendPanel = new JPanel();
        legendPanel.setOpaque(false);
        legendPanel.setLayout(new BoxLayout(legendPanel, BoxLayout.Y_AXIS));

        directionPill = new UiWidgets.RoundedPanel(16, () -> Theme.SURFACE_WARM_TINT, () -> Theme.BORDER_HAIRLINE);
        directionPill.setLayout(new FlowLayout(FlowLayout.CENTER, 8, 3));
        directionPill.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        directionPill.setAlignmentX(CENTER_ALIGNMENT);
        dirLabel = new JLabel("\u2190 Smaller IDs go Left   |   Larger IDs go Right \u2192");
        dirLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        dirLabel.setForeground(Theme.TEXT_SECONDARY);
        directionPill.add(dirLabel);

        JPanel dotsRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 2));
        dotsRow.setOpaque(false);
        dotsRow.setAlignmentX(CENTER_ALIGNMENT);
        dotsRow.add(createLegendItem("Waiting", Theme.BST_STATUS_WAITING, 0));
        dotsRow.add(createLegendItem("In Van", Theme.BST_STATUS_LOADED, 1));
        dotsRow.add(createLegendItem("Dispatched", Theme.BST_STATUS_DISPATCHED, 2));

        legendPanel.add(directionPill);
        legendPanel.add(Box.createVerticalStrut(4));
        legendPanel.add(dotsRow);

        drawingSurface = new TreeDrawingSurface();

        // --- Selected Parcel Detail Card + Navigation Bar ---
        JPanel southStack = new JPanel();
        southStack.setOpaque(false);
        southStack.setLayout(new BoxLayout(southStack, BoxLayout.Y_AXIS));

        detailCard = new UiWidgets.RoundedPanel(14, () -> Theme.SURFACE_SOFT_ROW, () -> Theme.BORDER_HAIRLINE);
        detailCard.setLayout(new BorderLayout(8, 4));
        detailCard.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        detailCard.setPreferredSize(new Dimension(0, 62));
        detailCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        detailCard.setAlignmentX(LEFT_ALIGNMENT);

        JPanel detailTopRow = new JPanel(new BorderLayout(8, 0));
        detailTopRow.setOpaque(false);

        detailPrimaryLabel = new JLabel("No parcel selected");
        detailPrimaryLabel.setFont(Theme.FONT_BODY_BOLD);
        detailPrimaryLabel.setForeground(Theme.TEXT_PRIMARY);

        detailStatusBadge = new UiWidgets.BadgeLabel("Ready", Theme.SURFACE_WARM_TINT, Theme.TEXT_SECONDARY);
        detailStatusBadge.setVisible(false);

        detailTopRow.add(detailPrimaryLabel, BorderLayout.CENTER);
        detailTopRow.add(detailStatusBadge, BorderLayout.EAST);

        detailSecondaryLabel = new JLabel("Click any circle above or use < Prev / Next > to inspect a package.");
        detailSecondaryLabel.setFont(Theme.FONT_SMALL);
        detailSecondaryLabel.setForeground(Theme.TEXT_SECONDARY);

        detailCard.add(detailTopRow, BorderLayout.NORTH);
        detailCard.add(detailSecondaryLabel, BorderLayout.CENTER);

        JPanel bottomBar = new JPanel(new BorderLayout(8, 0));
        bottomBar.setOpaque(false);
        bottomBar.setAlignmentX(LEFT_ALIGNMENT);

        navPill = new UiWidgets.RoundedPanel(22, () -> Theme.SURFACE_WARM_TINT, () -> Theme.BORDER_HAIRLINE);
        navPill.setLayout(new BorderLayout(6, 0));
        navPill.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));

        prevArrow = createNavArrow("< Prev", () -> stepInOrder(-1));
        nextArrow = createNavArrow("Next >", () -> stepInOrder(1));

        navStatusLabel = new JLabel("Browse by ID", JLabel.CENTER);
        navStatusLabel.setFont(Theme.FONT_SMALL);
        navStatusLabel.setForeground(Theme.TEXT_SECONDARY);

        navPill.add(prevArrow, BorderLayout.WEST);
        navPill.add(navStatusLabel, BorderLayout.CENTER);
        navPill.add(nextArrow, BorderLayout.EAST);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightControls.setOpaque(false);

        inOrderBtn = new UiWidgets.PillButton("View Sorted List", UiWidgets.PillButton.Variant.OUTLINE, 20);
        inOrderBtn.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        inOrderBtn.addActionListener(e -> {
            if (actionListener != null) {
                actionListener.onInOrderRequested();
            }
        });

        deleteBtn = new UiWidgets.PillButton("Remove", UiWidgets.PillButton.Variant.DANGER_OUTLINE, 20);
        deleteBtn.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        deleteBtn.setEnabled(false);
        deleteBtn.addActionListener(e -> {
            if (actionListener != null && highlightedTrackingId > 0) {
                actionListener.onDeleteRequested(highlightedTrackingId);
            }
        });

        rightControls.add(inOrderBtn);
        rightControls.add(deleteBtn);

        bottomBar.add(navPill, BorderLayout.CENTER);
        bottomBar.add(rightControls, BorderLayout.EAST);

        southStack.add(detailCard);
        southStack.add(Box.createVerticalStrut(8));
        southStack.add(bottomBar);

        add(legendPanel, BorderLayout.NORTH);
        add(drawingSurface, BorderLayout.CENTER);
        add(southStack, BorderLayout.SOUTH);
    }

    private JPanel createLegendItem(String labelText, Color dotColor, int slotIndex) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        item.setOpaque(false);
        JComponent dot = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(10, 10);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.enableHighQuality(g2);
                g2.setColor(dotColor);
                g2.fillOval(1, 1, 8, 8);
                g2.dispose();
            }
        };
        JLabel text = new JLabel(labelText);
        text.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        text.setForeground(Theme.TEXT_SECONDARY);
        legendTextLabels[slotIndex] = text;
        item.add(dot);
        item.add(text);
        return item;
    }

    private JLabel createNavArrow(String text, Runnable onClick) {
        JLabel arrow = new JLabel(text, JLabel.CENTER);
        arrow.setFont(Theme.FONT_SMALL_BOLD);
        arrow.setForeground(Theme.TEXT_SECONDARY);
        arrow.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        arrow.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        arrow.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                arrow.setForeground(Theme.ORANGE_PRIMARY);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                arrow.setForeground(Theme.TEXT_SECONDARY);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                onClick.run();
            }
        });
        return arrow;
    }

    public void applyTheme() {
        dirLabel.setForeground(Theme.TEXT_SECONDARY);
        for (int i = 0; i < legendTextLabels.length; i++) {
            if (legendTextLabels[i] != null) {
                legendTextLabels[i].setForeground(Theme.TEXT_SECONDARY);
            }
        }
        prevArrow.setForeground(Theme.TEXT_SECONDARY);
        nextArrow.setForeground(Theme.TEXT_SECONDARY);
        detailSecondaryLabel.setForeground(Theme.TEXT_SECONDARY);
        refreshView();
        repaint();
    }

    public void setDsaMode(boolean dsaMode) {
        this.dsaMode = dsaMode;
        inOrderBtn.setText(dsaMode ? "In-Order" : "View Sorted List");
        deleteBtn.setText(dsaMode ? "Delete" : "Remove");
        refreshView();
    }

    private void stepInOrder(int direction) {
        Parcel[] sorted = engine.getInOrderManifest();
        if (sorted.length == 0) {
            setHighlightedParcel(-1, "");
            return;
        }
        int currentIndex = -1;
        for (int i = 0; i < sorted.length; i++) {
            if (sorted[i].getTrackingId() == highlightedTrackingId) {
                currentIndex = i;
                break;
            }
        }
        int nextIndex;
        if (currentIndex == -1) {
            nextIndex = direction >= 0 ? 0 : sorted.length - 1;
        } else {
            nextIndex = (currentIndex + direction + sorted.length) % sorted.length;
        }
        Parcel chosen = sorted[nextIndex];
        setHighlightedParcel(chosen.getTrackingId(), "");
        if (actionListener != null) {
            actionListener.onNodeSelected(chosen);
        }
    }

    public void setHighlightedParcel(int trackingId, String metricHint) {
        this.highlightedTrackingId = trackingId;
        this.searchMetricText = metricHint == null ? "" : metricHint;
        refreshSelectionState();
        repaint();
    }

    public void refreshView() {
        refreshSelectionState();
        drawingSurface.repaint();
    }

    private void refreshSelectionState() {
        Parcel[] all = engine.getInOrderManifest();
        Parcel matched = null;
        int matchedIndex = -1;
        for (int i = 0; i < all.length; i++) {
            if (all[i].getTrackingId() == highlightedTrackingId) {
                matched = all[i];
                matchedIndex = i;
                break;
            }
        }

        if (matched == null) {
            detailStatusBadge.setVisible(false);
            if (highlightedTrackingId > 0 && !searchMetricText.isEmpty()) {
                detailPrimaryLabel.setText(Theme.formatParcelId(highlightedTrackingId, dsaMode) + " \u2014 Not Found");
                detailPrimaryLabel.setForeground(Theme.PRIORITY_CRITICAL);
                detailSecondaryLabel.setText(searchMetricText);
                navStatusLabel.setText("Browse by ID (" + all.length + ")");
            } else {
                highlightedTrackingId = -1;
                detailPrimaryLabel.setText(all.length == 0 ? "Lookup directory is empty" : "Select a package on the map");
                detailPrimaryLabel.setForeground(Theme.TEXT_PRIMARY);
                detailSecondaryLabel.setText("Click any circle above or use < Prev / Next > to inspect a package.");
                navStatusLabel.setText(all.length == 0 ? "Empty" : "Browse by ID (" + all.length + ")");
            }
            detailCard.setThemeSuppliers(() -> Theme.SURFACE_SOFT_ROW, () -> Theme.BORDER_HAIRLINE);
            deleteBtn.setEnabled(false);
        } else {
            String formattedId = Theme.formatParcelId(matched.getTrackingId(), dsaMode);
            detailPrimaryLabel.setText(formattedId + " \u2014 " + matched.getCargoItem());
            detailPrimaryLabel.setForeground(Theme.TEXT_PRIMARY);

            String statusText = engine.getParcelFriendlyStatus(matched);
            Color statusColor = getStatusRingColor(matched.getStatus());
            Color statusBg = matched.getStatus() == ParcelStatus.DISPATCHED
                    ? Theme.PASS_BG
                    : (matched.getStatus() == ParcelStatus.LOADED_IN_BAY ? Theme.CHIP_BLUE_BG : Theme.ORANGE_SOFT_BG);
            detailStatusBadge.setText(statusText);
            detailStatusBadge.setBadgeColors(statusBg, statusColor, null);
            detailStatusBadge.setVisible(true);

            String baseDetails = String.format("For: %s \u2022 %s \u2022 %.2f kg \u2022 %s",
                    matched.getRecipientName(),
                    matched.getDestinationZone(),
                    matched.getWeightKg(),
                    matched.getPriority().getDisplayLabel(dsaMode));
            if (dsaMode && !searchMetricText.isEmpty()) {
                baseDetails += " \u2022 " + searchMetricText;
            }
            detailSecondaryLabel.setText(baseDetails);
            detailSecondaryLabel.setForeground(Theme.TEXT_SECONDARY);
            detailCard.setThemeSuppliers(() -> Theme.SURFACE_SOFT_ROW, () -> Theme.BST_ACTIVE_RING);

            navStatusLabel.setText(String.format("Browse by ID (%d of %d)", matchedIndex + 1, all.length));
            navStatusLabel.setForeground(Theme.TEXT_SECONDARY);
            deleteBtn.setEnabled(true);
        }
    }

    private Color getStatusRingColor(ParcelStatus status) {
        if (status == null) {
            return Theme.BST_STATUS_WAITING;
        }
        switch (status) {
            case LOADED_IN_BAY:
                return Theme.BST_STATUS_LOADED;
            case DISPATCHED:
                return Theme.BST_STATUS_DISPATCHED;
            case IN_QUEUE:
            default:
                return Theme.BST_STATUS_WAITING;
        }
    }

    private static class NodeHit {
        final Parcel parcel;
        final int x;
        final int y;
        final int radius;

        NodeHit(Parcel parcel, int x, int y, int radius) {
            this.parcel = parcel;
            this.x = x;
            this.y = y;
            this.radius = radius;
        }
    }

    private class TreeDrawingSurface extends JPanel {
        private final NodeHit[] hitNodes = new NodeHit[MAX_RENDERED_NODES];
        private int hitCount = 0;

        TreeDrawingSurface() {
            setOpaque(false);
            setToolTipText("");
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    NodeHit hit = findNodeAt(e.getX(), e.getY());
                    if (hit != null) {
                        setHighlightedParcel(hit.parcel.getTrackingId(), "");
                        if (actionListener != null) {
                            actionListener.onNodeSelected(hit.parcel);
                        }
                    }
                }
            });
        }

        @Override
        public String getToolTipText(MouseEvent e) {
            NodeHit hit = findNodeAt(e.getX(), e.getY());
            if (hit == null) {
                return null;
            }
            Parcel p = hit.parcel;
            return Theme.formatParcelId(p.getTrackingId(), dsaMode)
                    + " \u2014 " + p.getCargoItem()
                    + " (" + p.getRecipientName() + ") \u2022 "
                    + engine.getParcelFriendlyStatus(p);
        }

        private NodeHit findNodeAt(int mx, int my) {
            for (int i = 0; i < hitCount; i++) {
                NodeHit hit = hitNodes[i];
                int dx = mx - hit.x;
                int dy = my - hit.y;
                if (dx * dx + dy * dy <= (hit.radius + 6) * (hit.radius + 6)) {
                    return hit;
                }
            }
            return null;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.enableHighQuality(g2);

            hitCount = 0;
            ParcelBST.BSTNode root = engine.getBSTRoot();
            if (root == null) {
                g2.setFont(Theme.FONT_BODY);
                g2.setColor(Theme.TEXT_SECONDARY);
                String emptyMsg = "No parcels indexed yet. Click Load Demo Data or + Add Parcel.";
                FontMetrics fm = g2.getFontMetrics();
                int tx = Math.max(12, (getWidth() - fm.stringWidth(emptyMsg)) / 2);
                int ty = getHeight() / 2;
                g2.drawString(emptyMsg, tx, ty);
                g2.dispose();
                return;
            }

            int height = Math.max(0, engine.getBSTHeight());
            int w = getWidth();
            int h = getHeight();
            int topMargin = 34;
            int bottomMargin = 34;
            int usableHeight = Math.max(110, h - topMargin - bottomMargin);
            int levelGap = height == 0 ? 0 : Math.min(68, Math.max(44, usableHeight / Math.max(1, height)));
            int radius = height >= 4 ? 19 : 22;
            int initialOffset = Math.max(46, (w - 90) / 4);

            drawEdges(g2, root, w / 2, topMargin, initialOffset, levelGap, highlightedTrackingId > 0);
            drawNodes(g2, root, w / 2, topMargin, initialOffset, levelGap, radius);

            g2.dispose();
        }

        private void drawEdges(Graphics2D g2, ParcelBST.BSTNode node, int x, int y,
                               int xOffset, int levelGap, boolean traceTargetPath) {
            if (node == null) {
                return;
            }
            int nextOffset = Math.max(26, xOffset / 2);
            int childY = y + levelGap;
            int nodeId = node.getData().getTrackingId();

            if (node.getLeft() != null) {
                int childX = x - xOffset;
                boolean onPath = traceTargetPath && highlightedTrackingId < nodeId
                        && containsId(node.getLeft(), highlightedTrackingId);
                drawCurvedLink(g2, x, y, childX, childY, onPath);
                drawEdges(g2, node.getLeft(), childX, childY, nextOffset, levelGap, onPath);
            }

            if (node.getRight() != null) {
                int childX = x + xOffset;
                boolean onPath = traceTargetPath && highlightedTrackingId > nodeId
                        && containsId(node.getRight(), highlightedTrackingId);
                drawCurvedLink(g2, x, y, childX, childY, onPath);
                drawEdges(g2, node.getRight(), childX, childY, nextOffset, levelGap, onPath);
            }
        }

        private void drawCurvedLink(Graphics2D g2, int x1, int y1, int x2, int y2, boolean highlighted) {
            g2.setColor(highlighted ? Theme.BST_ACTIVE_RING : Theme.BST_LINK);
            g2.setStroke(new BasicStroke(highlighted ? 2.2f : 1.5f));
            float ctrlX = (x1 + x2) / 2.0f;
            float ctrlY = y1 + (y2 - y1) * 0.35f;
            g2.draw(new QuadCurve2D.Float(x1, y1, ctrlX, ctrlY, x2, y2));
        }

        private void drawNodes(Graphics2D g2, ParcelBST.BSTNode node, int x, int y,
                               int xOffset, int levelGap, int radius) {
            if (node == null) {
                return;
            }
            int nextOffset = Math.max(26, xOffset / 2);
            drawNodes(g2, node.getLeft(), x - xOffset, y + levelGap, nextOffset, levelGap, radius);
            drawNodes(g2, node.getRight(), x + xOffset, y + levelGap, nextOffset, levelGap, radius);

            Parcel parcel = node.getData();
            boolean isActive = parcel.getTrackingId() == highlightedTrackingId;
            int drawRadius = isActive ? radius + 3 : radius;

            if (isActive) {
                g2.setColor(Theme.BST_ACTIVE_HALO);
                g2.fillOval(x - drawRadius - 10, y - drawRadius - 10, (drawRadius + 10) * 2, (drawRadius + 10) * 2);
                g2.setColor(Theme.BST_ACTIVE_RING);
                g2.setStroke(new BasicStroke(2.4f));
                g2.drawOval(x - drawRadius - 4, y - drawRadius - 4, (drawRadius + 4) * 2, (drawRadius + 4) * 2);

                g2.setColor(Theme.BST_ACTIVE_FILL);
                g2.fillOval(x - drawRadius, y - drawRadius, drawRadius * 2, drawRadius * 2);

                g2.setColor(Color.WHITE);
                if (dsaMode) {
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                    drawCenteredTwoLineLabel(g2, "PKG-", String.valueOf(parcel.getTrackingId()), x, y);
                } else {
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                    drawCenteredText(g2, "#" + parcel.getTrackingId(), x, y);
                }
            } else {
                g2.setColor(new Color(0, 0, 0, 14));
                g2.fillOval(x - drawRadius, y - drawRadius + 2, drawRadius * 2, drawRadius * 2);

                g2.setColor(Theme.SURFACE_WHITE);
                g2.fillOval(x - drawRadius, y - drawRadius, drawRadius * 2, drawRadius * 2);

                g2.setColor(getStatusRingColor(parcel.getStatus()));
                g2.setStroke(new BasicStroke(2.3f));
                g2.drawOval(x - drawRadius, y - drawRadius, drawRadius * 2, drawRadius * 2);

                g2.setColor(Theme.TEXT_PRIMARY);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                drawCenteredText(g2, String.valueOf(parcel.getTrackingId()), x, y);
            }

            if (hitCount < MAX_RENDERED_NODES) {
                hitNodes[hitCount++] = new NodeHit(parcel, x, y, drawRadius);
            }
        }

        private boolean containsId(ParcelBST.BSTNode node, int targetId) {
            ParcelBST.BSTNode cur = node;
            while (cur != null) {
                int id = cur.getData().getTrackingId();
                if (id == targetId) {
                    return true;
                }
                cur = targetId < id ? cur.getLeft() : cur.getRight();
            }
            return false;
        }

        private void drawCenteredText(Graphics2D g2, String text, int cx, int cy) {
            FontMetrics fm = g2.getFontMetrics();
            int tx = cx - fm.stringWidth(text) / 2;
            int ty = cy + (fm.getAscent() - fm.getDescent()) / 2;
            g2.drawString(text, tx, ty);
        }

        private void drawCenteredTwoLineLabel(Graphics2D g2, String line1, String line2, int cx, int cy) {
            FontMetrics fm = g2.getFontMetrics();
            int w1 = fm.stringWidth(line1);
            int w2 = fm.stringWidth(line2);
            g2.drawString(line1, cx - w1 / 2, cy - 2);
            g2.drawString(line2, cx - w2 / 2, cy + fm.getAscent() - 1);
        }
    }
}
