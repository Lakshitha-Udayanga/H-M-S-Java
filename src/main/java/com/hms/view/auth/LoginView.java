package com.hms.view.auth;

import com.formdev.flatlaf.FlatClientProperties;
import com.hms.config.DatabaseManager;
import com.hms.config.ThemeManager;
import com.hms.util.SvgIcons;
import com.hms.view.components.RoundedCard;
import com.hms.view.components.UiFactory;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.function.BiConsumer;

/**
 * Modern Split-Screen Authentication Window replacing legacy login.java.
 * Zero hardcoded credentials, zero SQL, real password reveal & inline error feedback.
 */
public class LoginView extends JFrame {
    private final JTextField txtUsername = new JTextField();
    private final JPasswordField txtPassword = new JPasswordField();
    private final JButton btnLogin = UiFactory.primaryButton("Sign In to SmartHMS");
    private final JButton btnClear = UiFactory.secondaryButton("Clear");
    private final JLabel lblError = new JLabel(" ");
    private BiConsumer<String, String> onLoginSubmit;

    public LoginView() {
        super("SmartHMS — Secure Clinical Sign In");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(940, 580);
        setMinimumSize(new Dimension(820, 520));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildLeftBrandPanel(), BorderLayout.WEST);
        root.add(buildRightAuthPanel(), BorderLayout.CENTER);
        setContentPane(root);
        getRootPane().setDefaultButton(btnLogin);
    }

    private JPanel buildLeftBrandPanel() {
        JPanel left = new JPanel(new MigLayout("insets 42 36 36 36, fill, wrap 1", "[grow]")) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, new Color(0x0F172A),
                        getWidth(), getHeight(), new Color(0x115E59));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        left.setPreferredSize(new Dimension(410, 580));

        JLabel logo = new JLabel("  SmartHMS", SvgIcons.of(SvgIcons.Name.LOGO_CROSS, 34, new Color(0x14B8A6)), SwingConstants.LEFT);
        logo.setFont(new Font("Segoe UI", Font.BOLD, 28));
        logo.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("<html><body style='width:310px'>Smart Hospital Management System<br/>Layered MVC Clinical &amp; Operational Suite</body></html>");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitle.setForeground(new Color(0xCBD5E1));

        left.add(logo, "gaptop 12");
        left.add(subtitle, "gaptop 10, gapbottom 24");

        String[] features = {
                "Role-Based Clinical Access (BCrypt + Audit Trail)",
                "Patient EMR, Allergy Safety Banners & QR ID Cards",
                "Smart OPD Token Queue & Conflict-Free Scheduling",
                "Visual Ward Bed Occupancy Map & Auto-Billing",
                "Pharmacy Stock/Expiry Alerts & Branded PDF Invoices"
        };
        for (String f : features) {
            JLabel item = new JLabel("  " + f, SvgIcons.of(SvgIcons.Name.CHECK, 16, new Color(0x2DD4BF)), SwingConstants.LEFT);
            item.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            item.setForeground(new Color(0xE2E8F0));
            left.add(item, "gaptop 8");
        }

        JLabel dbBadge = new JLabel("Database: " + DatabaseManager.getActiveDatabaseLabel());
        dbBadge.setFont(new Font("Consolas", Font.PLAIN, 11));
        dbBadge.setForeground(new Color(0x99F6E4));
        left.add(dbBadge, "pushy, bottom, gaptop 24");

        return left;
    }

    private JPanel buildRightAuthPanel() {
        JPanel wrapper = new JPanel(new MigLayout("insets 32, fill, align center center", "[grow]"));
        wrapper.setBackground(ThemeManager.canvasBg());

        RoundedCard card = new RoundedCard(new MigLayout("insets 32 34 28 34, fillx, wrap 1", "[grow]"));
        card.setPreferredSize(new Dimension(420, 440));

        JLabel heading = new JLabel("Welcome Back");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 24));
        heading.setForeground(ThemeManager.textPrimary());

        JLabel desc = UiFactory.mutedLabel("Sign in with your hospital staff credentials");

        JLabel lblU = new JLabel("Username");
        lblU.setFont(ThemeManager.fontBodyBold());
        txtUsername.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Enter username (e.g., admin)");
        txtUsername.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        txtUsername.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 6,10,6,10");

        JLabel lblP = new JLabel("Password");
        lblP.setFont(ThemeManager.fontBodyBold());
        txtPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Enter password");
        txtPassword.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 6,10,6,10; showRevealButton: true");

        lblError.setFont(ThemeManager.fontSmall());
        lblError.setForeground(ThemeManager.danger());

        btnLogin.addActionListener(e -> submit());
        btnClear.addActionListener(e -> {
            txtUsername.setText("");
            txtPassword.setText("");
            lblError.setText(" ");
            txtUsername.requestFocusInWindow();
        });

        JPanel btnRow = new JPanel(new MigLayout("insets 0, fillx", "[grow][]"));
        btnRow.setOpaque(false);
        btnRow.add(btnLogin, "growx, h 40!");
        btnRow.add(btnClear, "gapleft 8, h 40!");

        JLabel demoHint = new JLabel("<html><body style='width:330px; color:#64748B; font-size:11px;'>"
                + "<b>Demo Staff Accounts:</b><br/>"
                + "Admin: <code>admin / admin123</code> &nbsp;|&nbsp; Doctor: <code>dr.fernando / doctor123</code><br/>"
                + "Reception: <code>reception / recep123</code> &nbsp;|&nbsp; Pharmacy: <code>pharmacy / pharm123</code><br/>"
                + "Cashier: <code>cashier / cash123</code> &nbsp;|&nbsp; Lab: <code>lab / lab123</code>"
                + "</body></html>");
        demoHint.setBorder(new EmptyBorder(10, 0, 0, 0));

        card.add(heading);
        card.add(desc, "gapbottom 18");
        card.add(lblU, "gaptop 4");
        card.add(txtUsername, "growx, h 38!");
        card.add(lblP, "gaptop 12");
        card.add(txtPassword, "growx, h 38!");
        card.add(lblError, "gaptop 8, growx");
        card.add(btnRow, "gaptop 10, growx");
        card.add(demoHint, "gaptop 12, growx");

        wrapper.add(card, "align center center");
        return wrapper;
    }

    private void submit() {
        lblError.setText(" ");
        if (onLoginSubmit != null) {
            onLoginSubmit.accept(txtUsername.getText().trim(), new String(txtPassword.getPassword()));
        }
    }

    public void setOnLoginSubmit(BiConsumer<String, String> handler) {
        this.onLoginSubmit = handler;
    }

    public void setBusy(boolean busy) {
        btnLogin.setEnabled(!busy);
        btnLogin.setText(busy ? "Signing in..." : "Sign In to SmartHMS");
    }

    public void showError(String message) {
        lblError.setText("<html><body style='width:330px'>" + message + "</body></html>");
    }
}
