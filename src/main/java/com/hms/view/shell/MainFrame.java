package com.hms.view.shell;

import com.formdev.flatlaf.FlatClientProperties;
import com.hms.config.DatabaseManager;
import com.hms.config.ThemeManager;
import com.hms.model.User;
import com.hms.util.SvgIcons;
import com.hms.view.components.ToastNotification;
import com.hms.view.components.UiFactory;
import net.miginfocom.swing.MigLayout;

import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.border.MatteBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Unified Responsive SmartHMS Desktop Application Shell.
 * Features role-filtered dark-slate sidebar, TopCommandBar with Ctrl+K Global Search,
 * live Light/Dark theme switch, notification bell, and CardLayout module viewport.
 */
public class MainFrame extends JFrame {
    private final User currentUser;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel viewport = new JPanel(cardLayout);
    private final JPanel navListPanel = new JPanel(new MigLayout("insets 10 12 10 12, fillx, wrap 1", "[grow]"));
    private final JPanel headerBar = new JPanel(new MigLayout("insets 12 24 12 24, fillx", "[grow][320!]12[]10[]"));

    private final JLabel lblPageTitle = new JLabel("Hospital Operations Dashboard");
    private final JLabel lblPageSubtitle = new JLabel("Real-time clinical & operational overview");
    private final JTextField txtGlobalSearch = UiFactory.searchField("Search Patient NIC, Name, Code... (Ctrl+K)");
    private final JButton btnAlerts = UiFactory.secondaryButton("Alerts (0)");
    private final JButton btnQuickNewPatient = UiFactory.primaryButton("+ New Patient");
    private final JButton btnThemeToggle = new JButton();
    private final JButton btnLogout = new JButton();

    private final Map<String, NavEntry> navEntries = new LinkedHashMap<>();
    private String activeKey;

    private Consumer<String> onGlobalSearch;
    private Runnable onAlertsClicked;
    private Runnable onQuickNewPatient;
    private Runnable onThemeToggle;
    private Runnable onLogout;

    private static final class NavEntry {
        private final String key;
        private final String title;
        private final String subtitle;
        private final SvgIcons.Name icon;
        private final JButton button;
        private final JComponent view;

        private NavEntry(String key, String title, String subtitle, SvgIcons.Name icon,
                         JButton button, JComponent view) {
            this.key = key;
            this.title = title;
            this.subtitle = subtitle;
            this.icon = icon;
            this.button = button;
            this.view = view;
        }

        public String key() { return key; }
        public String title() { return title; }
        public String subtitle() { return subtitle; }
        public SvgIcons.Name icon() { return icon; }
        public JButton button() { return button; }
        public JComponent view() { return view; }
    }

    public MainFrame(User user) {
        super("SmartHMS — Smart Hospital Management System");
        this.currentUser = user;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1340, 820);
        setMinimumSize(new Dimension(1080, 680));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildSidebar(), BorderLayout.WEST);

        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.add(buildHeaderBar(), BorderLayout.NORTH);
        viewport.setBackground(ThemeManager.canvasBg());
        mainArea.add(viewport, BorderLayout.CENTER);

        root.add(mainArea, BorderLayout.CENTER);
        setContentPane(root);
        installKeyboardShortcuts();
        applyDynamicThemeColors();
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(242, 820));
        sidebar.setBackground(ThemeManager.sidebarBg());

        // Brand Header
        JPanel brand = new JPanel(new MigLayout("insets 20 18 16 18, fillx", "[]"));
        brand.setOpaque(false);
        JLabel logo = new JLabel("  SmartHMS", SvgIcons.of(SvgIcons.Name.LOGO_CROSS, 28, new Color(0x14B8A6)), SwingConstants.LEFT);
        logo.setFont(new Font("Segoe UI", Font.BOLD, 20));
        logo.setForeground(Color.WHITE);
        brand.add(logo, "growx");

        navListPanel.setOpaque(false);

        // User Profile Footer
        JPanel footer = new JPanel(new MigLayout("insets 14 14 16 14, fillx", "[grow][][]"));
        footer.setOpaque(false);
        footer.setBorder(new MatteBorder(1, 0, 0, 0, new Color(0x1E293B)));

        JPanel userMeta = new JPanel(new MigLayout("insets 0, wrap 1, gapy 1"));
        userMeta.setOpaque(false);
        JLabel uName = new JLabel(currentUser.getFullName());
        uName.setFont(ThemeManager.fontBodyBold());
        uName.setForeground(Color.WHITE);
        JLabel uRole = new JLabel(currentUser.getRole().getDisplayName());
        uRole.setFont(ThemeManager.fontSmall());
        uRole.setForeground(new Color(0x94A3B8));
        JLabel dbTag = new JLabel(DatabaseManager.isMysqlActive() ? "● MySQL 8" : "● H2 Dev DB");
        dbTag.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        dbTag.setForeground(new Color(0x5EEAD4));
        userMeta.add(uName);
        userMeta.add(uRole);
        userMeta.add(dbTag);

        styleSidebarIconButton(btnThemeToggle, "Toggle Light/Dark Mode (Ctrl+Shift+D)");
        updateThemeButtonIcon();
        btnThemeToggle.addActionListener(e -> {
            if (onThemeToggle != null) onThemeToggle.run();
        });

        styleSidebarIconButton(btnLogout, "Sign Out");
        btnLogout.setIcon(SvgIcons.of(SvgIcons.Name.LOGOUT, 17, new Color(0xF87171)));
        btnLogout.addActionListener(e -> {
            if (onLogout != null) onLogout.run();
        });

        footer.add(userMeta, "growx");
        footer.add(btnThemeToggle, "w 32!, h 32!");
        footer.add(btnLogout, "w 32!, h 32!");

        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(UiFactory.cleanScroll(navListPanel), BorderLayout.CENTER);
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildHeaderBar() {
        JPanel titleBox = new JPanel(new MigLayout("insets 0, wrap 1, gapy 1"));
        titleBox.setOpaque(false);
        lblPageTitle.setFont(ThemeManager.fontTitle());
        lblPageSubtitle.setFont(ThemeManager.fontSmall());
        titleBox.add(lblPageTitle);
        titleBox.add(lblPageSubtitle);

        txtGlobalSearch.addActionListener(e -> {
            if (onGlobalSearch != null) onGlobalSearch.accept(txtGlobalSearch.getText().trim());
        });

        btnAlerts.setIcon(SvgIcons.of(SvgIcons.Name.BELL, 15, ThemeManager.warning()));
        btnAlerts.addActionListener(e -> {
            if (onAlertsClicked != null) onAlertsClicked.run();
        });

        btnQuickNewPatient.addActionListener(e -> {
            if (onQuickNewPatient != null) onQuickNewPatient.run();
        });

        headerBar.add(titleBox, "growx");
        headerBar.add(txtGlobalSearch, "growx, h 36!");
        headerBar.add(btnAlerts, "h 36!");
        headerBar.add(btnQuickNewPatient, "h 36!");
        return headerBar;
    }

    public void registerModule(String key, String navLabel, String pageTitle, String subtitle,
                               SvgIcons.Name icon, JComponent view, boolean visibleToRole) {
        if (!visibleToRole) return;

        JButton navBtn = new JButton("  " + navLabel);
        navBtn.setHorizontalAlignment(SwingConstants.LEFT);
        navBtn.setIcon(SvgIcons.of(icon, 18, ThemeManager.sidebarText()));
        navBtn.setFont(ThemeManager.fontBodyBold());
        navBtn.setForeground(ThemeManager.sidebarText());
        navBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        navBtn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; borderWidth: 0; focusWidth: 0; margin: 9,14,9,14; background: #0F172A; hoverBackground: #1E293B");
        navBtn.addActionListener(e -> showModule(key));

        navListPanel.add(navBtn, "growx, gaptop 3");
        viewport.add(view, key);
        navEntries.put(key, new NavEntry(key, pageTitle, subtitle, icon, navBtn, view));
    }

    public void showModule(String key) {
        NavEntry entry = navEntries.get(key);
        if (entry == null) return;
        activeKey = key;
        cardLayout.show(viewport, key);
        lblPageTitle.setText(entry.title());
        lblPageSubtitle.setText(entry.subtitle());

        for (NavEntry item : navEntries.values()) {
            boolean active = item.key().equals(key);
            item.button().setIcon(SvgIcons.of(item.icon(), 18, active ? Color.WHITE : ThemeManager.sidebarText()));
            item.button().setForeground(active ? Color.WHITE : ThemeManager.sidebarText());
            item.button().putClientProperty(FlatClientProperties.STYLE, active
                    ? "arc: 10; borderWidth: 0; focusWidth: 0; margin: 9,14,9,14; background: #0D9488; hoverBackground: #0F766E"
                    : "arc: 10; borderWidth: 0; focusWidth: 0; margin: 9,14,9,14; background: #0F172A; hoverBackground: #1E293B");
        }

        if (entry.view() instanceof RefreshableView) {
            ((RefreshableView) entry.view()).refreshData();
        }
    }

    public void refreshActiveModule() {
        if (activeKey == null) return;
        NavEntry entry = navEntries.get(activeKey);
        if (entry != null && entry.view() instanceof RefreshableView) {
            ((RefreshableView) entry.view()).refreshData();
        }
    }

    public void updateAlertCount(int count) {
        btnAlerts.setText("Alerts (" + count + ")");
        btnAlerts.setIcon(SvgIcons.of(SvgIcons.Name.BELL, 15, count > 0 ? ThemeManager.danger() : ThemeManager.textSecondary()));
    }

    public void setQuickNewPatientVisible(boolean visible) {
        btnQuickNewPatient.setVisible(visible);
    }

    public void applyDynamicThemeColors() {
        headerBar.setBackground(ThemeManager.headerBg());
        headerBar.setBorder(new MatteBorder(0, 0, 1, 0, ThemeManager.border()));
        lblPageTitle.setForeground(ThemeManager.textPrimary());
        lblPageSubtitle.setForeground(ThemeManager.textSecondary());
        viewport.setBackground(ThemeManager.canvasBg());
        updateThemeButtonIcon();
        for (NavEntry e : navEntries.values()) {
            if (e.view() instanceof RefreshableView) {
                ((RefreshableView) e.view()).onThemeChanged();
            }
        }
        repaint();
    }

    private void updateThemeButtonIcon() {
        btnThemeToggle.setIcon(SvgIcons.of(
                ThemeManager.isDarkMode() ? SvgIcons.Name.SUN : SvgIcons.Name.MOON,
                17, new Color(0x5EEAD4)));
    }

    private void styleSidebarIconButton(JButton btn, String tooltip) {
        btn.setToolTipText(tooltip);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; borderWidth: 0; focusWidth: 0; background: #1E293B; hoverBackground: #334155");
    }

    private void installKeyboardShortcuts() {
        JComponent root = getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_K, KeyEvent.CTRL_DOWN_MASK), "globalSearch");
        root.getActionMap().put("globalSearch", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                txtGlobalSearch.requestFocusInWindow();
                txtGlobalSearch.selectAll();
            }
        });

        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_D, KeyEvent.CTRL_DOWN_MASK | KeyEvent.SHIFT_DOWN_MASK), "toggleTheme");
        root.getActionMap().put("toggleTheme", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (onThemeToggle != null) onThemeToggle.run();
            }
        });

        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "refreshView");
        root.getActionMap().put("refreshView", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshActiveModule();
                ToastNotification.show(MainFrame.this, "Workspace refreshed", ToastNotification.Type.INFO);
            }
        });
    }

    public void setOnGlobalSearch(Consumer<String> onGlobalSearch) { this.onGlobalSearch = onGlobalSearch; }
    public void setOnAlertsClicked(Runnable onAlertsClicked) { this.onAlertsClicked = onAlertsClicked; }
    public void setOnQuickNewPatient(Runnable onQuickNewPatient) { this.onQuickNewPatient = onQuickNewPatient; }
    public void setOnThemeToggle(Runnable onThemeToggle) { this.onThemeToggle = onThemeToggle; }
    public void setOnLogout(Runnable onLogout) { this.onLogout = onLogout; }
}
