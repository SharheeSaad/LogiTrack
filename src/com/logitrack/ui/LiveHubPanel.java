package com.logitrack.ui;

import com.logitrack.engine.DispatchResult;
import com.logitrack.engine.LogiTrackEngine;
import com.logitrack.engine.LookupResult;
import com.logitrack.engine.OperationResult;
import com.logitrack.model.DeliveryBay;
import com.logitrack.model.Parcel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Tab 1 ("Dispatch Hub" / "Live Hub Operations") uniting Waiting Packages,
 * the Package Lookup Map (BST), and Loading Bays &amp; Vans (Circular Queue).
 */
public class LiveHubPanel extends JPanel {

    private final LogiTrackEngine engine;
    private final Runnable onStateChanged;

    private final JLabel pageTitleLabel;
    private final UiWidgets.SearchPillField searchField;
    private final UiWidgets.InfoBanner workflowBanner;

    private final UiWidgets.RoundedPanel dockCard;
    private final UiWidgets.RoundedPanel bstCard;
    private final UiWidgets.RoundedPanel bayCard;
    private final UiWidgets.RoundedPanel footerStrip;

    private final JLabel dockTitleLabel;
    private final JLabel dockSubtitleLabel;
    private final JLabel bstTitleLabel;
    private final JLabel bstSubtitleLabel;
    private final JLabel bayTitleLabel;
    private final JLabel baySubtitleLabel;

    private final JPanel dockCardsPanel;
    private final JPanel baysStackPanel;
    private final BSTCanvasPanel bstCanvasPanel;
    private final JLabel statusBarLabel;
    private final UiWidgets.PillButton dispatchButton;
    private final UiWidgets.PillButton rotateBayBtn;
    private final UiWidgets.PillButton logBtn;

    private boolean dsaMode = false;
    private int selectedTrackingId = -1;
    private boolean lastStatusWarning = false;

    public LiveHubPanel(LogiTrackEngine engine, Runnable onStateChanged) {
        this.engine = engine;
        this.onStateChanged = onStateChanged;

        setBackground(Theme.CANVAS_BG);
        setLayout(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(18, 22, 16, 22));

        // --- Header Toolbar + Workflow Banner ---
        JPanel northStack = new JPanel();
        northStack.setOpaque(false);
        northStack.setLayout(new BoxLayout(northStack, BoxLayout.Y_AXIS));

        JPanel headerBar = new JPanel(new BorderLayout(16, 0));
        headerBar.setOpaque(false);
        headerBar.setAlignmentX(LEFT_ALIGNMENT);

        pageTitleLabel = new JLabel("Dispatch Hub");
        pageTitleLabel.setFont(Theme.FONT_PAGE_TITLE);
        pageTitleLabel.setForeground(Theme.TEXT_PRIMARY);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightActions.setOpaque(false);

        searchField = new UiWidgets.SearchPillField("Find package by ID (e.g. 3000)...", 20);
        searchField.setPreferredSize(new Dimension(265, 36));
        searchField.getTextField().addActionListener(e -> performBstSearch());

        UiWidgets.PillButton resetDataBtn = new UiWidgets.PillButton("Reset Data", UiWidgets.PillButton.Variant.DANGER_OUTLINE);
        resetDataBtn.addActionListener(e -> handleResetData());

        UiWidgets.PillButton importDemoBtn = new UiWidgets.PillButton("Import Demo Data", UiWidgets.PillButton.Variant.OUTLINE);
        importDemoBtn.addActionListener(e -> handleImportExcelData());

        UiWidgets.PillButton addParcelBtn = new UiWidgets.PillButton("+ Add Parcel", UiWidgets.PillButton.Variant.PRIMARY_ORANGE);
        addParcelBtn.addActionListener(e -> handleAddParcel());

        rightActions.add(searchField);
        rightActions.add(resetDataBtn);
        rightActions.add(importDemoBtn);
        rightActions.add(addParcelBtn);

        headerBar.add(pageTitleLabel, BorderLayout.WEST);
        headerBar.add(rightActions, BorderLayout.EAST);

        workflowBanner = new UiWidgets.InfoBanner(
                "How it works:  1. Parcel waits by urgency   \u2192   2. Logged in lookup map   \u2192   3. Loaded into active van (departs at 3/3)");
        workflowBanner.setAlignmentX(LEFT_ALIGNMENT);
        workflowBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        northStack.add(headerBar);
        northStack.add(Box.createVerticalStrut(10));
        northStack.add(workflowBanner);

        // --- 3-Column Operational Body ---
        JPanel columnsPanel = new JPanel(new GridBagLayout());
        columnsPanel.setOpaque(false);

        // Column 1: Waiting Packages (Priority Queue)
        SectionCardResult dockSection = createSectionCard("Waiting Packages", "Urgent items automatically move to the top");
        dockCard = dockSection.card;
        dockTitleLabel = dockSection.titleLabel;
        dockSubtitleLabel = dockSection.subtitleLabel;

        dockCardsPanel = new UiWidgets.ScrollableStackPanel();
        dockCardsPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));

        JScrollPane dockScroll = createCleanScrollPane(dockCardsPanel);
        dockCard.add(dockScroll, BorderLayout.CENTER);

        dispatchButton = new UiWidgets.PillButton("Load Next Parcel into Van \u2192", UiWidgets.PillButton.Variant.PRIMARY_ORANGE, 24);
        dispatchButton.setPreferredSize(new Dimension(0, 42));
        dispatchButton.addActionListener(e -> handleDispatchTopParcel());
        JPanel dispatchWrap = new JPanel(new BorderLayout());
        dispatchWrap.setOpaque(false);
        dispatchWrap.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        dispatchWrap.add(dispatchButton, BorderLayout.CENTER);
        dockCard.add(dispatchWrap, BorderLayout.SOUTH);

        // Column 2: Package Lookup Map (BST)
        SectionCardResult bstSection = createSectionCard("Package Lookup Map", "Click any circle to inspect a parcel");
        bstCard = bstSection.card;
        bstTitleLabel = bstSection.titleLabel;
        bstSubtitleLabel = bstSection.subtitleLabel;

        bstCanvasPanel = new BSTCanvasPanel(engine, new BSTCanvasPanel.SelectionActionListener() {
            @Override
            public void onNodeSelected(Parcel parcel) {
                selectedTrackingId = parcel.getTrackingId();
                refreshDockAndBaysOnly();
            }

            @Override
            public void onDeleteRequested(int trackingId) {
                handleRemoveParcel(trackingId);
            }

            @Override
            public void onInOrderRequested() {
                showInOrderDialog();
            }
        });
        bstCard.add(bstCanvasPanel, BorderLayout.CENTER);

        // Column 3: Loading Bays & Vans (Circular Queue)
        SectionCardResult baySection = createSectionCard("Loading Bays & Vans", "Vans depart automatically at 3/3 parcels");
        bayCard = baySection.card;
        bayTitleLabel = baySection.titleLabel;
        baySubtitleLabel = baySection.subtitleLabel;

        baysStackPanel = new UiWidgets.ScrollableStackPanel();
        baysStackPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
        JScrollPane bayScroll = createCleanScrollPane(baysStackPanel);
        bayCard.add(bayScroll, BorderLayout.CENTER);

        rotateBayBtn = new UiWidgets.PillButton("Send Van Early & Switch Bay", UiWidgets.PillButton.Variant.OUTLINE, 24) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                super.paintComponent(g);
                if (!dsaMode) {
                    return;
                }
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                Theme.enableHighQuality(g2);
                int cx = getWidth() / 2 + 64;
                int cy = getHeight() / 2;
                g2.setColor(Theme.TEXT_PRIMARY);
                g2.setStroke(new java.awt.BasicStroke(1.6f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                g2.drawArc(cx - 5, cy - 5, 10, 10, 35, 290);
                g2.drawLine(cx + 3, cy - 5, cx + 6, cy - 2);
                g2.drawLine(cx + 3, cy - 5, cx + 1, cy - 2);
                g2.dispose();
            }
        };
        rotateBayBtn.setPreferredSize(new Dimension(0, 40));
        rotateBayBtn.addActionListener(e -> handleForceRotateBay());
        JPanel rotateWrap = new JPanel(new BorderLayout());
        rotateWrap.setOpaque(false);
        rotateWrap.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        rotateWrap.add(rotateBayBtn, BorderLayout.CENTER);
        bayCard.add(rotateWrap, BorderLayout.SOUTH);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        gbc.gridx = 0;
        gbc.weightx = 0.29;
        gbc.insets = new Insets(0, 0, 0, 12);
        columnsPanel.add(dockCard, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.41;
        gbc.insets = new Insets(0, 0, 0, 12);
        columnsPanel.add(bstCard, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.30;
        gbc.insets = new Insets(0, 0, 0, 0);
        columnsPanel.add(bayCard, gbc);

        // --- Subtle Footer Telemetry Strip ---
        footerStrip = new UiWidgets.RoundedPanel(14, () -> Theme.SURFACE_WHITE, () -> Theme.BORDER_HAIRLINE);
        footerStrip.setLayout(new BorderLayout(10, 0));
        footerStrip.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 12));

        statusBarLabel = new JLabel("Hub ready \u2014 staging dock, lookup map, and loading bays synchronized.");
        statusBarLabel.setFont(Theme.FONT_SMALL);
        statusBarLabel.setForeground(Theme.TEXT_SECONDARY);

        logBtn = new UiWidgets.PillButton("Activity History", UiWidgets.PillButton.Variant.SOFT_TINT, 18);
        logBtn.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        logBtn.addActionListener(e -> showOperationLogDialog());

        footerStrip.add(statusBarLabel, BorderLayout.CENTER);
        footerStrip.add(logBtn, BorderLayout.EAST);

        add(northStack, BorderLayout.NORTH);
        add(columnsPanel, BorderLayout.CENTER);
        add(footerStrip, BorderLayout.SOUTH);

        refreshAll();
    }

    private static class SectionCardResult {
        final UiWidgets.RoundedPanel card;
        final JLabel titleLabel;
        final JLabel subtitleLabel;

        SectionCardResult(UiWidgets.RoundedPanel card, JLabel titleLabel, JLabel subtitleLabel) {
            this.card = card;
            this.titleLabel = titleLabel;
            this.subtitleLabel = subtitleLabel;
        }
    }

    private SectionCardResult createSectionCard(String title, String subtitle) {
        UiWidgets.RoundedPanel card = new UiWidgets.RoundedPanel(20, () -> Theme.SURFACE_WHITE, () -> Theme.BORDER_HAIRLINE);
        card.setDrawShadow(true);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(Theme.FONT_SECTION_TITLE);
        titleLbl.setForeground(Theme.TEXT_PRIMARY);
        titleLbl.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subLbl = new JLabel(subtitle);
        subLbl.setFont(Theme.FONT_SMALL);
        subLbl.setForeground(Theme.TEXT_SECONDARY);
        subLbl.setAlignmentX(LEFT_ALIGNMENT);

        titleBox.add(titleLbl);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(subLbl);

        card.add(titleBox, BorderLayout.NORTH);
        return new SectionCardResult(card, titleLbl, subLbl);
    }

    private JScrollPane createCleanScrollPane(JPanel content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    public void applyTheme() {
        setBackground(Theme.CANVAS_BG);
        pageTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        searchField.applyTheme();
        workflowBanner.applyTheme();

        dockTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        dockSubtitleLabel.setForeground(Theme.TEXT_SECONDARY);
        bstTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        bstSubtitleLabel.setForeground(Theme.TEXT_SECONDARY);
        bayTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        baySubtitleLabel.setForeground(Theme.TEXT_SECONDARY);

        statusBarLabel.setForeground(lastStatusWarning ? Theme.PRIORITY_CRITICAL : Theme.TEXT_SECONDARY);

        bstCanvasPanel.applyTheme();
        refreshDockAndBaysOnly();
        repaint();
    }

    public void setDsaMode(boolean dsaMode) {
        this.dsaMode = dsaMode;
        if (dsaMode) {
            pageTitleLabel.setText("Live Hub Operations");
            searchField.setPlaceholder("Search tracking ID... (BST)");
            workflowBanner.setText("Pipeline:  1. Min-Heap Priority Queue O(log n)   \u2192   2. BST Registry O(log n)   \u2192   3. Circular Bay Queue O(1)");
            dockTitleLabel.setText("Incoming Dock");
            dockSubtitleLabel.setText("Priority Queue (Min-Heap)");
            dispatchButton.setText("DISPATCH TOP PARCEL \u2192");
            bstTitleLabel.setText("Master Registry (BST)");
            bstSubtitleLabel.setText("Visual Tree Map (O(log n))");
            bayTitleLabel.setText("Loading Bays");
            baySubtitleLabel.setText("Circular Queue [Front \u2192 Rear]");
            rotateBayBtn.setText("ROTATE BAY SLOT");
            rotateBayBtn.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 28));
            logBtn.setText("Operation Log (Big-O)");
        } else {
            pageTitleLabel.setText("Dispatch Hub");
            searchField.setPlaceholder("Find package by ID (e.g. 3000)...");
            workflowBanner.setText("How it works:  1. Parcel waits by urgency   \u2192   2. Logged in lookup map   \u2192   3. Loaded into active van (departs at 3/3)");
            dockTitleLabel.setText("Waiting Packages");
            dockSubtitleLabel.setText("Urgent items automatically move to the top");
            dispatchButton.setText("Load Next Parcel into Van \u2192");
            bstTitleLabel.setText("Package Lookup Map");
            bstSubtitleLabel.setText("Click any circle to inspect a parcel");
            bayTitleLabel.setText("Loading Bays & Vans");
            baySubtitleLabel.setText("Vans depart automatically at 3/3 parcels");
            rotateBayBtn.setText("Send Van Early & Switch Bay");
            rotateBayBtn.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            logBtn.setText("Activity History");
        }
        bstCanvasPanel.setDsaMode(dsaMode);
        refreshDockAndBaysOnly();
    }

    public void refreshAll() {
        refreshDockAndBaysOnly();
        bstCanvasPanel.refreshView();
    }

    private void refreshDockAndBaysOnly() {
        rebuildDockCards();
        rebuildBayCards();
        dispatchButton.setEnabled(engine.getQueuedCount() > 0);
        if (onStateChanged != null) {
            onStateChanged.run();
        }
    }

    private void rebuildDockCards() {
        dockCardsPanel.removeAll();
        Parcel[] queue = engine.getQueueSnapshot();

        if (queue.length == 0) {
            JLabel empty = new JLabel("Dock clear \u2014 no parcels waiting.");
            empty.setFont(Theme.FONT_SMALL);
            empty.setForeground(Theme.TEXT_SECONDARY);
            empty.setBorder(BorderFactory.createEmptyBorder(20, 4, 20, 4));
            dockCardsPanel.add(empty);
        } else {
            for (int i = 0; i < queue.length; i++) {
                Parcel p = queue[i];
                boolean isSelected = p.getTrackingId() == selectedTrackingId;
                Color border = isSelected ? Theme.ORANGE_PRIMARY
                        : (i == 0 ? Theme.BORDER_CARD_ACTIVE : Theme.BORDER_HAIRLINE);
                Color bg = isSelected ? Theme.AMBER_ROW_BG : Theme.SURFACE_WHITE;

                UiWidgets.RoundedPanel itemCard = new UiWidgets.RoundedPanel(14, bg, border);
                itemCard.setBorderThickness(isSelected ? 2 : 1);
                itemCard.setLayout(new BoxLayout(itemCard, BoxLayout.Y_AXIS));
                itemCard.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
                itemCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
                itemCard.setAlignmentX(LEFT_ALIGNMENT);
                itemCard.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

                // Row 1: Cargo item | Priority pill
                JPanel topRow = new JPanel(new BorderLayout(8, 0));
                topRow.setOpaque(false);
                topRow.setAlignmentX(LEFT_ALIGNMENT);

                JLabel cargoLbl = new JLabel(p.getCargoItem());
                cargoLbl.setFont(Theme.FONT_CARD_TITLE);
                cargoLbl.setForeground(Theme.TEXT_PRIMARY);

                UiWidgets.BadgeLabel priorityBadge = new UiWidgets.BadgeLabel(
                        p.getPriority().getDisplayLabel(dsaMode),
                        Theme.getPriorityColor(p.getPriority()),
                        Color.WHITE
                );
                topRow.add(cargoLbl, BorderLayout.CENTER);
                topRow.add(priorityBadge, BorderLayout.EAST);

                // Row 2: Recipient name | optional NEXT badge
                JPanel recipientRow = new JPanel(new BorderLayout(6, 0));
                recipientRow.setOpaque(false);
                recipientRow.setAlignmentX(LEFT_ALIGNMENT);

                JLabel recipientLbl = new JLabel(p.getRecipientName());
                recipientLbl.setFont(Theme.FONT_SMALL_BOLD);
                recipientLbl.setForeground(Theme.TEXT_PRIMARY);
                recipientRow.add(recipientLbl, BorderLayout.CENTER);

                if (i == 0) {
                    UiWidgets.BadgeLabel nextBadge = new UiWidgets.BadgeLabel(
                            "NEXT", Theme.ORANGE_SOFT_BG, Theme.ORANGE_SOFT_TEXT);
                    nextBadge.setBorder(BorderFactory.createEmptyBorder(2, 7, 2, 7));
                    recipientRow.add(nextBadge, BorderLayout.EAST);
                }

                // Row 3: ID • Zone • Weight (+ seq in DSA mode)
                String metaText = Theme.formatParcelId(p.getTrackingId(), dsaMode)
                        + " \u2022 " + p.getDestinationZone()
                        + " \u2022 " + String.format("%.1f kg", p.getWeightKg());
                if (dsaMode) {
                    metaText += " \u2022 seq #" + p.getArrivalSequence();
                }
                JLabel metaLbl = new JLabel(metaText);
                metaLbl.setFont(Theme.FONT_SMALL);
                metaLbl.setForeground(Theme.TEXT_SECONDARY);
                metaLbl.setAlignmentX(LEFT_ALIGNMENT);

                itemCard.add(topRow);
                itemCard.add(Box.createVerticalStrut(3));
                itemCard.add(recipientRow);
                itemCard.add(Box.createVerticalStrut(2));
                itemCard.add(metaLbl);

                itemCard.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        selectedTrackingId = p.getTrackingId();
                        bstCanvasPanel.setHighlightedParcel(p.getTrackingId(), "");
                        refreshDockAndBaysOnly();
                    }
                });

                dockCardsPanel.add(itemCard);
                if (i < queue.length - 1) {
                    dockCardsPanel.add(Box.createVerticalStrut(9));
                }
            }
            dockCardsPanel.add(Box.createVerticalGlue());
        }
        dockCardsPanel.revalidate();
        dockCardsPanel.repaint();
    }

    private void rebuildBayCards() {
        baysStackPanel.removeAll();
        DeliveryBay[] slots = engine.getBaySlotSnapshot();
        int frontIndex = engine.getFrontBayIndex();
        int rearIndex = engine.getRearBayIndex();

        for (int i = 0; i < slots.length; i++) {
            DeliveryBay bay = slots[i];
            if (bay == null) {
                continue;
            }
            boolean isFront = (i == frontIndex);
            boolean isRear = (i == rearIndex);

            UiWidgets.RoundedPanel bayCard = new UiWidgets.RoundedPanel(
                    14, Theme.SURFACE_WHITE, isFront ? Theme.BORDER_CARD_ACTIVE : Theme.BORDER_HAIRLINE);
            bayCard.setDrawShadow(isFront);
            bayCard.setBorderThickness(isFront ? 2 : 1);
            bayCard.setLayout(new BoxLayout(bayCard, BoxLayout.Y_AXIS));
            bayCard.setBorder(BorderFactory.createEmptyBorder(11, 13, 11, 13));
            bayCard.setAlignmentX(LEFT_ALIGNMENT);
            bayCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 158));

            JPanel headRow = new JPanel(new BorderLayout(4, 0));
            headRow.setOpaque(false);
            headRow.setAlignmentX(LEFT_ALIGNMENT);

            JPanel leftHead = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            leftHead.setOpaque(false);
            JLabel bayTitle = new JLabel("Bay " + bay.getBayNumber());
            bayTitle.setFont(Theme.FONT_CARD_TITLE);
            bayTitle.setForeground(Theme.TEXT_PRIMARY);
            leftHead.add(bayTitle);

            if (isFront) {
                String frontLabel = dsaMode ? "ACTIVE [FRONT]" : "LOADING NOW";
                UiWidgets.BadgeLabel fb = new UiWidgets.BadgeLabel(frontLabel, Theme.ORANGE_SOFT_BG, Theme.ORANGE_SOFT_TEXT);
                fb.setBorder(BorderFactory.createEmptyBorder(2, 7, 2, 7));
                leftHead.add(fb);
            }
            if (isRear) {
                String rearLabel = dsaMode ? "LAST [REAR]" : "LAST IN LINE";
                UiWidgets.BadgeLabel rb = new UiWidgets.BadgeLabel(rearLabel, Theme.SURFACE_WARM_TINT, Theme.TEXT_SECONDARY);
                rb.setBorder(BorderFactory.createEmptyBorder(2, 7, 2, 7));
                leftHead.add(rb);
            }

            JLabel vanLbl = new JLabel(bay.getVanId());
            vanLbl.setFont(Theme.FONT_SMALL_BOLD);
            vanLbl.setForeground(Theme.TEXT_PRIMARY);

            headRow.add(leftHead, BorderLayout.WEST);
            headRow.add(vanLbl, BorderLayout.EAST);

            int load = bay.getCurrentLoad();
            int cap = bay.getCapacity();
            int left = cap - load;
            String statusText = load == 0
                    ? String.format("Ready \u2014 0 of %d parcels loaded", cap)
                    : String.format("%d of %d parcels loaded (%d slot%s left)", load, cap, left, left == 1 ? "" : "s");

            JLabel statusLbl = new JLabel(statusText);
            statusLbl.setFont(Theme.FONT_SMALL);
            statusLbl.setForeground(Theme.TEXT_SECONDARY);
            statusLbl.setAlignmentX(LEFT_ALIGNMENT);

            bayCard.add(headRow);
            bayCard.add(Box.createVerticalStrut(4));
            bayCard.add(statusLbl);

            Parcel[] loaded = bay.getLoadedParcelsSnapshot();
            if (loaded.length > 0) {
                bayCard.add(Box.createVerticalStrut(7));
                JPanel chipsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
                chipsRow.setOpaque(false);
                chipsRow.setAlignmentX(LEFT_ALIGNMENT);
                for (int c = 0; c < loaded.length; c++) {
                    Parcel lp = loaded[c];
                    Color bg = c == 0 ? Theme.CHIP_BLUE_BG : Theme.CHIP_GRAY_BG;
                    Color fg = c == 0 ? Theme.CHIP_BLUE_FG : Theme.CHIP_GRAY_FG;
                    UiWidgets.BadgeLabel chip = new UiWidgets.BadgeLabel(
                            Theme.formatParcelId(lp.getTrackingId(), dsaMode), bg, fg);
                    chip.setFont(new Font("Segoe UI", Font.BOLD, 11));
                    chip.setToolTipText(lp.getFormattedId() + " \u2014 " + lp.getCargoItem() + " (" + lp.getRecipientName() + ")");
                    chipsRow.add(chip);
                }
                bayCard.add(chipsRow);
            }

            if (isFront || load > 0) {
                bayCard.add(Box.createVerticalStrut(6));
                JPanel progressRow = new JPanel(new BorderLayout(8, 0));
                progressRow.setOpaque(false);
                progressRow.setAlignmentX(LEFT_ALIGNMENT);
                JLabel progLabel = new JLabel("Load");
                progLabel.setFont(Theme.FONT_SMALL);
                progLabel.setForeground(Theme.TEXT_SECONDARY);
                progressRow.add(progLabel, BorderLayout.WEST);
                progressRow.add(new UiWidgets.CapacityProgressBar(load, cap), BorderLayout.CENTER);
                bayCard.add(progressRow);
            }

            baysStackPanel.add(bayCard);
            if (i < slots.length - 1) {
                baysStackPanel.add(Box.createVerticalStrut(10));
            }
        }
        baysStackPanel.add(Box.createVerticalGlue());
        baysStackPanel.revalidate();
        baysStackPanel.repaint();
    }

    private void performBstSearch() {
        int id = Theme.parseTrackingId(searchField.getQueryText());
        if (id <= 0) {
            setStatus("Enter a valid numeric tracking ID (e.g. 3000 or PKG-3000).", true);
            return;
        }
        LookupResult result = engine.lookupParcel(id);
        selectedTrackingId = result.isFound() ? id : -1;
        String metric = result.isFound()
                ? String.format("%d BST hops (%,d ns)", result.getBstComparisons(), result.getBstLatencyNanos())
                : String.format("Checked %d BST hops \u2014 no parcel has tracking ID %s",
                result.getBstComparisons(), Theme.formatParcelId(id, dsaMode));
        bstCanvasPanel.setHighlightedParcel(id, metric);
        refreshDockAndBaysOnly();
        setStatus(result.isFound()
                ? String.format("Found %s (%s) \u2014 %s",
                Theme.formatParcelId(id, dsaMode), result.getParcel().getCargoItem(), engine.getParcelFriendlyStatus(result.getParcel()))
                : String.format("Package %s was not found in the registry.", Theme.formatParcelId(id, dsaMode)), !result.isFound());
    }

    private void handleResetData() {
        int restored = engine.resetToSampleData();
        selectedTrackingId = -1;
        searchField.clearQuery();
        bstCanvasPanel.setHighlightedParcel(-1, "");
        setStatus("Hub reset to default sample data (" + restored + " parcels) and bays VAN-101..VAN-104.", false);
        refreshAll();
    }

    private void handleImportExcelData() {
        JFrame owner = (JFrame) SwingUtilities.getWindowAncestor(this);
        ImportExcelDialog dialog = new ImportExcelDialog(owner, engine, dsaMode);
        dialog.setVisible(true);

        int imported = dialog.getImportedCount();
        int skipped = dialog.getSkippedCount();
        if (imported > 0) {
            selectedTrackingId = -1;
            bstCanvasPanel.setHighlightedParcel(-1, "");
            String msg = String.format("Imported %d parcel(s) from Excel sheet%s.",
                    imported, skipped > 0 ? (" (" + skipped + " skipped/duplicate)") : "");
            setStatus(msg, false);
            refreshAll();
        } else if (skipped > 0) {
            setStatus("No new parcels imported (" + skipped + " skipped/duplicate).", true);
        }
    }

    private void handleAddParcel() {
        JFrame owner = (JFrame) SwingUtilities.getWindowAncestor(this);
        AddParcelDialog dialog = new AddParcelDialog(owner, engine);
        dialog.setVisible(true);

        Parcel created = dialog.getCreatedParcel();
        if (created != null) {
            selectedTrackingId = created.getTrackingId();
            bstCanvasPanel.setHighlightedParcel(created.getTrackingId(), "Newly registered");
            setStatus("Registered " + Theme.formatParcelId(created.getTrackingId(), dsaMode)
                    + " (" + created.getCargoItem() + ") for " + created.getRecipientName() + ".", false);
            refreshAll();
        }
    }

    private void handleDispatchTopParcel() {
        DispatchResult result = engine.dispatchNextParcel();
        if (!result.isDispatched()) {
            setStatus(result.getMessage(), true);
            return;
        }
        selectedTrackingId = result.getParcel().getTrackingId();
        bstCanvasPanel.setHighlightedParcel(selectedTrackingId, "");
        setStatus(result.getMessage(), false);
        refreshAll();
    }

    private void handleForceRotateBay() {
        DispatchResult result = engine.forceRotateActiveBay();
        setStatus(result.getMessage(), false);
        refreshAll();
    }

    private void handleRemoveParcel(int trackingId) {
        OperationResult result = engine.removeParcel(trackingId);
        if (!result.isSuccess()) {
            setStatus(result.getMessage(), true);
            JOptionPane.showMessageDialog(this, result.getMessage(), "Removal Blocked", JOptionPane.WARNING_MESSAGE);
            return;
        }
        selectedTrackingId = -1;
        bstCanvasPanel.setHighlightedParcel(-1, "");
        setStatus(result.getMessage(), false);
        refreshAll();
    }

    private void showInOrderDialog() {
        Parcel[] sorted = engine.getInOrderManifest();
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Sorted Directory (%d records | BST Height = %d)%n%n",
                sorted.length, engine.getBSTHeight()));
        for (int i = 0; i < sorted.length; i++) {
            sb.append(String.format("%2d. %s  (%s)%n", i + 1, sorted[i], engine.getParcelFriendlyStatus(sorted[i])));
        }
        if (sorted.length == 0) {
            sb.append("(Package lookup directory is currently empty.)");
        }
        showMonospaceDialog(dsaMode ? "BST In-Order Sorted Directory" : "Sorted Package Directory", sb.toString());
    }

    private void showOperationLogDialog() {
        String[] logs = engine.getActivityLog();
        StringBuilder sb = new StringBuilder();
        for (int i = logs.length - 1; i >= 0; i--) {
            sb.append(logs[i]).append('\n');
        }
        showMonospaceDialog(dsaMode ? "Hub Operations & Complexity Log" : "Recent Hub Activity History", sb.toString());
    }

    private void showMonospaceDialog(String title, String content) {
        JFrame owner = (JFrame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, title, true);
        dialog.setSize(720, 420);
        dialog.setLocationRelativeTo(this);

        JTextArea area = new JTextArea(content);
        area.setEditable(false);
        area.setFont(new Font("Consolas", Font.PLAIN, 12));
        area.setBackground(Theme.SURFACE_WHITE);
        area.setForeground(Theme.TEXT_PRIMARY);
        area.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        area.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER_HAIRLINE));
        dialog.add(scroll);
        dialog.setVisible(true);
    }

    private void setStatus(String text, boolean isWarning) {
        this.lastStatusWarning = isWarning;
        statusBarLabel.setText(text);
        statusBarLabel.setForeground(isWarning ? Theme.PRIORITY_CRITICAL : Theme.TEXT_SECONDARY);
    }
}
