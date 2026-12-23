package com.hms.controller;

import com.hms.config.ThemeManager;
import com.hms.model.User;
import com.hms.service.AuthService;
import com.hms.util.AsyncTask;
import com.hms.view.auth.LoginView;

import java.util.function.Consumer;

public class AuthController {
    private final AuthService authService;
    private final LoginView loginView;
    private final Consumer<User> onAuthenticated;

    public AuthController(AuthService authService, LoginView loginView, Consumer<User> onAuthenticated) {
        this.authService = authService;
        this.loginView = loginView;
        this.onAuthenticated = onAuthenticated;
        this.loginView.setOnLoginSubmit(this::handleLogin);
    }

    public void showLogin() {
        loginView.setVisible(true);
    }

    private void handleLogin(String username, String password) {
        loginView.setBusy(true);
        AsyncTask.run(
                () -> authService.login(username, password),
                user -> {
                    loginView.setBusy(false);
                    boolean wantsDark = "DARK".equalsIgnoreCase(user.getThemePreference());
                    if (wantsDark != ThemeManager.isDarkMode()) {
                        ThemeManager.applyTheme(wantsDark, true);
                    }
                    loginView.dispose();
                    if (onAuthenticated != null) {
                        onAuthenticated.accept(user);
                    }
                },
                err -> {
                    loginView.setBusy(false);
                    loginView.showError(err.getMessage());
                }
        );
    }
}
