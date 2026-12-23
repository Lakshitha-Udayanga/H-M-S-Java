package com.hms.view.components;

import com.hms.config.ThemeManager;
import net.miginfocom.swing.MigLayout;

import javax.swing.JLabel;
import java.awt.Color;

/**
 * Interactive vital-sign display card that automatically changes color state (Normal / Elevated / Critical).
 */
public class VitalMetricCard extends RoundedCard {
    private final JLabel lblTitle = new JLabel();
    private final JLabel lblValue = new JLabel();
    private final JLabel lblStatus = new JLabel();

    public VitalMetricCard(String title, String initialValue, String initialStatus) {
        setLayout(new MigLayout("insets 12 14 12 14, fillx, wrap 1"));
        setArc(12);
        lblTitle.setText(title);
        lblTitle.setFont(ThemeManager.fontSmall());
        lblTitle.setForeground(ThemeManager.textSecondary());

        lblValue.setText(initialValue);
        lblValue.setFont(ThemeManager.fontSection());
        lblValue.setForeground(ThemeManager.textPrimary());

        lblStatus.setText(initialStatus);
        lblStatus.setFont(ThemeManager.fontBadge());
        lblStatus.setForeground(ThemeManager.textSecondary());

        add(lblTitle);
        add(lblValue, "gaptop 2");
        add(lblStatus, "gaptop 2");
    }

    public void setMetric(String value, String status, String severity) {
        lblValue.setText(value);
        lblStatus.setText(status);
        lblTitle.setForeground(ThemeManager.textSecondary());
        lblValue.setForeground(ThemeManager.textPrimary());

        Color fg;
        Color bg;
        switch (severity.toUpperCase()) {
            case "CRITICAL":
            case "DANGER":
                fg = ThemeManager.danger();
                bg = ThemeManager.dangerBg();
                break;
            case "ELEVATED":
            case "WARNING":
                fg = ThemeManager.warning();
                bg = ThemeManager.warningBg();
                break;
            case "NORMAL":
            case "SUCCESS":
                fg = ThemeManager.success();
                bg = ThemeManager.successBg();
                break;
            default:
                fg = ThemeManager.primary();
                bg = ThemeManager.primarySoftBg();
                break;
        }
        lblStatus.setForeground(fg);
        setCustomColors(bg, fg);
    }
}
