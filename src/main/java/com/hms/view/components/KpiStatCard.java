package com.hms.view.components;

import com.hms.config.ThemeManager;
import com.hms.util.SvgIcons;
import net.miginfocom.swing.MigLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Dashboard KPI Statistic Card with icon badge, large tabular metric, subtitle, and click drilldown.
 */
public class KpiStatCard extends RoundedCard {
    private final JLabel lblTitle = new JLabel();
    private final JLabel lblValue = new JLabel();
    private final JLabel lblSub = new JLabel();
    private final JPanel iconBox;
    private final SvgIcons.Name iconName;
    private final Color accent;
    private final Color softBg;
    private final JLabel iconLabel = new JLabel();

    public KpiStatCard(String title, String value, String subtitle, SvgIcons.Name iconName,
                       Color accent, Color softBg, Runnable onClick) {
        this.iconName = iconName;
        this.accent = accent;
        this.softBg = softBg;

        setLayout(new MigLayout("insets 16 18 16 18, fillx", "[grow][]"));

        lblTitle.setText(title);
        lblTitle.setFont(ThemeManager.fontSmall());
        lblTitle.setForeground(ThemeManager.textSecondary());

        lblValue.setText(value);
        lblValue.setFont(ThemeManager.fontKpi());
        lblValue.setForeground(ThemeManager.textPrimary());

        lblSub.setText(subtitle);
        lblSub.setFont(ThemeManager.fontSmall());
        lblSub.setForeground(accent);

        iconBox = new JPanel(new MigLayout("insets 0, align center center")) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ThemeManager.isDarkMode() ? new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 45) : softBg);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
                g2.dispose();
            }
        };
        iconBox.setOpaque(false);
        iconBox.setPreferredSize(new Dimension(38, 38));
        iconLabel.setIcon(SvgIcons.of(iconName, 20, accent));
        iconBox.add(iconLabel);

        add(lblTitle, "cell 0 0, growx");
        add(iconBox, "cell 1 0 1 2, top, right");
        add(lblValue, "cell 0 1, gaptop 4");
        add(lblSub, "cell 0 2 2 1, gaptop 4");

        if (onClick != null) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    onClick.run();
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    setCustomColors(ThemeManager.cardBg(), accent);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    clearCustomColors();
                }
            });
        }
    }

    public void updateValues(String value, String subtitle) {
        lblValue.setText(value);
        lblSub.setText(subtitle);
        refreshTheme();
    }

    public void refreshTheme() {
        lblTitle.setForeground(ThemeManager.textSecondary());
        lblValue.setForeground(ThemeManager.textPrimary());
        iconLabel.setIcon(SvgIcons.of(iconName, 20, accent));
        clearCustomColors();
        repaint();
    }
}
