package com.hms.view.components;

import com.hms.config.ThemeManager;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Crisp rounded surface card respecting SmartHMS Light & Dark design tokens.
 */
public class RoundedCard extends JPanel {
    private int arc = 14;
    private Color customFill;
    private Color customBorder;

    public RoundedCard() {
        setOpaque(false);
    }

    public RoundedCard(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    public void setArc(int arc) {
        this.arc = arc;
        repaint();
    }

    public void setCustomColors(Color fill, Color border) {
        this.customFill = fill;
        this.customBorder = border;
        repaint();
    }

    public void clearCustomColors() {
        this.customFill = null;
        this.customBorder = null;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        Color fill = customFill != null ? customFill : ThemeManager.cardBg();
        Color stroke = customBorder != null ? customBorder : ThemeManager.border();

        g2.setColor(fill);
        g2.fill(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, arc, arc));
        g2.setColor(stroke);
        g2.setStroke(new BasicStroke(1.0f));
        g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, arc, arc));
        g2.dispose();
        super.paintComponent(g);
    }
}
