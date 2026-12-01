package com.campusgrid.ui;

import com.campusgrid.dao.BookingConflictException;
import com.campusgrid.dao.EquipmentRequestDAO;
import com.campusgrid.dao.LookupDAO;
import com.campusgrid.model.ComboItem;
import com.campusgrid.model.EquipmentRequestDetail;
import com.campusgrid.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.List;

public class EquipmentWorkflowPanel extends JPanel {
    private final User currentUser;
    private final EquipmentRequestDAO reqDAO = new EquipmentRequestDAO();
    private final LookupDAO lookupDAO = new LookupDAO();
    private final DefaultTableModel reqTableModel;
    private final JTable reqTable;

    public EquipmentWorkflowPanel(User currentUser, boolean canApprove) {
        this.currentUser = currentUser;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        String[] cols = {"Req ID", "Booking #", "Course", "Room", "Slot", "Equipment", "Qty", "Status", "Requested By"};
        reqTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        reqTable = new JTable(reqTableModel);
        reqTable.setRowHeight(24);

        add(buildRequestForm(), BorderLayout.NORTH);
        add(new JScrollPane(reqTable), BorderLayout.CENTER);

        if (canApprove) {
            add(buildApprovalBar(), BorderLayout.SOUTH);
        }

        refreshRequests();
    }

    private JPanel buildRequestForm() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        panel.setBorder(BorderFactory.createTitledBorder("Request Equipment for an Existing Booking"));
        try {
            JTextField bookingIdField = new JTextField(5);
            JComboBox<ComboItem> equipBox = new JComboBox<>(lookupDAO.getEquipmentItems().toArray(new ComboItem[0]));
            JSpinner qtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 50, 1));
            JButton submitBtn = new JButton("Submit Request");

            submitBtn.addActionListener(e -> {
                try {
                    int bookingId = Integer.parseInt(bookingIdField.getText().trim());
                    ComboItem equip = (ComboItem) equipBox.getSelectedItem();
                    int qty = (Integer) qtySpinner.getValue();
                    reqDAO.submitRequest(bookingId, equip.getId(), qty, currentUser.getUserId());
                    refreshRequests();
                    JOptionPane.showMessageDialog(this, "Equipment request submitted.");
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Enter a valid numeric Booking ID.");
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
                }
            });

            panel.add(new JLabel("Booking ID:")); panel.add(bookingIdField);
            panel.add(new JLabel("Item:"));       panel.add(equipBox);
            panel.add(new JLabel("Qty:"));        panel.add(qtySpinner);
            panel.add(submitBtn);
        } catch (SQLException e) {
            panel.add(new JLabel("Error: " + e.getMessage()));
        }
        return panel;
    }

    private JPanel buildApprovalBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton approveBtn = new JButton("Approve Selected");
        JButton rejectBtn = new JButton("Reject Selected");
        JButton refreshBtn = new JButton("Refresh");

        approveBtn.addActionListener(e -> handleDecision(true));
        rejectBtn.addActionListener(e -> handleDecision(false));
        refreshBtn.addActionListener(e -> refreshRequests());

        bar.add(refreshBtn);
        bar.add(rejectBtn);
        bar.add(approveBtn);
        return bar;
    }

    private void handleDecision(boolean approve) {
        int row = reqTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Select a request row first.");
            return;
        }
        int requestId = (Integer) reqTableModel.getValueAt(row, 0);
        try {
            reqDAO.processRequestDecision(requestId, approve, currentUser.getUserId());
            refreshRequests();
            JOptionPane.showMessageDialog(this, "Request #" + requestId + (approve ? " Approved." : " Rejected."));
        } catch (BookingConflictException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Stock Validation Failed", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database Error: " + ex.getMessage());
        }
    }

    public final void refreshRequests() {
        reqTableModel.setRowCount(0);
        try {
            List<EquipmentRequestDetail> list = reqDAO.getAllRequests();
            for (EquipmentRequestDetail r : list) {
                reqTableModel.addRow(new Object[]{
                    r.getRequestId(), r.getBookingId(), r.getCourseTitle(), r.getRoomName(),
                    r.getDay() + " " + r.getStartTime() + "-" + r.getEndTime(),
                    r.getEquipmentName(), r.getRequestedQty(), r.getStatus(), r.getRequestedByUsername()
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}