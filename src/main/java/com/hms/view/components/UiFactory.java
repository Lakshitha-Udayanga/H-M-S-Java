package com.hms.view.components;

import com.formdev.flatlaf.FlatClientProperties;
import com.hms.config.ThemeManager;
import com.hms.util.SvgIcons;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Cursor;

/**
 * Factory for consistent SmartHMS FlatLaf buttons, search fields, filter pills, and styled tables.
 */
public final class UiFactory {
    private UiFactory() {}

    public static JButton primaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(ThemeManager.fontBodyBold());
        btn.setForeground(Color.WHITE);
        btn.setBackground(ThemeManager.primary());
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; borderWidth: 0; focusWidth: 1; innerFocusWidth: 0; margin: 7,16,7,16; "
                        + "background: #0D9488; hoverBackground: #0F766E; pressedBackground: #115E59; foreground: #FFFFFF");
        return btn;
    }

    public static JButton secondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(ThemeManager.fontBodyBold());
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; margin: 7,14,7,14; focusWidth: 1");
        return btn;
    }

    public static JButton dangerButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(ThemeManager.fontBodyBold());
        btn.setForeground(Color.WHITE);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; borderWidth: 0; margin: 7,14,7,14; background: #DC2626; hoverBackground: #B91C1C; foreground: #FFFFFF");
        return btn;
    }

    public static JToggleButton filterPill(String text, boolean selected) {
        JToggleButton pill = new JToggleButton(text, selected);
        pill.setFont(ThemeManager.fontSmall());
        pill.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        pill.putClientProperty(FlatClientProperties.STYLE,
                "arc: 999; margin: 5,14,5,14; selectedBackground: #0D9488; selectedForeground: #FFFFFF");
        return pill;
    }

    public static JTextField searchField(String placeholder) {
        JTextField tf = new JTextField();
        tf.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        tf.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        tf.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON,
                SvgIcons.of(SvgIcons.Name.SEARCH, 15, ThemeManager.textSecondary()));
        tf.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 4,8,4,8");
        return tf;
    }

    public static JTextField inputField(String placeholder) {
        JTextField tf = new JTextField();
        tf.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        tf.putClientProperty(FlatClientProperties.STYLE, "arc: 8; margin: 4,8,4,8");
        return tf;
    }

    public static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(ThemeManager.fontSection());
        l.setForeground(ThemeManager.textPrimary());
        return l;
    }

    public static JLabel mutedLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(ThemeManager.fontSmall());
        l.setForeground(ThemeManager.textSecondary());
        return l;
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(40);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setFont(ThemeManager.fontBadge());
    }

    public static JScrollPane cleanScroll(java.awt.Component comp) {
        JScrollPane sp = new JScrollPane(comp);
        sp.setBorder(new EmptyBorder(0, 0, 0, 0));
        sp.getViewport().setOpaque(false);
        sp.setOpaque(false);
        return sp;
    }
}
