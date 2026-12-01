package com.campusgrid;

import com.campusgrid.db.DatabaseManager;
import com.campusgrid.ui.LoginFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class MainApp {
    public static void main(String[] args) {
        // Initialize SQLite connection, schema, and seed data before launching UI
        DatabaseManager.getInstance();

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            new LoginFrame().setVisible(true);
        });
    }
}