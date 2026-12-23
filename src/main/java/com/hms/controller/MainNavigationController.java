package com.hms.controller;

import com.hms.config.ThemeManager;
import com.hms.service.AuthService;
import com.hms.view.shell.MainFrame;

import javax.swing.JOptionPane;

public class MainNavigationController {
    private final MainFrame mainFrame;
    private final AuthService authService;
    private final Runnable onLogoutComplete;

    public MainNavigationController(MainFrame mainFrame, AuthService authService, Runnable onLogoutComplete) {
        this.mainFrame = mainFrame;
        this.authService = authService;
        this.onLogoutComplete = onLogoutComplete;
        wireEvents();
    }

    private void wireEvents() {
        mainFrame.setOnThemeToggle(() -> {
            ThemeManager.toggleTheme();
            authService.saveThemePreference(ThemeManager.isDarkMode());
            mainFrame.applyDynamicThemeColors();
        });

        mainFrame.setOnLogout(() -> {
            int confirm = JOptionPane.showConfirmDialog(mainFrame,
                    "Are you sure you want to sign out of SmartHMS?",
                    "Confirm Sign Out", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                authService.logout();
                mainFrame.dispose();
                if (onLogoutComplete != null) onLogoutComplete.run();
            }
        });
    }
}
