package com.hms.view.shell;

public interface RefreshableView {
    void refreshData();

    default void onThemeChanged() {}
}
