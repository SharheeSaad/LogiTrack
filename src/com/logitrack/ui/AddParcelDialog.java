package com.logitrack.ui;

import com.logitrack.engine.LogiTrackEngine;
import com.logitrack.engine.OperationResult;
import com.logitrack.model.Parcel;
import com.logitrack.model.PriorityLevel;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/**
 * Modal dialog allowing operators to register a new package into the LogiTrack hub
 * with plain-English field prompts and full input validation.
 */
public class AddParcelDialog extends JDialog {

    private final LogiTrackEngine engine;
    private final JTextField idField;
    private final JTextField cargoField;
    private final JTextField recipientField;
    private final JComboBox<String> zoneCombo;
    private final JTextField weightField;
    private final JComboBox<PriorityLevel> priorityCombo;
    private final JLabel errorLabel;

    private Parcel createdParcel;

    public AddParcelDialog(JFrame owner, LogiTrackEngine engine) {
        super(owner, "Add New Package", true);
        this.engine = engine;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(470, 455);
        setResizable(false);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.CANVAS_BG);
        root.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JLabel header = new JLabel("Add New Package");
        header.setFont(Theme.FONT_SECTION_TITLE);
        header.setForeground(Theme.TEXT_PRIMARY);

        UiWidgets.RoundedPanel formCard = new UiWidgets.RoundedPanel(16, Theme.SURFACE_WHITE, Theme.BORDER_HAIRLINE);
        formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));
        formCard.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel fieldsGrid = new JPanel(new GridLayout(6, 2, 10, 10));
        fieldsGrid.setOpaque(false);

        idField = createInputField(String.valueOf(engine.suggestNextTrackingId()));
        cargoField = createInputField("Medical Supplies");
        recipientField = createInputField("City Central Clinic");
        zoneCombo = new JComboBox<>(new String[]{"Zone-A", "Zone-B", "Zone-C", "Zone-D"});
        UiWidgets.styleComboBox(zoneCombo);
        weightField = createInputField("2.50");

        priorityCombo = new JComboBox<>(PriorityLevel.values());
        UiWidgets.styleComboBox(priorityCombo);
        priorityCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                label.setFont(Theme.FONT_SMALL);
                label.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
                if (value instanceof PriorityLevel) {
                    label.setText(formatSpeedOption((PriorityLevel) value));
                }
                if (isSelected) {
                    label.setBackground(Theme.AMBER_ROW_BG);
                    label.setForeground(Theme.TEXT_PRIMARY);
                } else {
                    label.setBackground(Theme.SURFACE_WHITE);
                    label.setForeground(Theme.TEXT_PRIMARY);
                }
                return label;
            }
        });

        fieldsGrid.add(createFieldLabel("Tracking Number (auto-filled)"));
        fieldsGrid.add(idField);
        fieldsGrid.add(createFieldLabel("Item Description"));
        fieldsGrid.add(cargoField);
        fieldsGrid.add(createFieldLabel("Customer / Recipient"));
        fieldsGrid.add(recipientField);
        fieldsGrid.add(createFieldLabel("Delivery Area"));
        fieldsGrid.add(zoneCombo);
        fieldsGrid.add(createFieldLabel("Weight (kg)"));
        fieldsGrid.add(weightField);
        fieldsGrid.add(createFieldLabel("Delivery Speed"));
        fieldsGrid.add(priorityCombo);

        errorLabel = new JLabel(" ");
        errorLabel.setFont(Theme.FONT_SMALL);
        errorLabel.setForeground(Theme.PRIORITY_CRITICAL);
        errorLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));

        formCard.add(fieldsGrid);
        formCard.add(errorLabel);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        UiWidgets.PillButton cancelBtn = new UiWidgets.PillButton("Cancel", UiWidgets.PillButton.Variant.OUTLINE);
        UiWidgets.PillButton submitBtn = new UiWidgets.PillButton("Register Package", UiWidgets.PillButton.Variant.PRIMARY_ORANGE);
        cancelBtn.addActionListener(e -> dispose());
        submitBtn.addActionListener(e -> handleSubmit());
        getRootPane().setDefaultButton(submitBtn);

        actions.add(cancelBtn);
        actions.add(submitBtn);

        root.add(header, BorderLayout.NORTH);
        root.add(formCard, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private String formatSpeedOption(PriorityLevel level) {
        switch (level) {
            case CRITICAL:
                return "Urgent \u2014 Dispatches first";
            case EXPRESS:
                return "Express \u2014 Fast track";
            case STANDARD:
            default:
                return "Standard \u2014 Regular";
        }
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_SMALL_BOLD);
        label.setForeground(Theme.TEXT_SECONDARY);
        return label;
    }

    private JTextField createInputField(String initialValue) {
        JTextField field = new JTextField(initialValue);
        field.setFont(Theme.FONT_BODY);
        field.setForeground(Theme.TEXT_PRIMARY);
        field.setBackground(Theme.SURFACE_WARM_TINT);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER_HAIRLINE, 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
        field.setPreferredSize(new Dimension(190, 34));
        return field;
    }

    private void handleSubmit() {
        int trackingId = Theme.parseTrackingId(idField.getText());
        if (trackingId <= 0) {
            errorLabel.setText("Enter a valid positive integer tracking number.");
            return;
        }
        String cargo = cargoField.getText().trim();
        String recipient = recipientField.getText().trim();
        if (recipient.isEmpty()) {
            errorLabel.setText("Customer / recipient name cannot be blank.");
            return;
        }
        double weight;
        try {
            weight = Double.parseDouble(weightField.getText().trim());
        } catch (NumberFormatException ex) {
            errorLabel.setText("Enter a valid numeric weight in kg.");
            return;
        }
        if (weight <= 0.0 || Double.isNaN(weight) || Double.isInfinite(weight)) {
            errorLabel.setText("Weight must be greater than 0 kg.");
            return;
        }

        String zone = (String) zoneCombo.getSelectedItem();
        PriorityLevel priority = (PriorityLevel) priorityCombo.getSelectedItem();

        try {
            Parcel candidate = new Parcel(trackingId, recipient, cargo, zone, weight, priority);
            OperationResult result = engine.intakeParcel(candidate);
            if (!result.isSuccess()) {
                errorLabel.setText(result.getMessage());
                return;
            }
            this.createdParcel = candidate;
            dispose();
        } catch (IllegalArgumentException ex) {
            errorLabel.setText(ex.getMessage());
        }
    }

    public Parcel getCreatedParcel() {
        return createdParcel;
    }
}
