package com.hms.view.components;

import com.hms.config.ThemeManager;

import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;

/**
 * Renders status or blood-group strings inside a JTable as sleek semantic pill badges.
 */
public class StatusBadgeRenderer extends JPanel implements TableCellRenderer {
    private final PillBadge badge = new PillBadge("", ThemeManager.infoBg(), ThemeManager.info());

    public StatusBadgeRenderer() {
        setLayout(new FlowLayout(FlowLayout.LEFT, 4, 6));
        setOpaque(true);
        add(badge);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        String text = value == null ? "-" : value.toString();
        Color[] colors = PillBadge.resolveColors(text);
        badge.setBadge(text, colors[0], colors[1]);
        if (isSelected) {
            setBackground(table.getSelectionBackground());
        } else {
            setBackground(row % 2 == 0 ? ThemeManager.cardBg()
                    : (ThemeManager.isDarkMode() ? new Color(0x162032) : new Color(0xF8FAFC)));
        }
        return this;
    }
}
