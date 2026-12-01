package com.campusgrid.ui;

import com.campusgrid.model.User;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;

public class DashboardFactory {
    public static JFrame createDashboard(User user) {
        JFrame frame = new JFrame("CampusGrid — Logged in as " + user.getUsername() + " [" + user.getRole() + "]");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1120, 720);
        frame.setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();

        switch (user.getRole()) {
            case "ADMIN" -> {
                tabs.addTab("Master Timetable & Booking", new TimetablePanel(user, true));
                tabs.addTab("Equipment Approvals", new EquipmentWorkflowPanel(user, true));
            }
            case "FACULTY" -> {
                tabs.addTab("Class Schedule & Booking", new TimetablePanel(user, true));
                tabs.addTab("My Equipment Requests", new EquipmentWorkflowPanel(user, false));
            }
            case "TECHNICIAN" -> {
                tabs.addTab("Approval Dashboard", new EquipmentWorkflowPanel(user, true));
                tabs.addTab("Room & Lab Schedule (Read-Only)", new TimetablePanel(user, false));
            }
            default -> throw new IllegalArgumentException("Unsupported role: " + user.getRole());
        }

        frame.add(tabs);
        return frame;
    }
}