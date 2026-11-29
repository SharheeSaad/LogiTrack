package com.logitrack.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Reusable custom-painted Swing widgets enforcing the LogiTrack Light &amp; Dark visual
 * aesthetic consistently across all dashboard tabs.
 */
public final class UiWidgets {

    private UiWidgets() {
    }

    /**
     * Rounded surface panel supporting both fixed colors and dynamic {@link Theme} suppliers
     * so Light/Dark mode transitions repaint immediately without rebuilding containers.
     */
    public static class RoundedPanel extends JPanel {
        private final int arc;
        private Color fillColor;
        private Color borderColor;
        private Supplier<Color> fillSupplier;
        private Supplier<Color> borderSupplier;
        private int borderThickness = 1;
        private boolean drawShadow = false;

        public RoundedPanel(int arc, Color fillColor, Color borderColor) {
            this.arc = arc;
            this.fillColor = fillColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        public RoundedPanel(int arc, Supplier<Color> fillSupplier, Supplier<Color> borderSupplier) {
            this.arc = arc;
            this.fillSupplier = fillSupplier;
            this.borderSupplier = borderSupplier;
            setOpaque(false);
        }

        public void setFillColor(Color fillColor) {
            this.fillSupplier = null;
            this.fillColor = fillColor;
            repaint();
        }

        public void setBorderColor(Color borderColor) {
            this.borderSupplier = null;
            this.borderColor = borderColor;
            repaint();
        }

        public void setThemeSuppliers(Supplier<Color> fillSupplier, Supplier<Color> borderSupplier) {
            this.fillSupplier = fillSupplier;
            this.borderSupplier = borderSupplier;
            repaint();
        }

        public void setBorderThickness(int borderThickness) {
            this.borderThickness = borderThickness;
            repaint();
        }

        public void setDrawShadow(boolean drawShadow) {
            this.drawShadow = drawShadow;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.enableHighQuality(g2);

            int w = getWidth();
            int h = getHeight();
            int inset = drawShadow ? 2 : 0;

            if (drawShadow) {
                g2.setColor(Theme.isDarkMode() ? new Color(0, 0, 0, 55) : new Color(0, 0, 0, 10));
                g2.fillRoundRect(inset, inset + 2, w - inset * 2, h - inset * 2 - 1, arc, arc);
            }

            Color resolvedFill = fillSupplier != null ? fillSupplier.get() : fillColor;
            if (resolvedFill != null) {
                g2.setColor(resolvedFill);
                g2.fillRoundRect(inset, inset, w - inset * 2 - 1, h - inset * 2 - 1, arc, arc);
            }

            Color resolvedBorder = borderSupplier != null ? borderSupplier.get() : borderColor;
            if (resolvedBorder != null && borderThickness > 0) {
                g2.setColor(resolvedBorder);
                g2.setStroke(new BasicStroke(borderThickness));
                g2.draw(new RoundRectangle2D.Float(
                        inset + 0.5f, inset + 0.5f,
                        w - inset * 2 - 1.5f, h - inset * 2 - 1.5f,
                        arc, arc));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Styled pill/rounded action button dynamically adapting to Light and Dark theme tokens.
     */
    public static class PillButton extends JButton {
        public enum Variant {
            PRIMARY_ORANGE,
            OUTLINE,
            SOFT_TINT,
            DANGER_OUTLINE
        }

        private final Variant variant;
        private final int arc;
        private boolean hovered = false;

        public PillButton(String text, Variant variant) {
            this(text, variant, 28);
        }

        public PillButton(String text, Variant variant, int arc) {
            super(text);
            this.variant = variant;
            this.arc = arc;
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(variant == Variant.PRIMARY_ORANGE ? Theme.FONT_BODY_BOLD : Theme.FONT_SMALL_BOLD);
            setMargin(new Insets(8, 16, 8, 16));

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
            });
        }

        private Color resolveForeground() {
            switch (variant) {
                case PRIMARY_ORANGE:
                    return Color.WHITE;
                case DANGER_OUTLINE:
                    return Theme.isDarkMode() ? Theme.FAIL_FG : Theme.PRIORITY_CRITICAL;
                case OUTLINE:
                case SOFT_TINT:
                default:
                    return Theme.TEXT_PRIMARY;
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            setForeground(resolveForeground());
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.enableHighQuality(g2);

            int w = getWidth();
            int h = getHeight();
            int effectiveArc = Math.min(arc, h);

            if (variant == Variant.PRIMARY_ORANGE) {
                if (isEnabled()) {
                    Color c1 = hovered ? new Color(0xFF, 0x45, 0x10) : Theme.ORANGE_START;
                    Color c2 = hovered ? new Color(0xFF, 0x73, 0x1A) : Theme.ORANGE_END;
                    g2.setPaint(new GradientPaint(0, 0, c1, w, 0, c2));
                } else {
                    g2.setColor(Theme.BORDER_STRONG);
                }
                g2.fillRoundRect(0, 0, w - 1, h - 1, effectiveArc, effectiveArc);
            } else if (variant == Variant.OUTLINE || variant == Variant.DANGER_OUTLINE) {
                g2.setColor(hovered ? Theme.SURFACE_SOFT_ROW : Theme.SURFACE_WHITE);
                g2.fillRoundRect(0, 0, w - 1, h - 1, effectiveArc, effectiveArc);
                Color border = variant == Variant.DANGER_OUTLINE
                        ? (Theme.isDarkMode() ? Theme.FAIL_BORDER : new Color(0xF5, 0xB8, 0xB8))
                        : Theme.BORDER_STRONG;
                g2.setColor(border);
                g2.setStroke(new BasicStroke(1.1f));
                g2.drawRoundRect(0, 0, w - 1, h - 1, effectiveArc, effectiveArc);
            } else {
                g2.setColor(hovered ? Theme.BORDER_HAIRLINE : Theme.SURFACE_WARM_TINT);
                g2.fillRoundRect(0, 0, w - 1, h - 1, effectiveArc, effectiveArc);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Rounded pill badge label used for priority tags, bay badges, and PASS/FAIL indicators.
     */
    public static class BadgeLabel extends JLabel {
        private Color bgColor;
        private Color borderColor;
        private final int arc;

        public BadgeLabel(String text, Color bgColor, Color fgColor) {
            this(text, bgColor, fgColor, null, 18);
        }

        public BadgeLabel(String text, Color bgColor, Color fgColor, Color borderColor, int arc) {
            super(text, CENTER);
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            this.arc = arc;
            setOpaque(false);
            setForeground(fgColor);
            setFont(Theme.FONT_BADGE);
            setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
        }

        public void setBadgeColors(Color bgColor, Color fgColor, Color borderColor) {
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            setForeground(fgColor);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.enableHighQuality(g2);
            int w = getWidth();
            int h = getHeight();
            int effectiveArc = Math.min(arc, h);

            if (bgColor != null) {
                g2.setColor(bgColor);
                g2.fillRoundRect(0, 0, w - 1, h - 1, effectiveArc, effectiveArc);
            }
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1.0f));
                g2.drawRoundRect(0, 0, w - 1, h - 1, effectiveArc, effectiveArc);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Warm pill search input featuring a painted magnifying glass icon and placeholder prompt.
     */
    public static class SearchPillField extends RoundedPanel {
        private final JTextField textField;
        private String placeholder;
        private boolean showingPlaceholder;
        private boolean focused = false;

        public SearchPillField(String placeholder, int columns) {
            super(28, () -> Theme.SURFACE_WARM_TINT, () -> Theme.BORDER_HAIRLINE);
            this.placeholder = placeholder;
            setLayout(new BorderLayout(6, 0));
            setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
            setPreferredSize(new Dimension(280, 36));
            setMinimumSize(new Dimension(210, 36));

            JComponent icon = new JComponent() {
                @Override
                public Dimension getPreferredSize() {
                    return new Dimension(16, 16);
                }

                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    Theme.enableHighQuality(g2);
                    int cy = getHeight() / 2 - 1;
                    g2.setColor(Theme.TEXT_SECONDARY);
                    g2.setStroke(new BasicStroke(1.6f));
                    g2.drawOval(2, cy - 5, 9, 9);
                    g2.drawLine(10, cy + 3, 14, cy + 7);
                    g2.dispose();
                }
            };

            textField = new JTextField(columns);
            textField.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
            textField.setOpaque(false);
            textField.setFont(Theme.FONT_SMALL);
            showPlaceholderState();

            textField.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    focused = true;
                    if (showingPlaceholder) {
                        textField.setText("");
                        textField.setForeground(Theme.TEXT_PRIMARY);
                        showingPlaceholder = false;
                    }
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focused = false;
                    if (textField.getText().trim().isEmpty()) {
                        showPlaceholderState();
                    }
                    repaint();
                }
            });

            setThemeSuppliers(
                    () -> Theme.SURFACE_WARM_TINT,
                    () -> focused ? Theme.ORANGE_END : Theme.BORDER_HAIRLINE
            );

            add(icon, BorderLayout.WEST);
            add(textField, BorderLayout.CENTER);
        }

        private void showPlaceholderState() {
            showingPlaceholder = true;
            textField.setForeground(Theme.TEXT_SECONDARY);
            textField.setCaretColor(Theme.TEXT_PRIMARY);
            textField.setText(placeholder);
        }

        public void setPlaceholder(String placeholder) {
            this.placeholder = placeholder;
            if (showingPlaceholder) {
                showPlaceholderState();
            }
        }

        public void applyTheme() {
            textField.setForeground(showingPlaceholder ? Theme.TEXT_SECONDARY : Theme.TEXT_PRIMARY);
            textField.setCaretColor(Theme.TEXT_PRIMARY);
            repaint();
        }

        public String getQueryText() {
            return showingPlaceholder ? "" : textField.getText().trim();
        }

        public void clearQuery() {
            if (textField.hasFocus()) {
                textField.setText("");
                showingPlaceholder = false;
            } else {
                showPlaceholderState();
            }
        }

        public JTextField getTextField() {
            return textField;
        }
    }

    /**
     * Vertical BoxLayout panel that tracks its JScrollPane viewport width cleanly
     * so child cards never clip horizontally when a vertical scrollbar appears.
     */
    public static class ScrollableStackPanel extends JPanel implements Scrollable {
        public ScrollableStackPanel() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /**
     * Top algorithm/benchmark summary card used on Tab 2 and Tab 3.
     */
    public static class MetricCard extends RoundedPanel {
        private final JLabel titleLabel;
        private final JLabel valueLabel;
        private final JLabel subtitleLabel;

        public MetricCard(String title, String primaryValue, String subtitle) {
            super(16, () -> Theme.SURFACE_WHITE, () -> Theme.BORDER_HAIRLINE);
            setDrawShadow(true);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(13, 18, 13, 18));

            titleLabel = new JLabel(title);
            titleLabel.setFont(Theme.FONT_SMALL_BOLD);
            titleLabel.setForeground(Theme.TEXT_SECONDARY);
            titleLabel.setAlignmentX(LEFT_ALIGNMENT);
            titleLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

            valueLabel = new JLabel(primaryValue);
            valueLabel.setFont(Theme.FONT_METRIC_VALUE);
            valueLabel.setForeground(Theme.TEXT_PRIMARY);
            valueLabel.setAlignmentX(LEFT_ALIGNMENT);
            valueLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

            subtitleLabel = new JLabel(subtitle);
            subtitleLabel.setFont(Theme.FONT_SMALL);
            subtitleLabel.setForeground(Theme.TEXT_SECONDARY);
            subtitleLabel.setAlignmentX(LEFT_ALIGNMENT);
            subtitleLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

            add(titleLabel);
            add(Box.createVerticalStrut(4));
            add(valueLabel);
            add(Box.createVerticalStrut(2));
            add(subtitleLabel);
        }

        public void setTitle(String title) {
            titleLabel.setText(title);
            revalidate();
            repaint();
        }

        public void setContent(String primaryValue, String subDetail) {
            valueLabel.setText(primaryValue);
            subtitleLabel.setText(subDetail);
            revalidate();
            repaint();
        }

        public void setValues(String primaryValue, String subtitle) {
            setContent(primaryValue, subtitle);
        }

        public void applyTheme() {
            titleLabel.setForeground(Theme.TEXT_SECONDARY);
            valueLabel.setForeground(Theme.TEXT_PRIMARY);
            subtitleLabel.setForeground(Theme.TEXT_SECONDARY);
            repaint();
        }
    }

    /**
     * Crisp pill toggle switch for flipping boolean UI modes (DSA Mode, Dark Mode).
     */
    public static class DsaToggleSwitch extends JComponent {
        private boolean selected;
        private final String labelText;
        private final Consumer<Boolean> listener;

        public DsaToggleSwitch(Consumer<Boolean> listener) {
            this("DSA View", listener);
        }

        public DsaToggleSwitch(String labelText, Consumer<Boolean> listener) {
            this.labelText = labelText;
            this.listener = listener;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(172, 28));
            setMaximumSize(new Dimension(190, 30));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    setSelected(!selected);
                    if (DsaToggleSwitch.this.listener != null) {
                        DsaToggleSwitch.this.listener.accept(selected);
                    }
                }
            });
        }

        public boolean isSelected() {
            return selected;
        }

        public void setSelected(boolean selected) {
            this.selected = selected;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.enableHighQuality(g2);

            int h = getHeight();
            int trackW = 40;
            int trackH = 22;
            int trackX = Math.max(4, getWidth() - trackW - 2);
            int trackY = (h - trackH) / 2;

            g2.setFont(Theme.FONT_SMALL_BOLD);
            g2.setColor(selected ? Theme.ORANGE_PRIMARY : Theme.TEXT_PRIMARY);
            g2.drawString(labelText, 4, (h + g2.getFontMetrics().getAscent() - g2.getFontMetrics().getDescent()) / 2);

            g2.setColor(selected ? Theme.TOGGLE_ON_TRACK : Theme.TOGGLE_OFF_TRACK);
            g2.fillRoundRect(trackX, trackY, trackW, trackH, trackH, trackH);

            int thumbSize = 16;
            int thumbX = selected ? (trackX + trackW - thumbSize - 3) : (trackX + 3);
            int thumbY = trackY + (trackH - thumbSize) / 2;
            g2.setColor(Color.WHITE);
            g2.fillOval(thumbX, thumbY, thumbSize, thumbSize);

            g2.dispose();
        }
    }

    /**
     * One-line workflow/explanation banner adapting cleanly to Light &amp; Dark themes.
     */
    public static class InfoBanner extends RoundedPanel {
        private final BadgeLabel badge;
        private final JLabel messageLabel;

        public InfoBanner(String initialText) {
            super(12, () -> Theme.BANNER_BG, () -> Theme.BANNER_BORDER);
            setLayout(new BorderLayout(10, 0));
            setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

            badge = new BadgeLabel("INFO", Theme.ORANGE_SOFT_BG, Theme.ORANGE_SOFT_TEXT,
                    Theme.BANNER_BORDER, 14);
            badge.setFont(new Font("Segoe UI", Font.BOLD, 10));

            messageLabel = new JLabel(initialText);
            messageLabel.setFont(Theme.FONT_SMALL);
            messageLabel.setForeground(Theme.TEXT_PRIMARY);

            add(badge, BorderLayout.WEST);
            add(messageLabel, BorderLayout.CENTER);
        }

        public void setText(String text) {
            messageLabel.setText(text);
        }

        public void applyTheme() {
            badge.setBadgeColors(Theme.ORANGE_SOFT_BG, Theme.ORANGE_SOFT_TEXT, Theme.BANNER_BORDER);
            messageLabel.setForeground(Theme.TEXT_PRIMARY);
            repaint();
        }
    }

    /**
     * Applies consistent pill styling to a {@link JComboBox} dynamically tracking {@link Theme}
     * in both Light and Dark modes.
     */
    public static <T> void styleComboBox(JComboBox<T> combo) {
        combo.setFont(Theme.FONT_SMALL_BOLD);
        combo.setOpaque(false);
        combo.setBackground(Theme.SURFACE_WARM_TINT);
        combo.setForeground(Theme.TEXT_PRIMARY);
        combo.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 8));
        combo.setFocusable(false);
        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton btn = new JButton() {
                    @Override
                    public Dimension getPreferredSize() {
                        return new Dimension(20, 20);
                    }

                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        Theme.enableHighQuality(g2);
                        int cx = getWidth() / 2;
                        int cy = getHeight() / 2;
                        g2.setColor(Theme.TEXT_SECONDARY);
                        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.drawLine(cx - 4, cy - 2, cx, cy + 2);
                        g2.drawLine(cx, cy + 2, cx + 4, cy - 2);
                        g2.dispose();
                    }
                };
                btn.setOpaque(false);
                btn.setContentAreaFilled(false);
                btn.setBorderPainted(false);
                btn.setFocusPainted(false);
                return btn;
            }

            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.enableHighQuality(g2);
                int w = c.getWidth();
                int h = c.getHeight();
                g2.setColor(Theme.SURFACE_WARM_TINT);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 14, 14);
                g2.setColor(Theme.BORDER_HAIRLINE);
                g2.drawRoundRect(0, 0, w - 1, h - 1, 14, 14);
                g2.dispose();
                super.paint(g, c);
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                // Background already painted cleanly by rounded pill container above.
            }
        });
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                label.setFont(Theme.FONT_SMALL_BOLD);
                label.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
                if (index == -1) {
                    label.setOpaque(false);
                    label.setForeground(Theme.TEXT_PRIMARY);
                } else {
                    label.setOpaque(true);
                    label.setBackground(isSelected ? Theme.AMBER_ROW_BG : Theme.SURFACE_WHITE);
                    label.setForeground(Theme.TEXT_PRIMARY);
                }
                return label;
            }
        });
    }

    /**
     * Re-applies current Light/Dark colors to an existing {@link JComboBox}.
     */
    public static <T> void refreshComboBoxTheme(JComboBox<T> combo) {
        combo.setBackground(Theme.SURFACE_WARM_TINT);
        combo.setForeground(Theme.TEXT_PRIMARY);
        combo.repaint();
    }

    /**
     * Custom rounded horizontal progress bar for loading bay capacities.
     */
    public static class CapacityProgressBar extends JComponent {
        private int current;
        private int max;

        public CapacityProgressBar(int current, int max) {
            this.current = current;
            this.max = Math.max(1, max);
            setPreferredSize(new Dimension(110, 7));
            setMinimumSize(new Dimension(60, 7));
        }

        public void setProgress(int current, int max) {
            this.current = current;
            this.max = Math.max(1, max);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.enableHighQuality(g2);

            int w = getWidth();
            int h = getHeight();
            int arc = h;

            g2.setColor(Theme.PROGRESS_TRACK);
            g2.fillRoundRect(0, 0, w, h, arc, arc);

            if (current > 0) {
                float ratio = Math.min(1.0f, (float) current / (float) max);
                int fillWidth = Math.max(h, Math.round(w * ratio));
                g2.setPaint(new GradientPaint(0, 0, Theme.ORANGE_START, fillWidth, 0, Theme.ORANGE_END));
                g2.fillRoundRect(0, 0, fillWidth, h, arc, arc);
            }
            g2.dispose();
        }
    }
}
