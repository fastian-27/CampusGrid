package com.campusgrid.ui;

import com.campusgrid.dao.BookingConflictException;
import com.campusgrid.dao.BookingDAO;
import com.campusgrid.dao.EquipmentRequestDAO;
import com.campusgrid.dao.LookupDAO;
import com.campusgrid.model.Booking;
import com.campusgrid.model.BookingDetail;
import com.campusgrid.model.ComboItem;
import com.campusgrid.model.FilterCriteria;
import com.campusgrid.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;

public class TimetablePanel extends JPanel {
    private final User currentUser;
    private final BookingDAO bookingDAO = new BookingDAO();
    private final LookupDAO lookupDAO = new LookupDAO();
    private final EquipmentRequestDAO reqDAO = new EquipmentRequestDAO();
    private final TimetableTableModel tableModel;
    private final com.campusgrid.service.ReportExportService exportService = new com.campusgrid.service.ReportExportService();
    private FilterCriteria currentFilter = new FilterCriteria();

    public TimetablePanel(User currentUser, boolean canCreateBookings) {
        this.currentUser = currentUser;
        this.tableModel = new TimetableTableModel(bookingDAO);
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(buildFilterBar(), BorderLayout.NORTH);
        add(buildGridPane(), BorderLayout.CENTER);

        if (canCreateBookings) {
            add(buildBookingCreatorPanel(), BorderLayout.SOUTH);
        }
    }
   @FunctionalInterface
    private interface ExportTask {
        void execute(java.io.File target) throws Exception;
    }
     private void chooseAndExport(String defaultFileName, ExportTask task) {
        javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
        chooser.setSelectedFile(new java.io.File(defaultFileName));
        if (chooser.showSaveDialog(this) == javax.swing.JFileChooser.APPROVE_OPTION) {
            try {
                task.execute(chooser.getSelectedFile());
                JOptionPane.showMessageDialog(this, "Exported successfully to:\n" + chooser.getSelectedFile().getAbsolutePath());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(), "Export Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private JPanel buildFilterBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBorder(BorderFactory.createTitledBorder("Live Schedule Filters"));

        try {
            JComboBox<ComboItem> buildingBox = new JComboBox<>(lookupDAO.getBuildings(true).toArray(new ComboItem[0]));
            JComboBox<String> roomTypeBox = new JComboBox<>(new String[]{"All Types", "LECTURE_HALL", "LAB", "SEMINAR"});
            JComboBox<ComboItem> instructorBox = new JComboBox<>(lookupDAO.getInstructors(true).toArray(new ComboItem[0]));
            JComboBox<ComboItem> cohortBox = new JComboBox<>(lookupDAO.getCohorts(true).toArray(new ComboItem[0]));
            JComboBox<String> dayBox = new JComboBox<>(new String[]{"All Days", "MON", "TUE", "WED", "THU", "FRI", "SAT"});

            Runnable applyFilters = () -> {
                FilterCriteria fc = new FilterCriteria();
                ComboItem bItem = (ComboItem) buildingBox.getSelectedItem();
                if (bItem != null) fc.setBuildingId(bItem.getId());

                String rType = (String) roomTypeBox.getSelectedItem();
                if (rType != null && !rType.startsWith("All")) fc.setRoomType(rType);

                ComboItem iItem = (ComboItem) instructorBox.getSelectedItem();
                if (iItem != null) fc.setInstructorId(iItem.getId());

                ComboItem cItem = (ComboItem) cohortBox.getSelectedItem();
                if (cItem != null) fc.setCohortId(cItem.getId());

                String day = (String) dayBox.getSelectedItem();
                if (day != null && !day.startsWith("All")) fc.setDay(day);
                currentFilter = fc;
                tableModel.applyFilter(fc);
            };

            buildingBox.addActionListener(e -> applyFilters.run());
            roomTypeBox.addActionListener(e -> applyFilters.run());
            instructorBox.addActionListener(e -> applyFilters.run());
            cohortBox.addActionListener(e -> applyFilters.run());
            dayBox.addActionListener(e -> applyFilters.run());

            bar.add(new JLabel("Building:"));   bar.add(buildingBox);
            bar.add(new JLabel("Type:"));       bar.add(roomTypeBox);
            bar.add(new JLabel("Instructor:")); bar.add(instructorBox);
            bar.add(new JLabel("Cohort:"));     bar.add(cohortBox);
            bar.add(new JLabel("Day:"));        bar.add(dayBox);
            JButton exportCsvBtn = new JButton("Export CSV");
            JButton utilCsvBtn   = new JButton("Utilization Report");
            JButton exportPdfBtn = new JButton("Export PDF");

            exportCsvBtn.addActionListener(e -> chooseAndExport("schedule.csv", file ->
                    exportService.exportScheduleToCsv(currentFilter, file)));
            utilCsvBtn.addActionListener(e -> chooseAndExport("room_utilization.csv", file ->
                    exportService.exportRoomUtilizationCsv(file)));
            exportPdfBtn.addActionListener(e -> chooseAndExport("timetable.pdf", file ->
                    exportService.exportScheduleToPdf(currentFilter, file)));

            bar.add(exportCsvBtn);
            bar.add(utilCsvBtn);
            bar.add(exportPdfBtn);
        } catch (SQLException e) {
            bar.add(new JLabel("Filter load error: " + e.getMessage()));
        }
        return bar;
    }

    private JScrollPane buildGridPane() {
        JTable table = new JTable(tableModel);
        table.setRowHeight(26);
        table.setDefaultRenderer(Object.class, new CourseCellRenderer());

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() != -1) {
                    int modelRow = table.convertRowIndexToModel(table.getSelectedRow());
                    BookingDetail detail = tableModel.getBookingAt(modelRow);
                    Frame owner = (Frame) SwingUtilities.getWindowAncestor(TimetablePanel.this);
                    new BookingDetailDialog(owner, detail, reqDAO).setVisible(true);
                }
            }
        });

        return new JScrollPane(table);
    }

    private JPanel buildBookingCreatorPanel() {
        JPanel form = new JPanel(new GridLayout(2, 5, 8, 6));
        form.setBorder(BorderFactory.createTitledBorder("Schedule New Class Slot (Tri-Factor Conflict Checked)"));

        try {
            JComboBox<ComboItem> roomBox = new JComboBox<>(lookupDAO.getRooms().toArray(new ComboItem[0]));
            JComboBox<ComboItem> courseBox = new JComboBox<>(lookupDAO.getCourses().toArray(new ComboItem[0]));
            JComboBox<ComboItem> instBox = new JComboBox<>(lookupDAO.getInstructors(false).toArray(new ComboItem[0]));
            JComboBox<ComboItem> cohortBox = new JComboBox<>(lookupDAO.getCohorts(false).toArray(new ComboItem[0]));
            JComboBox<String> dayBox = new JComboBox<>(new String[]{"MON", "TUE", "WED", "THU", "FRI", "SAT"});

            JTextField startField = new JTextField("09:00");
            JTextField endField = new JTextField("10:30");
            JCheckBox smartboardCheck = new JCheckBox("Requires Smartboard");
            JButton bookBtn = new JButton("Book Slot");

            bookBtn.addActionListener(e -> {
                try {
                    ComboItem room = (ComboItem) roomBox.getSelectedItem();
                    ComboItem course = (ComboItem) courseBox.getSelectedItem();
                    ComboItem inst = (ComboItem) instBox.getSelectedItem();
                    ComboItem cohort = (ComboItem) cohortBox.getSelectedItem();

                    Booking b = new Booking(
                        room.getId(), inst.getId(), cohort.getId(), course.getId(),
                        (String) dayBox.getSelectedItem(),
                        startField.getText().trim(), endField.getText().trim(),
                        smartboardCheck.isSelected()
                    );

                    int id = bookingDAO.createBooking(b, currentUser.getUserId());
                    JOptionPane.showMessageDialog(this, "Booking #" + id + " confirmed!", "Success", JOptionPane.INFORMATION_MESSAGE);
                } catch (BookingConflictException ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Scheduling Conflict", JOptionPane.WARNING_MESSAGE);
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Database Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            });

            form.add(roomBox);
            form.add(courseBox);
            form.add(instBox);
            form.add(cohortBox);
            form.add(dayBox);
            form.add(startField);
            form.add(endField);
            form.add(smartboardCheck);
            form.add(new JLabel("Format: HH:mm (24h)"));
            form.add(bookBtn);
        } catch (SQLException e) {
            form.add(new JLabel("Error initializing booking form: " + e.getMessage()));
        }
        return form;
    }
    // see if this code fits here or not..
   /* JButton exportCsvBtn = new JButton("Export CSV");
    JButton utilCsvBtn   = new JButton("Utilization Report");
    JButton exportPdfBtn = new JButton("Export PDF");
exportCsvBtn.addActionListener(e -> chooseAndExport("schedule.csv", file ->
            exportService.exportScheduleToCsv(currentFilter, file)));
utilCsvBtn.addActionListener(e -> chooseAndExport("room_utilization.csv", file ->
            exportService.exportRoomUtilizationCsv(file)));
exportPdfBtn.addActionListener(e -> chooseAndExport("timetable.pdf", file ->
            exportService.exportScheduleToPdf(currentFilter, file)));
bar.add(exportCsvBtn);
bar.add(utilCsvBtn);
bar.add(exportPdfBtn);*/
}