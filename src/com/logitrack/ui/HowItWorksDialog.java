package com.logitrack.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;

/**
 * Clean 1-screen modal explaining how LogiTrack's four operational stages work
 * in plain everyday language for non-technical viewers.
 */
public class HowItWorksDialog extends JDialog {

    public HowItWorksDialog(JFrame owner) {
        super(owner, "How LogiTrack Works", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(580, 520);
        setResizable(false);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.CANVAS_BG);
        root.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("How LogiTrack Works");
        title.setFont(Theme.FONT_PAGE_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Four simple steps from parcel drop-off to van dispatch \u2014 toggle DSA Mode anytime to inspect the algorithms.");
        subtitle.setFont(Theme.FONT_SMALL);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(subtitle);

        JPanel cardsStack = new JPanel();
        cardsStack.setOpaque(false);
        cardsStack.setLayout(new BoxLayout(cardsStack, BoxLayout.Y_AXIS));

        cardsStack.add(createStepCard(
                "STEP 1", "Waiting Packages (Priority Queue)",
                "Every parcel gets a unique Tracking ID (#3000) and speed tier (Urgent, Express, Standard). "
                        + "Urgent packages automatically move to the front of the line while keeping arrival order within each tier.",
                Theme.PRIORITY_CRITICAL));
        cardsStack.add(Box.createVerticalStrut(10));

        cardsStack.add(createStepCard(
                "STEP 2", "Package Lookup Map (Binary Search Tree)",
                "All parcels are organized into a branching map where smaller IDs go left and larger IDs go right, "
                        + "letting staff find any package in a few hops instead of checking every box.",
                Theme.BST_STATUS_DISPATCHED));
        cardsStack.add(Box.createVerticalStrut(10));

        cardsStack.add(createStepCard(
                "STEP 3", "Loading Bays & Vans (Circular Queue)",
                "Each van holds 3 parcels. Once full, it departs automatically and the next bay takes over "
                        + "in a continuous loop without shifting parked vans.",
                Theme.ORANGE_PRIMARY));
        cardsStack.add(Box.createVerticalStrut(10));

        cardsStack.add(createStepCard(
                "STEP 4", "All Shipments & Speed Test (MergeSort & Binary Search)",
                "Sort the full shipment list by weight, delivery area, or urgency, and run the 100,000-parcel "
                        + "stress test to verify instant performance.",
                Theme.PRIORITY_EXPRESS));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        UiWidgets.PillButton closeBtn = new UiWidgets.PillButton("Got It", UiWidgets.PillButton.Variant.PRIMARY_ORANGE);
        closeBtn.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(closeBtn);
        footer.add(closeBtn);

        root.add(titleBox, BorderLayout.NORTH);
        root.add(cardsStack, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private UiWidgets.RoundedPanel createStepCard(String stepBadge, String heading, String body, Color badgeColor) {
        UiWidgets.RoundedPanel card = new UiWidgets.RoundedPanel(14, Theme.SURFACE_WHITE, Theme.BORDER_HAIRLINE);
        card.setDrawShadow(true);
        card.setLayout(new BorderLayout(12, 4));
        card.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        card.setAlignmentX(LEFT_ALIGNMENT);

        UiWidgets.BadgeLabel badge = new UiWidgets.BadgeLabel(stepBadge, badgeColor, Color.WHITE);
        JPanel badgeWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        badgeWrap.setOpaque(false);
        badgeWrap.add(badge);

        JPanel textPanel = new JPanel();
        textPanel.setOpaque(false);
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));

        JLabel titleLbl = new JLabel(heading);
        titleLbl.setFont(Theme.FONT_CARD_TITLE);
        titleLbl.setForeground(Theme.TEXT_PRIMARY);
        titleLbl.setAlignmentX(LEFT_ALIGNMENT);

        JLabel descLbl = new JLabel("<html><body style='width:395px'>" + body + "</body></html>");
        descLbl.setFont(Theme.FONT_SMALL);
        descLbl.setForeground(Theme.TEXT_SECONDARY);
        descLbl.setAlignmentX(LEFT_ALIGNMENT);

        textPanel.add(titleLbl);
        textPanel.add(Box.createVerticalStrut(3));
        textPanel.add(descLbl);

        card.add(badgeWrap, BorderLayout.WEST);
        card.add(textPanel, BorderLayout.CENTER);
        return card;
    }
}
