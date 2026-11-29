package com.logitrack.ui;

import com.logitrack.algorithms.ParcelBinarySearch;
import com.logitrack.algorithms.SearchResult;
import com.logitrack.algorithms.SortCriteria;
import com.logitrack.engine.LogiTrackEngine;
import com.logitrack.engine.ManifestResult;
import com.logitrack.model.Parcel;
import com.logitrack.model.PriorityLevel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;

/**
 * Tab 2 ("All Shipments" / "Manifest &amp; Sort") displaying live shipment totals,
 * custom recursive {@link com.logitrack.algorithms.ParcelMergeSort} controls,
 * a 7-column manifest table, and {@link ParcelBinarySearch} warm-amber row highlighting.
 */
public class ManifestSortPanel extends JPanel {

    private static class SortOption {
        final String display;
        final String shortTitle;
        final SortCriteria criteria;

        SortOption(String display, String shortTitle, SortCriteria criteria) {
            this.display = display;
            this.shortTitle = shortTitle;
            this.criteria = criteria;
        }

        @Override
        public String toString() {
            return display;
        }
    }

    private final LogiTrackEngine engine;
    private final JLabel titleLabel;
    private final UiWidgets.SearchPillField searchField;
    private final UiWidgets.PillButton syncBtn;
    private final UiWidgets.PillButton mergeSortBtn;

    private final UiWidgets.MetricCard totalParcelsCard;
    private final UiWidgets.MetricCard sortAlgoCard;
    private final UiWidgets.MetricCard searchEffCard;

    private final JComboBox<SortOption> sortByCombo;
    private final JComboBox<String> zoneFilterCombo;
    private final UiWidgets.BadgeLabel sortTimePill;
    private final UiWidgets.RoundedPanel tableCard;
    private final JScrollPane tableScroll;
    private final ManifestTableModel tableModel;
    private final JTable manifestTable;

    private boolean dsaMode = false;
    private Parcel[] currentSortedAll = new Parcel[0];
    private double lastSortMillis = 0.0;
    private int highlightedTrackingId = -1;
    private int lastSearchedTargetId = -1;
    private boolean lastSearchFound = false;
    private boolean hasSearchedOnce = false;
    private int lastBinarySearchSteps = 0;
    private int lastSearchTotalRecords = 0;

    public ManifestSortPanel(LogiTrackEngine engine) {
        this.engine = engine;
        setBackground(Theme.CANVAS_BG);
        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // --- Header Toolbar ---
        JPanel headerBar = new JPanel(new BorderLayout(16, 0));
        headerBar.setOpaque(false);

        titleLabel = new JLabel("All Shipments");
        titleLabel.setFont(Theme.FONT_PAGE_TITLE);
        titleLabel.setForeground(Theme.TEXT_PRIMARY);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightActions.setOpaque(false);

        searchField = new UiWidgets.SearchPillField("Find package by ID (e.g. 4000)...", 24);
        searchField.setPreferredSize(new Dimension(310, 36));
        searchField.getTextField().addActionListener(e -> performBinarySearch());

        syncBtn = new UiWidgets.PillButton("Reset to ID Order", UiWidgets.PillButton.Variant.OUTLINE);
        syncBtn.addActionListener(e -> syncFromBstInOrder());

        mergeSortBtn = new UiWidgets.PillButton("Apply Sort", UiWidgets.PillButton.Variant.PRIMARY_ORANGE);
        mergeSortBtn.addActionListener(e -> runMergeSort());

        rightActions.add(searchField);
        rightActions.add(syncBtn);
        rightActions.add(mergeSortBtn);

        headerBar.add(titleLabel, BorderLayout.WEST);
        headerBar.add(rightActions, BorderLayout.EAST);

        // --- Top Live Algorithm Metrics Strip ---
        JPanel metricsStrip = new JPanel(new GridLayout(1, 3, 14, 0));
        metricsStrip.setOpaque(false);

        totalParcelsCard = new UiWidgets.MetricCard("Total Packages", "0 Tracked", "0 Waiting");
        sortAlgoCard = new UiWidgets.MetricCard("Current Order", "Heaviest First", "Sorted in 0.00 ms");
        searchEffCard = new UiWidgets.MetricCard("Last Search", "Ready", "Type any tracking ID above");

        metricsStrip.add(totalParcelsCard);
        metricsStrip.add(sortAlgoCard);
        metricsStrip.add(searchEffCard);

        // --- Filter & MergeSort Controls Bar ---
        JPanel controlsRow = new JPanel(new BorderLayout(12, 0));
        controlsRow.setOpaque(false);

        JPanel leftDropdowns = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftDropdowns.setOpaque(false);

        sortByCombo = new JComboBox<>(new SortOption[]{
                new SortOption("Sort By:  Weight (High to Low)", "Heaviest First", SortCriteria.WEIGHT_DESC),
                new SortOption("Sort By:  Weight (Low to High)", "Lightest First", SortCriteria.WEIGHT_ASC),
                new SortOption("Sort By:  Tracking ID (Ascending)", "Tracking ID (Asc)", SortCriteria.TRACKING_ID),
                new SortOption("Sort By:  Destination Zone (A-Z)", "Zone (A-Z)", SortCriteria.DESTINATION_ZONE),
                new SortOption("Sort By:  Priority Tier (FIFO)", "Priority (Urgent First)", SortCriteria.PRIORITY_ORDER)
        });
        UiWidgets.styleComboBox(sortByCombo);
        sortByCombo.addActionListener(e -> runMergeSort());

        zoneFilterCombo = new JComboBox<>(new String[]{
                "Zone:  All Zones", "Zone:  Zone-A", "Zone:  Zone-B", "Zone:  Zone-C", "Zone:  Zone-D"
        });
        UiWidgets.styleComboBox(zoneFilterCombo);
        zoneFilterCombo.addActionListener(e -> applyZoneFilter());

        leftDropdowns.add(sortByCombo);
        leftDropdowns.add(zoneFilterCombo);

        sortTimePill = new UiWidgets.BadgeLabel("Sort Time: 0.00 ms",
                Theme.SURFACE_WARM_TINT, Theme.TEXT_PRIMARY, Theme.BORDER_HAIRLINE, 20);
        sortTimePill.setFont(Theme.FONT_SMALL_BOLD);
        sortTimePill.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));

        controlsRow.add(leftDropdowns, BorderLayout.WEST);
        controlsRow.add(sortTimePill, BorderLayout.EAST);

        // --- Manifest Table Card ---
        tableCard = new UiWidgets.RoundedPanel(18, () -> Theme.SURFACE_WHITE, () -> Theme.BORDER_HAIRLINE);
        tableCard.setDrawShadow(true);
        tableCard.setLayout(new BorderLayout());
        tableCard.setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));

        tableModel = new ManifestTableModel();
        manifestTable = new JTable(tableModel) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        configureTableAppearance();

        tableScroll = new JScrollPane(manifestTable);
        tableScroll.setColumnHeaderView(manifestTable.getTableHeader());
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        tableScroll.getViewport().setBackground(Theme.SURFACE_WHITE);
        tableScroll.setBackground(Theme.SURFACE_WHITE);
        tableCard.add(tableScroll, BorderLayout.CENTER);

        JPanel topStack = new JPanel();
        topStack.setOpaque(false);
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));
        metricsStrip.setAlignmentX(LEFT_ALIGNMENT);
        controlsRow.setAlignmentX(LEFT_ALIGNMENT);
        topStack.add(metricsStrip);
        topStack.add(Box.createVerticalStrut(14));
        topStack.add(controlsRow);

        JPanel bodyWrap = new JPanel(new BorderLayout(0, 12));
        bodyWrap.setOpaque(false);
        bodyWrap.add(topStack, BorderLayout.NORTH);
        bodyWrap.add(tableCard, BorderLayout.CENTER);

        add(headerBar, BorderLayout.NORTH);
        add(bodyWrap, BorderLayout.CENTER);

        runMergeSort();
    }

    private void configureTableAppearance() {
        manifestTable.setRowHeight(46);
        manifestTable.setShowVerticalLines(false);
        manifestTable.setShowHorizontalLines(true);
        manifestTable.setGridColor(Theme.BORDER_HAIRLINE);
        manifestTable.setIntercellSpacing(new Dimension(0, 2));
        manifestTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        manifestTable.setBackground(Theme.SURFACE_WHITE);
        manifestTable.setFillsViewportHeight(true);

        JTableHeader header = manifestTable.getTableHeader();
        header.setReorderingAllowed(false);
        header.setBackground(Theme.SURFACE_WHITE);
        header.setForeground(Theme.TEXT_SECONDARY);
        header.setFont(Theme.FONT_BODY_BOLD);
        Dimension headerPref = header.getPreferredSize();
        header.setPreferredSize(new Dimension(Math.max(headerPref.width, 600), 40));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_HAIRLINE));

        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, false, false, row, column);
                lbl.setOpaque(true);
                lbl.setBackground(Theme.SURFACE_WHITE);
                lbl.setForeground(Theme.TEXT_SECONDARY);
                lbl.setFont(Theme.FONT_BODY_BOLD);
                lbl.setHorizontalAlignment(column == 5 ? JLabel.CENTER : JLabel.LEFT);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_HAIRLINE),
                        BorderFactory.createEmptyBorder(0, 14, 0, 10)
                ));
                return lbl;
            }
        });

        ManifestCellRenderer cellRenderer = new ManifestCellRenderer();
        for (int c = 0; c < manifestTable.getColumnCount(); c++) {
            manifestTable.getColumnModel().getColumn(c).setCellRenderer(cellRenderer);
        }
    }

    public void applyTheme() {
        setBackground(Theme.CANVAS_BG);
        titleLabel.setForeground(Theme.TEXT_PRIMARY);
        searchField.applyTheme();
        totalParcelsCard.applyTheme();
        sortAlgoCard.applyTheme();
        searchEffCard.applyTheme();
        UiWidgets.refreshComboBoxTheme(sortByCombo);
        UiWidgets.refreshComboBoxTheme(zoneFilterCombo);
        sortTimePill.setBadgeColors(Theme.SURFACE_WARM_TINT, Theme.TEXT_PRIMARY, Theme.BORDER_HAIRLINE);

        manifestTable.setBackground(Theme.SURFACE_WHITE);
        manifestTable.setGridColor(Theme.BORDER_HAIRLINE);
        manifestTable.getTableHeader().setBackground(Theme.SURFACE_WHITE);
        manifestTable.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_HAIRLINE));
        tableScroll.setBackground(Theme.SURFACE_WHITE);
        tableScroll.getViewport().setBackground(Theme.SURFACE_WHITE);
        manifestTable.repaint();
        repaint();
    }

    public void setDsaMode(boolean dsaMode) {
        this.dsaMode = dsaMode;
        if (dsaMode) {
            titleLabel.setText("Manifest & Sort");
            searchField.setPlaceholder("Search sorted manifest... (Binary Search)");
            syncBtn.setText("BST In-Order Sync");
            mergeSortBtn.setText("Run MergeSort");
            totalParcelsCard.setTitle("Total Indexed Parcels");
            sortAlgoCard.setTitle("Sorting Algorithm");
            searchEffCard.setTitle("Search Efficiency");
        } else {
            titleLabel.setText("All Shipments");
            searchField.setPlaceholder("Find package by ID (e.g. 4000)...");
            syncBtn.setText("Reset to ID Order");
            mergeSortBtn.setText("Apply Sort");
            totalParcelsCard.setTitle("Total Packages");
            sortAlgoCard.setTitle("Current Order");
            searchEffCard.setTitle("Last Search");
        }
        updateMetricCards();
        tableModel.fireTableDataChanged();
        manifestTable.repaint();
    }

    public void refreshData() {
        runMergeSort();
    }

    private void syncFromBstInOrder() {
        sortByCombo.setSelectedIndex(2); // Tracking ID (Ascending)
        highlightedTrackingId = -1;
        hasSearchedOnce = false;
        searchField.clearQuery();
        runMergeSort();
    }

    private void runMergeSort() {
        SortOption selected = (SortOption) sortByCombo.getSelectedItem();
        SortCriteria criteria = selected != null ? selected.criteria : SortCriteria.WEIGHT_DESC;

        ManifestResult result = engine.getPriorityPreservingManifest(criteria);
        currentSortedAll = result.getParcels();
        lastSortMillis = result.getElapsedMillis();

        updateMetricCards();
        sortTimePill.setText(String.format("Sort Time: %.2f ms", lastSortMillis));

        applyZoneFilter();
    }

    private void updateMetricCards() {
        int total = currentSortedAll.length;
        int queued = engine.getQueuedCount();
        int inBay = engine.getLoadedInBayCount();
        int dispatched = engine.getDispatchedCount();

        String subCounts = String.format("%d Waiting \u2022 %d In Van \u2022 %d Dispatched", queued, inBay, dispatched);
        if (dsaMode) {
            subCounts += " (BST In-Order)";
        }
        totalParcelsCard.setContent(total + " Tracked", subCounts);

        SortOption selected = (SortOption) sortByCombo.getSelectedItem();
        String orderTitle = selected != null ? selected.shortTitle : "Heaviest First";
        String sortSub = String.format("Sorted in %.2f ms", lastSortMillis);
        if (dsaMode) {
            sortSub += " \u2022 MergeSort O(n log n)";
        }
        sortAlgoCard.setContent(orderTitle, sortSub);

        if (!hasSearchedOnce) {
            searchEffCard.setContent("Ready", dsaMode ? "Binary Search O(log n)" : "Type any tracking ID above");
        } else if (lastSearchFound) {
            String formattedId = Theme.formatParcelId(lastSearchedTargetId, dsaMode);
            searchEffCard.setContent(
                    "Found " + formattedId + " in " + lastBinarySearchSteps + " checks",
                    dsaMode
                            ? String.format("Binary Search O(log n) \u2014 %d steps", lastBinarySearchSteps)
                            : String.format("Checked %d of %d records", lastBinarySearchSteps, lastSearchTotalRecords));
        } else if (lastSearchedTargetId <= 0) {
            searchEffCard.setContent("Invalid ID", dsaMode ? "Binary Search O(log n) \u2014 Bad key" : "Enter a valid number like 4000");
        } else {
            String formattedId = Theme.formatParcelId(lastSearchedTargetId, dsaMode);
            searchEffCard.setContent(
                    "Not Found (" + lastBinarySearchSteps + " checks)",
                    dsaMode
                            ? String.format("Binary Search O(log n) \u2014 0 hits (%s)", formattedId)
                            : "No parcel matches " + formattedId);
        }
    }

    private void applyZoneFilter() {
        String zoneRaw = (String) zoneFilterCombo.getSelectedItem();
        String targetZone = "All Zones";
        if (zoneRaw != null && zoneRaw.contains("Zone-")) {
            targetZone = zoneRaw.substring(zoneRaw.indexOf("Zone-")).trim();
        }

        Parcel[] filtered;
        if ("All Zones".equals(targetZone)) {
            filtered = currentSortedAll;
        } else {
            int matchCount = 0;
            for (int i = 0; i < currentSortedAll.length; i++) {
                if (targetZone.equalsIgnoreCase(currentSortedAll[i].getDestinationZone())) {
                    matchCount++;
                }
            }
            filtered = new Parcel[matchCount];
            int idx = 0;
            for (int i = 0; i < currentSortedAll.length; i++) {
                if (targetZone.equalsIgnoreCase(currentSortedAll[i].getDestinationZone())) {
                    filtered[idx++] = currentSortedAll[i];
                }
            }
        }

        tableModel.setRows(filtered);
        scrollToHighlightedRow();
    }

    private void performBinarySearch() {
        int targetId = Theme.parseTrackingId(searchField.getQueryText());
        hasSearchedOnce = true;
        lastSearchedTargetId = targetId;

        if (targetId <= 0) {
            highlightedTrackingId = -1;
            lastSearchFound = false;
            lastBinarySearchSteps = 0;
            updateMetricCards();
            manifestTable.repaint();
            return;
        }

        Parcel[] sortedById = engine.getInOrderManifest();
        SearchResult bsResult = ParcelBinarySearch.search(sortedById, targetId);
        lastBinarySearchSteps = bsResult.getComparisons();
        lastSearchTotalRecords = bsResult.getTotalRecords();
        lastSearchFound = bsResult.isFound();

        if (bsResult.isFound()) {
            highlightedTrackingId = targetId;
            if (!isVisibleInTable(targetId)) {
                zoneFilterCombo.setSelectedIndex(0);
            }
        } else {
            highlightedTrackingId = -1;
        }

        updateMetricCards();
        manifestTable.repaint();
        scrollToHighlightedRow();
    }

    private boolean isVisibleInTable(int trackingId) {
        for (int r = 0; r < tableModel.getRowCount(); r++) {
            if (tableModel.getRowAt(r).getTrackingId() == trackingId) {
                return true;
            }
        }
        return false;
    }

    private void scrollToHighlightedRow() {
        if (highlightedTrackingId <= 0) {
            return;
        }
        for (int r = 0; r < tableModel.getRowCount(); r++) {
            if (tableModel.getRowAt(r).getTrackingId() == highlightedTrackingId) {
                Rectangle rect = manifestTable.getCellRect(r, 0, true);
                manifestTable.scrollRectToVisible(rect);
                return;
            }
        }
    }

    private class ManifestTableModel extends AbstractTableModel {
        private final String[] columns = {
                "Tracking ID", "Item", "Recipient", "Zone", "Weight", "Urgency", "Status"
        };
        private Parcel[] rows = new Parcel[0];

        void setRows(Parcel[] rows) {
            this.rows = rows == null ? new Parcel[0] : rows;
            fireTableDataChanged();
        }

        Parcel getRowAt(int row) {
            return rows[row];
        }

        @Override
        public int getRowCount() {
            return rows.length;
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Parcel p = rows[rowIndex];
            switch (columnIndex) {
                case 0:
                    return Theme.formatParcelId(p.getTrackingId(), dsaMode);
                case 1:
                    return p.getCargoItem();
                case 2:
                    return p.getRecipientName();
                case 3:
                    return p.getDestinationZone();
                case 4:
                    return String.format("%.1f kg", p.getWeightKg());
                case 5:
                    return p.getPriority();
                case 6:
                    return engine.getParcelFriendlyStatus(p);
                default:
                    return "";
            }
        }
    }

    private class ManifestCellRenderer extends DefaultTableCellRenderer {
        private boolean isHighlightedRow;
        private int currentCol;
        private int totalCols;
        private PriorityLevel priorityBadgeValue;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Parcel rowParcel = tableModel.getRowAt(row);
            isHighlightedRow = rowParcel.getTrackingId() == highlightedTrackingId;
            currentCol = column;
            totalCols = table.getColumnCount();
            priorityBadgeValue = (column == 5 && value instanceof PriorityLevel) ? (PriorityLevel) value : null;

            String displayText = priorityBadgeValue != null
                    ? priorityBadgeValue.getDisplayLabel(dsaMode)
                    : String.valueOf(value);

            super.getTableCellRendererComponent(table, displayText, false, false, row, column);

            setOpaque(false);
            setFont(column == 0 || priorityBadgeValue != null ? Theme.FONT_BODY_BOLD : Theme.FONT_BODY);
            setForeground(Theme.TEXT_PRIMARY);
            setHorizontalAlignment(priorityBadgeValue != null ? JLabel.CENTER : JLabel.LEFT);
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 10));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.enableHighQuality(g2);

            int w = getWidth();
            int h = getHeight();

            if (isHighlightedRow) {
                g2.setColor(Theme.AMBER_ROW_BG);
                g2.fillRect(0, 2, w, h - 4);

                g2.setColor(Theme.AMBER_ROW_BORDER);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawLine(0, 2, w, 2);
                g2.drawLine(0, h - 3, w, h - 3);
                if (currentCol == 0) {
                    g2.drawLine(1, 2, 1, h - 3);
                }
                if (currentCol == totalCols - 1) {
                    g2.drawLine(w - 2, 2, w - 2, h - 3);
                }
            }

            if (priorityBadgeValue != null) {
                int pillW = Math.min(86, w - 16);
                int pillH = 24;
                int px = (w - pillW) / 2;
                int py = (h - pillH) / 2;

                g2.setColor(Theme.getPriorityColor(priorityBadgeValue));
                g2.fillRoundRect(px, py, pillW, pillH, pillH, pillH);

                setForeground(Color.WHITE);
                setFont(Theme.FONT_BADGE);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }
}
