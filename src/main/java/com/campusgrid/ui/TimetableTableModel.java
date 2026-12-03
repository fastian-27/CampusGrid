package com.campusgrid.ui;

import com.campusgrid.dao.BookingDAO;
import com.campusgrid.model.BookingDetail;
import com.campusgrid.model.FilterCriteria;
import com.campusgrid.observer.ScheduleEventManager;
import com.campusgrid.observer.ScheduleObserver;

import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TimetableTableModel extends AbstractTableModel implements ScheduleObserver {
    private static final String[] COLUMNS = {
        "ID", "Day", "Time Slot", "Building", "Room", "Course", "Type", "Instructor", "Cohort"
    };

    private final BookingDAO bookingDAO;
    private FilterCriteria activeFilter = new FilterCriteria();
    private List<BookingDetail> rows = new ArrayList<>();

    public TimetableTableModel(BookingDAO bookingDAO) {
        this.bookingDAO = bookingDAO;
        ScheduleEventManager.getInstance().addObserver(this);
        reloadData();
    }

    public void applyFilter(FilterCriteria filter) {
        this.activeFilter = filter;
        reloadData();
    }

    public void reloadData() {
        try {
            this.rows = bookingDAO.findBookings(activeFilter);
            SwingUtilities.invokeLater(this::fireTableDataChanged);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public BookingDetail getBookingAt(int rowIndex) {
        return rows.get(rowIndex);
    }

    @Override
    public void onScheduleChanged() {
        reloadData();
    }

    @Override
    public int getRowCount() { return rows.size(); }

    @Override
    public int getColumnCount() { return COLUMNS.length; }

    @Override
    public String getColumnName(int column) { return COLUMNS[column]; }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        BookingDetail b = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> b.getBookingId();
            case 1 -> b.getDay();
            case 2 -> b.getStartTime() + " - " + b.getEndTime();
            case 3 -> b.getBuildingName();
            case 4 -> b.getRoomName();
            case 5 -> b.getCourseTitle();
            case 6 -> b.getCourseType();
            case 7 -> b.getInstructorName();
            case 8 -> b.getCohortName() + " (" + b.getStudentCount() + ")";
            default -> "";
        };
    }
}