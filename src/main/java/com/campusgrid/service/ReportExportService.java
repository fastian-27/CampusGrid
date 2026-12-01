package com.campusgrid.service;

import com.campusgrid.dao.BookingDAO;
import com.campusgrid.db.DatabaseManager;
import com.campusgrid.model.BookingDetail;
import com.campusgrid.model.FilterCriteria;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ReportExportService {
    private final BookingDAO bookingDAO = new BookingDAO();
    private final Connection conn = DatabaseManager.getInstance().getConnection();

    /**
     * 1. Exports the active filtered timetable to a standard CSV file.
     */
    public void exportScheduleToCsv(FilterCriteria filter, File targetFile) throws SQLException, IOException {
        List<BookingDetail> bookings = bookingDAO.findBookings(filter);

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(targetFile))) {
            writer.write("Booking ID,Day,Start Time,End Time,Building,Room,Room Type,Course,Course Type,Department,Instructor,Cohort,Enrolled Students\n");

            for (BookingDetail b : bookings) {
                writer.write(String.join(",",
                    String.valueOf(b.getBookingId()),
                    escapeCsv(b.getDay()),
                    escapeCsv(b.getStartTime()),
                    escapeCsv(b.getEndTime()),
                    escapeCsv(b.getBuildingName()),
                    escapeCsv(b.getRoomName()),
                    escapeCsv(b.getRoomType()),
                    escapeCsv(b.getCourseTitle()),
                    escapeCsv(b.getCourseType()),
                    escapeCsv(b.getDepartment()),
                    escapeCsv(b.getInstructorName()),
                    escapeCsv(b.getCohortName()),
                    String.valueOf(b.getStudentCount())
                ));
                writer.newLine();
            }
        }
    }

    /**
     * 2. Query-driven JOIN + GROUP BY Room Utilization report exported to CSV.
     */
    public void exportRoomUtilizationCsv(File targetFile) throws SQLException, IOException {
        String sql = """
            SELECT bld.name AS building_name,
                   r.name AS room_name,
                   r.type AS room_type,
                   r.capacity,
                   COUNT(b.booking_id) AS total_sessions,
                   COALESCE(ROUND(SUM(
                       (CAST(substr(b.end_time, 1, 2) AS REAL) + CAST(substr(b.end_time, 4, 2) AS REAL) / 60.0) -
                       (CAST(substr(b.start_time, 1, 2) AS REAL) + CAST(substr(b.start_time, 4, 2) AS REAL) / 60.0)
                   ), 2), 0.0) AS total_hours_booked
            FROM rooms r
            JOIN buildings bld ON r.building_id = bld.building_id
            LEFT JOIN bookings b ON r.room_id = b.room_id
            GROUP BY r.room_id, bld.name, r.name, r.type, r.capacity
            ORDER BY total_hours_booked DESC, bld.name ASC, r.name ASC
        """;

        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery();
             BufferedWriter writer = new BufferedWriter(new FileWriter(targetFile))) {

            writer.write("Building,Room,Type,Capacity,Total Weekly Sessions,Total Booked Hours\n");
            while (rs.next()) {
                writer.write(String.join(",",
                    escapeCsv(rs.getString("building_name")),
                    escapeCsv(rs.getString("room_name")),
                    escapeCsv(rs.getString("room_type")),
                    String.valueOf(rs.getInt("capacity")),
                    String.valueOf(rs.getInt("total_sessions")),
                    String.valueOf(rs.getDouble("total_hours_booked"))
                ));
                writer.newLine();
            }
        }
    }

    /**
     * 3. Generates a printable Landscape PDF timetable for notice boards or room doors.
     */
    public void exportScheduleToPdf(FilterCriteria filter, File targetFile) throws Exception {
        List<BookingDetail> bookings = bookingDAO.findBookings(filter);

        Document document = new Document(PageSize.A4.rotate(), 28, 28, 32, 28);
        PdfWriter.getInstance(document, new FileOutputStream(targetFile));
        document.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(25, 45, 75));
        Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.GRAY);
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
        Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Color.DARK_GRAY);

        Paragraph title = new Paragraph("CampusGrid — Official Academic Timetable", titleFont);
        title.setSpacingAfter(4);
        document.add(title);

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        Paragraph meta = new Paragraph("Generated on: " + timestamp + "   |   Total Scheduled Sessions: " + bookings.size(), subFont);
        meta.setSpacingAfter(14);
        document.add(meta);

        PdfPTable table = new PdfPTable(new float[]{1.0f, 1.8f, 2.2f, 2.8f, 1.3f, 2.2f, 1.8f});
        table.setWidthPercentage(100);

        String[] headers = {"Day", "Time Slot", "Building / Room", "Course Title", "Type", "Instructor", "Cohort"};
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
            cell.setBackgroundColor(new Color(34, 64, 108));
            cell.setPadding(6);
            cell.setHorizontalAlignment(Element.ALIGN_LEFT);
            table.addCell(cell);
        }

        boolean alternate = false;
        for (BookingDetail b : bookings) {
            Color rowBg = alternate ? new Color(245, 248, 252) : Color.WHITE;
            alternate = !alternate;

            addStyledCell(table, b.getDay(), cellFont, rowBg);
            addStyledCell(table, b.getStartTime() + " - " + b.getEndTime(), cellFont, rowBg);
            addStyledCell(table, b.getBuildingName() + " (" + b.getRoomName() + ")", cellFont, rowBg);
            addStyledCell(table, b.getCourseTitle(), cellFont, rowBg);
            addStyledCell(table, b.getCourseType(), cellFont, rowBg);
            addStyledCell(table, b.getInstructorName(), cellFont, rowBg);
            addStyledCell(table, b.getCohortName() + " [" + b.getStudentCount() + "]", cellFont, rowBg);
        }

        document.add(table);
        document.close();
    }

    private void addStyledCell(PdfPTable table, String text, Font font, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "", font));
        cell.setBackgroundColor(bg);
        cell.setPadding(5);
        cell.setBorderColor(new Color(215, 222, 230));
        table.addCell(cell);
    }

    private String escapeCsv(String val) {
        if (val == null) return "";
        if (val.contains(",") || val.contains("\"") || val.contains("\n")) {
            return "\"" + val.replace("\"", "\"\"") + "\"";
        }
        return val;
    }
}