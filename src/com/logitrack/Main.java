package com.logitrack;

import com.logitrack.ui.MainDashboard;

import javax.swing.SwingUtilities;

/**
 * Application entry point for LogiTrack.
 * Launches the Swing Desktop Dashboard.
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainDashboard dashboard = new MainDashboard();
            dashboard.setVisible(true);
        });
    }
}
