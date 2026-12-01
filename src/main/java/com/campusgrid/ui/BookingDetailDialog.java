package com.campusgrid.ui;

import com.campusgrid.dao.EquipmentRequestDAO;
import com.campusgrid.model.BookingDetail;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;

public class BookingDetailDialog extends JDialog {
    public BookingDetailDialog(Frame owner, BookingDetail detail, EquipmentRequestDAO reqDAO) {
        super(owner, "Session Metadata — Booking #" + detail.getBookingId(), true);
        setSize(420, 340);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(10, 10));

        JPanel infoPanel = new JPanel(new GridLayout(0, 2, 8, 8));
        infoPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 6, 12));

        infoPanel.add(new JLabel("Course:"));
        infoPanel.add(new JLabel(detail.getCourseTitle() + " (" + detail.getCourseType() + ")"));
        infoPanel.add(new JLabel("Department:"));
        infoPanel.add(new JLabel(detail.getDepartment()));
        infoPanel.add(new JLabel("Instructor:"));
        infoPanel.add(new JLabel(detail.getInstructorName()));
        infoPanel.add(new JLabel("Location:"));
        infoPanel.add(new JLabel(detail.getBuildingName() + " — " + detail.getRoomName()));
        infoPanel.add(new JLabel("Time Slot:"));
        infoPanel.add(new JLabel(detail.getDay() + " | " + detail.getStartTime() + " - " + detail.getEndTime()));
        infoPanel.add(new JLabel("Cohort Size:"));
        infoPanel.add(new JLabel(detail.getCohortName() + " (" + detail.getStudentCount() + " students)"));

        JTextArea equipArea = new JTextArea(4, 30);
        equipArea.setEditable(false);
        equipArea.setBorder(BorderFactory.createTitledBorder("Attached Equipment Requests"));
        try {
            List<String> items = reqDAO.getApprovedEquipmentForBooking(detail.getBookingId());
            equipArea.setText(items.isEmpty() ? "No equipment attached to this session." : String.join("\n", items));
        } catch (SQLException e) {
            equipArea.setText("Error loading equipment: " + e.getMessage());
        }

        JButton closeBtn = new JButton("Close");
        closeBtn.addActionListener(e -> dispose());

        add(infoPanel, BorderLayout.NORTH);
        add(new JScrollPane(equipArea), BorderLayout.CENTER);
        add(closeBtn, BorderLayout.SOUTH);
    }
}