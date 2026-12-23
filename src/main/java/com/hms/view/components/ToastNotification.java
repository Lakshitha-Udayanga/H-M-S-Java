package com.hms.view.components;

import com.hms.config.ThemeManager;

import javax.swing.JLabel;
import javax.swing.JWindow;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;

/**
 * Non-blocking modern floating toast notification (replaces intrusive JOptionPane spam).
 */
public final class ToastNotification {
    public enum Type { SUCCESS, ERROR, WARNING, INFO }

    private ToastNotification() {}

    public static void show(Component parent, String message, Type type) {
        Window owner = (parent instanceof Window) ? (Window) parent : javax.swing.SwingUtilities.getWindowAncestor(parent);
        JWindow toast = new JWindow(owner);
        Color accent;
        switch (type) {
            case SUCCESS: accent = ThemeManager.success(); break;
            case ERROR: accent = ThemeManager.danger(); break;
            case WARNING: accent = ThemeManager.warning(); break;
            default: accent = ThemeManager.primary(); break;
        }

        RoundedCard card = new RoundedCard(new BorderLayout(10, 0));
        card.setCustomColors(ThemeManager.isDarkMode() ? new Color(0x1E293B) : new Color(0x0F172A), accent);
        card.setBorder(new EmptyBorder(12, 18, 12, 18));

        JLabel dot = new JLabel("●");
        dot.setForeground(accent);
        JLabel text = new JLabel("<html><body style='width:290px'>" + escapeHtml(message) + "</body></html>");
        text.setForeground(Color.WHITE);
        text.setFont(ThemeManager.fontBody());

        card.add(dot, BorderLayout.WEST);
        card.add(text, BorderLayout.CENTER);
        toast.setContentPane(card);
        toast.setBackground(new Color(0, 0, 0, 0));
        toast.pack();
        try {
            toast.setShape(new RoundRectangle2D.Double(0, 0, toast.getWidth(), toast.getHeight(), 14, 14));
        } catch (UnsupportedOperationException ignored) {}

        if (owner != null && owner.isShowing()) {
            int x = owner.getX() + owner.getWidth() - toast.getWidth() - 28;
            int y = owner.getY() + owner.getHeight() - toast.getHeight() - 28;
            toast.setLocation(Math.max(20, x), Math.max(20, y));
        } else {
            toast.setLocationRelativeTo(null);
        }

        toast.setVisible(true);
        Timer timer = new Timer(3200, e -> toast.dispose());
        timer.setRepeats(false);
        timer.start();
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
