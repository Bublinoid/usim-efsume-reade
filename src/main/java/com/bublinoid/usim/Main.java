package com.bublinoid.usim;

import com.bublinoid.usim.ui.AppWindow;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AppWindow().setVisible(true));
    }
}