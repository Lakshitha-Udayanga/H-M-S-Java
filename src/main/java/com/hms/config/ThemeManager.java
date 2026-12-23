package com.hms.config;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ThemeManager {
    private static final Logger log = LoggerFactory.getLogger(ThemeManager.class);
    private static volatile boolean darkMode = false;
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    private ThemeManager() {}

    public static void setupInitialTheme() {
        FlatLaf.registerCustomDefaultsSource("themes");
        boolean startDark = "DARK".equalsIgnoreCase(AppConfig.getInstance().getDefaultTheme());
        applyTheme(startDark, false);
    }

    public static void applyTheme(boolean dark, boolean notifyListeners) {
        darkMode = dark;
        try {
            if (dark) {
                FlatDarkLaf.setup();
                UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));
            } else {
                FlatLightLaf.setup();
                UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));
            }
            FlatLaf.registerCustomDefaultsSource("themes");
            // Apply custom theme token overrides cleanly
            if (dark) {
                FlatDarkLaf.setup();
            } else {
                FlatLightLaf.setup();
            }
            UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));
            UIManager.put("Component.arc", 10);
            UIManager.put("Button.arc", 10);
            UIManager.put("TextComponent.arc", 10);
            UIManager.put("Component.focusWidth", 1);
            UIManager.put("Component.accentColor", primary());
            UIManager.put("Panel.background", canvasBg());
            UIManager.put("Table.rowHeight", 40);
            UIManager.put("Table.showHorizontalLines", true);
            UIManager.put("Table.showVerticalLines", false);
            UIManager.put("Table.background", cardBg());
            UIManager.put("Table.alternateRowColor", dark ? new Color(0x162032) : new Color(0xF8FAFC));
            UIManager.put("Table.gridColor", border());
            UIManager.put("TableHeader.background", dark ? new Color(0x0F172A) : new Color(0xF1F5F9));
            UIManager.put("TableHeader.foreground", textSecondary());
            UIManager.put("TableHeader.height", 38);
            UIManager.put("ScrollBar.width", 10);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("TabbedPane.underlineColor", primary());
            UIManager.put("TabbedPane.tabHeight", 36);

            if (notifyListeners) {
                FlatLaf.updateUI();
                for (Runnable r : listeners) {
                    try {
                        r.run();
                    } catch (Exception ex) {
                        log.warn("Theme listener failed", ex);
                    }
                }
            }
        } catch (Exception ex) {
            log.error("Failed to apply FlatLaf theme", ex);
        }
    }

    public static void toggleTheme() {
        applyTheme(!darkMode, true);
    }

    public static boolean isDarkMode() {
        return darkMode;
    }

    public static void addThemeChangeListener(Runnable listener) {
        listeners.add(listener);
    }

    public static void removeThemeChangeListener(Runnable listener) {
        listeners.remove(listener);
    }

    // ---- Design System Tokens ----
    public static Color primary() { return darkMode ? new Color(0x14B8A6) : new Color(0x0D9488); }
    public static Color primaryHover() { return darkMode ? new Color(0x2DD4BF) : new Color(0x0F766E); }
    public static Color primarySoftBg() { return darkMode ? new Color(0x134E4A) : new Color(0xCCFBF1); }
    public static Color sidebarBg() { return darkMode ? new Color(0x090E1A) : new Color(0x0F172A); }
    public static Color sidebarText() { return new Color(0xCBD5E1); }
    public static Color sidebarHover() { return new Color(0x1E293B); }
    public static Color canvasBg() { return darkMode ? new Color(0x0B1120) : new Color(0xF8FAFC); }
    public static Color cardBg() { return darkMode ? new Color(0x1E293B) : new Color(0xFFFFFF); }
    public static Color headerBg() { return darkMode ? new Color(0x0F172A) : new Color(0xFFFFFF); }
    public static Color border() { return darkMode ? new Color(0x334155) : new Color(0xE2E8F0); }
    public static Color textPrimary() { return darkMode ? new Color(0xF8FAFC) : new Color(0x0F172A); }
    public static Color textSecondary() { return darkMode ? new Color(0x94A3B8) : new Color(0x475569); }

    public static Color success() { return darkMode ? new Color(0x34D399) : new Color(0x059669); }
    public static Color successBg() { return darkMode ? new Color(0x064E3B) : new Color(0xECFDF5); }
    public static Color warning() { return darkMode ? new Color(0xFBBF24) : new Color(0xD97706); }
    public static Color warningBg() { return darkMode ? new Color(0x451A03) : new Color(0xFFFBEB); }
    public static Color danger() { return darkMode ? new Color(0xF87171) : new Color(0xDC2626); }
    public static Color dangerBg() { return darkMode ? new Color(0x450A0A) : new Color(0xFEF2F2); }
    public static Color info() { return darkMode ? new Color(0x60A5FA) : new Color(0x2563EB); }
    public static Color infoBg() { return darkMode ? new Color(0x1E3A8A) : new Color(0xEFF6FF); }

    public static Font fontTitle() { return new Font("Segoe UI", Font.BOLD, 22); }
    public static Font fontSection() { return new Font("Segoe UI", Font.BOLD, 15); }
    public static Font fontKpi() { return new Font("Segoe UI", Font.BOLD, 26); }
    public static Font fontBody() { return new Font("Segoe UI", Font.PLAIN, 13); }
    public static Font fontBodyBold() { return new Font("Segoe UI", Font.BOLD, 13); }
    public static Font fontSmall() { return new Font("Segoe UI", Font.PLAIN, 12); }
    public static Font fontBadge() { return new Font("Segoe UI", Font.BOLD, 11); }
    public static Font fontMono() { return new Font("Consolas", Font.BOLD, 13); }
}
