package com.logitrack.ui;

import com.logitrack.engine.ExcelParcelImporter;
import com.logitrack.engine.LogiTrackEngine;
import com.logitrack.model.Parcel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.File;

/**
 * Modal window opened by clicking "Import Demo Data" to browse, preview, and import
 * parcels from an Excel workbook (.xlsx) or CSV (.csv) spreadsheet.
 */
public class ImportExcelDialog extends JDialog {

    private final LogiTrackEngine engine;
    private final boolean dsaMode;

    private final JTextField filePathField;
    private final JLabel previewStatusLabel;
    private final PreviewTableModel previewModel;
    private final JTable previewTable;
    private final JCheckBox replaceExistingCheck;
    private final UiWidgets.PillButton importBtn;

    private ExcelParcelImporter.ImportPreview currentPreview;
    private int importedCount = 0;
    private int skippedCount = 0;

    public ImportExcelDialog(JFrame owner, LogiTrackEngine engine, boolean dsaMode) {
        super(owner, "Import Demo Data from Excel Sheet", true);
        this.engine = engine;
        this.dsaMode = dsaMode;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(800, 540);
        setMinimumSize(new Dimension(680, 440));
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.CANVAS_BG);
        root.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // --- Header ---
        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JLabel titleLbl = new JLabel("Import Shipments from Excel (.xlsx / .csv)");
        titleLbl.setFont(Theme.FONT_SECTION_TITLE);
        titleLbl.setForeground(Theme.TEXT_PRIMARY);
        titleLbl.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subLbl = new JLabel("Expected columns: Tracking ID, Cargo Item, Recipient, Zone, Weight (kg), Priority");
        subLbl.setFont(Theme.FONT_SMALL);
        subLbl.setForeground(Theme.TEXT_SECONDARY);
        subLbl.setAlignmentX(LEFT_ALIGNMENT);

        titleBox.add(titleLbl);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(subLbl);

        // --- File Selection Card ---
        UiWidgets.RoundedPanel pickerCard = new UiWidgets.RoundedPanel(14, () -> Theme.SURFACE_WHITE, () -> Theme.BORDER_HAIRLINE);
        pickerCard.setLayout(new BorderLayout(10, 8));
        pickerCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        filePathField = new JTextField("Choose an Excel (.xlsx) or CSV file to preview parcels...");
        filePathField.setEditable(false);
        filePathField.setFont(Theme.FONT_SMALL);
        filePathField.setForeground(Theme.TEXT_SECONDARY);
        filePathField.setBackground(Theme.SURFACE_WARM_TINT);
        filePathField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER_HAIRLINE, 1, true),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)
        ));

        JPanel fileButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        fileButtons.setOpaque(false);

        UiWidgets.PillButton createSampleBtn = new UiWidgets.PillButton("Create Sample .xlsx", UiWidgets.PillButton.Variant.OUTLINE);
        createSampleBtn.addActionListener(e -> handleCreateSampleWorkbook());

        UiWidgets.PillButton browseBtn = new UiWidgets.PillButton("Browse Excel...", UiWidgets.PillButton.Variant.PRIMARY_ORANGE);
        browseBtn.addActionListener(e -> handleBrowseFile());

        fileButtons.add(createSampleBtn);
        fileButtons.add(browseBtn);

        pickerCard.add(filePathField, BorderLayout.CENTER);
        pickerCard.add(fileButtons, BorderLayout.EAST);

        // --- Preview Table Card ---
        UiWidgets.RoundedPanel tableCard = new UiWidgets.RoundedPanel(16, () -> Theme.SURFACE_WHITE, () -> Theme.BORDER_HAIRLINE);
        tableCard.setLayout(new BorderLayout(0, 8));
        tableCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        previewStatusLabel = new JLabel("No spreadsheet loaded yet.");
        previewStatusLabel.setFont(Theme.FONT_SMALL_BOLD);
        previewStatusLabel.setForeground(Theme.TEXT_SECONDARY);

        previewModel = new PreviewTableModel();
        previewTable = new JTable(previewModel);
        configureTable();

        JScrollPane tableScroll = new JScrollPane(previewTable);
        tableScroll.setColumnHeaderView(previewTable.getTableHeader());
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        tableScroll.getViewport().setBackground(Theme.SURFACE_WHITE);
        tableScroll.setBackground(Theme.SURFACE_WHITE);

        tableCard.add(previewStatusLabel, BorderLayout.NORTH);
        tableCard.add(tableScroll, BorderLayout.CENTER);

        JPanel centerStack = new JPanel(new BorderLayout(0, 12));
        centerStack.setOpaque(false);
        centerStack.add(pickerCard, BorderLayout.NORTH);
        centerStack.add(tableCard, BorderLayout.CENTER);

        // --- Footer Controls ---
        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.setOpaque(false);

        replaceExistingCheck = new JCheckBox("Reset existing hub data before importing");
        replaceExistingCheck.setOpaque(false);
        replaceExistingCheck.setFont(Theme.FONT_SMALL);
        replaceExistingCheck.setForeground(Theme.TEXT_PRIMARY);

        JPanel actionBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionBtns.setOpaque(false);

        UiWidgets.PillButton cancelBtn = new UiWidgets.PillButton("Cancel", UiWidgets.PillButton.Variant.OUTLINE);
        cancelBtn.addActionListener(e -> dispose());

        importBtn = new UiWidgets.PillButton("Import into Hub", UiWidgets.PillButton.Variant.PRIMARY_ORANGE);
        importBtn.setEnabled(false);
        importBtn.addActionListener(e -> handleImportConfirm());

        actionBtns.add(cancelBtn);
        actionBtns.add(importBtn);

        footer.add(replaceExistingCheck, BorderLayout.WEST);
        footer.add(actionBtns, BorderLayout.EAST);

        root.add(titleBox, BorderLayout.NORTH);
        root.add(centerStack, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);

        // Pre-load default sample_parcels.xlsx if it exists in the project directory
        File defaultSample = new File("sample_parcels.xlsx");
        if (defaultSample.exists() && defaultSample.isFile()) {
            loadSpreadsheet(defaultSample);
        }
    }

    private void configureTable() {
        previewTable.setRowHeight(34);
        previewTable.setShowVerticalLines(false);
        previewTable.setShowHorizontalLines(true);
        previewTable.setGridColor(Theme.BORDER_HAIRLINE);
        previewTable.setBackground(Theme.SURFACE_WHITE);
        previewTable.setForeground(Theme.TEXT_PRIMARY);
        previewTable.setFillsViewportHeight(true);

        JTableHeader header = previewTable.getTableHeader();
        header.setReorderingAllowed(false);
        header.setBackground(Theme.SURFACE_WHITE);
        header.setForeground(Theme.TEXT_SECONDARY);
        header.setFont(Theme.FONT_SMALL_BOLD);
        Dimension headerPref = header.getPreferredSize();
        header.setPreferredSize(new Dimension(Math.max(headerPref.width, 600), 34));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, false, false, row, column);
                lbl.setOpaque(true);
                lbl.setBackground(Theme.SURFACE_WHITE);
                lbl.setForeground(Theme.TEXT_SECONDARY);
                lbl.setFont(Theme.FONT_SMALL_BOLD);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_HAIRLINE),
                        BorderFactory.createEmptyBorder(0, 10, 0, 8)
                ));
                return lbl;
            }
        });

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, false, false, row, column);
                ExcelParcelImporter.ImportedRow rowData = previewModel.getRowAt(row);
                lbl.setOpaque(true);
                lbl.setBackground(Theme.SURFACE_WHITE);
                lbl.setFont(Theme.FONT_SMALL);
                if (column == 7) {
                    lbl.setForeground(rowData.isValid() ? Theme.PASS_FG : Theme.FAIL_FG);
                } else {
                    lbl.setForeground(rowData.isValid() ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY);
                }
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 8));
                return lbl;
            }
        };
        for (int c = 0; c < previewTable.getColumnCount(); c++) {
            previewTable.getColumnModel().getColumn(c).setCellRenderer(cellRenderer);
        }
    }

    private void handleBrowseFile() {
        JFileChooser chooser = new JFileChooser(new File("."));
        chooser.setDialogTitle("Select Excel Workbook (.xlsx) or CSV File");
        chooser.setFileFilter(new FileNameExtensionFilter("Excel & CSV Files (*.xlsx, *.csv)", "xlsx", "csv"));
        int choice = chooser.showOpenDialog(this);
        if (choice == JFileChooser.APPROVE_OPTION) {
            loadSpreadsheet(chooser.getSelectedFile());
        }
    }

    private void handleCreateSampleWorkbook() {
        JFileChooser chooser = new JFileChooser(new File("."));
        chooser.setDialogTitle("Save Sample Excel Workbook (.xlsx)");
        chooser.setSelectedFile(new File("sample_parcels.xlsx"));
        chooser.setFileFilter(new FileNameExtensionFilter("Excel Workbook (*.xlsx)", "xlsx"));
        int choice = chooser.showSaveDialog(this);
        if (choice != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File target = chooser.getSelectedFile();
        if (!target.getName().toLowerCase().endsWith(".xlsx")) {
            target = new File(target.getParentFile(), target.getName() + ".xlsx");
        }
        try {
            ExcelParcelImporter.writeSampleWorkbook(target);
            loadSpreadsheet(target);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Failed to create sample workbook: " + ex.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadSpreadsheet(File file) {
        try {
            ExcelParcelImporter.ImportPreview preview = ExcelParcelImporter.parseFile(file);
            this.currentPreview = preview;
            filePathField.setText(file.getAbsolutePath());
            filePathField.setForeground(Theme.TEXT_PRIMARY);
            previewModel.setRows(preview.getRows());

            if (preview.getRows().length == 0) {
                previewStatusLabel.setText("Spreadsheet contains no data rows.");
                previewStatusLabel.setForeground(Theme.FAIL_FG);
                importBtn.setEnabled(false);
            } else {
                previewStatusLabel.setText(String.format(
                        "Preview (%s): %d valid parcel(s) ready%s",
                        preview.getSourceDescription(),
                        preview.getValidCount(),
                        preview.getInvalidCount() > 0 ? (", " + preview.getInvalidCount() + " invalid skipped") : ""));
                previewStatusLabel.setForeground(preview.getValidCount() > 0 ? Theme.PASS_FG : Theme.FAIL_FG);
                importBtn.setEnabled(preview.getValidCount() > 0);
                importBtn.setText("Import " + preview.getValidCount() + " Parcel(s)");
            }
        } catch (Exception ex) {
            this.currentPreview = null;
            previewModel.setRows(new ExcelParcelImporter.ImportedRow[0]);
            previewStatusLabel.setText("Could not read spreadsheet: " + ex.getMessage());
            previewStatusLabel.setForeground(Theme.FAIL_FG);
            importBtn.setEnabled(false);
        }
    }

    private void handleImportConfirm() {
        if (currentPreview == null || currentPreview.getValidCount() == 0) {
            return;
        }
        if (replaceExistingCheck.isSelected()) {
            engine.resetAllData();
        }
        Parcel[] valid = currentPreview.extractValidParcels();
        int[] counts = engine.importParcels(valid);
        this.importedCount = counts[0];
        this.skippedCount = counts[1];
        dispose();
    }

    public int getImportedCount() {
        return importedCount;
    }

    public int getSkippedCount() {
        return skippedCount;
    }

    private class PreviewTableModel extends AbstractTableModel {
        private final String[] columns = {
                "Row", "Tracking ID", "Item", "Recipient", "Zone", "Weight", "Urgency", "Validation"
        };
        private ExcelParcelImporter.ImportedRow[] rows = new ExcelParcelImporter.ImportedRow[0];

        void setRows(ExcelParcelImporter.ImportedRow[] rows) {
            this.rows = rows == null ? new ExcelParcelImporter.ImportedRow[0] : rows;
            fireTableDataChanged();
        }

        ExcelParcelImporter.ImportedRow getRowAt(int row) {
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
            ExcelParcelImporter.ImportedRow r = rows[rowIndex];
            Parcel p = r.getParcel();
            if (columnIndex == 0) {
                return r.getRowNumber();
            }
            if (columnIndex == 7) {
                return r.getNote();
            }
            if (p == null) {
                return "\u2014";
            }
            switch (columnIndex) {
                case 1:
                    return Theme.formatParcelId(p.getTrackingId(), dsaMode);
                case 2:
                    return p.getCargoItem();
                case 3:
                    return p.getRecipientName();
                case 4:
                    return p.getDestinationZone();
                case 5:
                    return String.format("%.2f kg", p.getWeightKg());
                case 6:
                    return p.getPriority().getDisplayLabel(dsaMode);
                default:
                    return "";
            }
        }
    }
}
