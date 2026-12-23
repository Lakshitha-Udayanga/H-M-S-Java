package com.hms.view.components;

import com.hms.config.ThemeManager;

import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Full-pill semantic status badge (e.g., Admitted, Paid, Low Stock, Available, In Consultation).
 */
public class PillBadge extends JLabel {
    private Color bg;
    private Color fg;

    public PillBadge(String text, Color bg, Color fg) {
        super(text, SwingConstants.CENTER);
        this.bg = bg;
        this.fg = fg;
        setOpaque(false);
        setFont(ThemeManager.fontBadge());
        setForeground(fg);
        setBorder(new EmptyBorder(4, 10, 4, 10));
    }

    public void setBadge(String text, Color bg, Color fg) {
        setText(text);
        this.bg = bg;
        this.fg = fg;
        setForeground(fg);
        repaint();
    }

    public static PillBadge forStatus(String status) {
        Color[] pair = resolveColors(status);
        return new PillBadge(status != null ? status : "-", pair[0], pair[1]);
    }

    public static Color[] resolveColors(String status) {
        if (status == null) return new Color[]{ThemeManager.border(), ThemeManager.textSecondary()};
        String s = status.trim().toUpperCase();
        if (s.contains("AVAILABLE") || s.contains("PAID") || s.contains("COMPLETED") || s.contains("NORMAL")
                || s.contains("DISCHARGED") || s.contains("DISPENSED") || s.contains("IN STOCK") || s.equals("ACTIVE")) {
            return new Color[]{ThemeManager.successBg(), ThemeManager.success()};
        }
        if (s.contains("OCCUPIED") || s.contains("EXPIRED") || s.contains("OUT OF STOCK") || s.contains("CRITICAL")
                || s.contains("UNPAID") || s.contains("CANCELLED") || s.contains("ALLERGY") || s.contains("DANGER")
                || s.equals("INACTIVE") || s.equals("VOID")) {
            return new Color[]{ThemeManager.dangerBg(), ThemeManager.danger()};
        }
        if (s.contains("MAINTENANCE") || s.contains("LOW STOCK") || s.contains("EXPIRING") || s.contains("PARTIAL")
                || s.contains("ADMITTED") || s.contains("ELEVATED") || s.contains("PENDING") || s.contains("WARNING")) {
            return new Color[]{ThemeManager.warningBg(), ThemeManager.warning()};
        }
        if (s.contains("CHECKED") || s.contains("CONSULTATION") || s.contains("OPD") || s.contains("ORDERED")
                || s.contains("SAMPLE") || s.contains("SCHEDULED") || s.contains("INFO")) {
            return new Color[]{ThemeManager.infoBg(), ThemeManager.info()};
        }
        // Blood groups & neutral pills
        return new Color[]{ThemeManager.primarySoftBg(), ThemeManager.primary()};
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(bg);
        g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
        g2.dispose();
        super.paintComponent(g);
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(Math.max(d.width + 4, 62), Math.max(d.height, 24));
    }
}
