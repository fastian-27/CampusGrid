package com.campusgrid.dao;

import com.campusgrid.db.DatabaseManager;
import com.campusgrid.model.Booking;
import com.campusgrid.model.BookingDetail;
import com.campusgrid.model.FilterCriteria;
import com.campusgrid.observer.ScheduleEventManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class BookingDAO {
    private final Connection conn;
    private final AuditLogDAO auditLogDAO;

    public BookingDAO() {
        this.conn = DatabaseManager.getInstance().getConnection();
        this.auditLogDAO = new AuditLogDAO();
    }

    /**
     * Atomically validates capacity, smartboard fixtures, and Room/Instructor/Cohort overlaps
     * before inserting the booking and logging the audit record.
     */
    public int createBooking(Booking booking, int actorUserId) throws BookingConflictException, SQLException {
        if (booking.getStartTime().compareTo(booking.getEndTime()) >= 0) {
            throw new BookingConflictException("Start time must be earlier than end time.");
        }

        boolean previousAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);

        try {
            // 1. Validate Room Capacity & Smartboard Feature
            validateRoomSuitability(booking);

            // 2. Tri-Factor Collision Checking (start_time < newEnd AND end_time > newStart)
            checkCollision(
                "SELECT COUNT(*) FROM bookings WHERE room_id = ? AND day = ? AND start_time < ? AND end_time > ?",
                booking.getRoomId(), booking.getDay(), booking.getEndTime(), booking.getStartTime(),
                "Room Collision: Selected room is already booked during this time slot."
            );

            checkCollision(
                "SELECT COUNT(*) FROM bookings WHERE instructor_id = ? AND day = ? AND start_time < ? AND end_time > ?",
                booking.getInstructorId(), booking.getDay(), booking.getEndTime(), booking.getStartTime(),
                "Instructor Collision: Assigned professor is teaching another class during this time slot."
            );

            checkCollision(
                "SELECT COUNT(*) FROM bookings WHERE cohort_id = ? AND day = ? AND start_time < ? AND end_time > ?",
                booking.getCohortId(), booking.getDay(), booking.getEndTime(), booking.getStartTime(),
                "Cohort Collision: Student group already has a scheduled session during this time slot."
            );

            // 3. Insert Booking
            String insertSql = """
                INSERT INTO bookings (room_id, instructor_id, cohort_id, course_id, day, start_time, end_time)
                VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
            int generatedId;
            try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, booking.getRoomId());
                ps.setInt(2, booking.getInstructorId());
                ps.setInt(3, booking.getCohortId());
                ps.setInt(4, booking.getCourseId());
                ps.setString(5, booking.getDay());
                ps.setString(6, booking.getStartTime());
                ps.setString(7, booking.getEndTime());
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        generatedId = keys.getInt(1);
                        booking.setBookingId(generatedId);
                    } else {
                        throw new SQLException("Creating booking failed, no ID obtained.");
                    }
                }
            }

            // 4. Write Audit Trail inside the same transaction
            auditLogDAO.logAction(
                conn,
                actorUserId,
                "CREATE_BOOKING",
                String.format("Booking #%d created for Room ID %d on %s (%s-%s)",
                        generatedId, booking.getRoomId(), booking.getDay(), booking.getStartTime(), booking.getEndTime())
            );

            conn.commit();

            // 5. Notify UI Observers after successful commit
            ScheduleEventManager.getInstance().notifyScheduleChanged();
            return generatedId;

        } catch (BookingConflictException | SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(previousAutoCommit);
        }
    }

    private void validateRoomSuitability(Booking booking) throws SQLException, BookingConflictException {
        String roomSql = "SELECT capacity, has_smartboard, name FROM rooms WHERE room_id = ?";
        int roomCapacity;
        boolean hasSmartboard;
        String roomName;

        try (PreparedStatement ps = conn.prepareStatement(roomSql)) {
            ps.setInt(1, booking.getRoomId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new BookingConflictException("Selected room does not exist.");
                }
                roomCapacity = rs.getInt("capacity");
                hasSmartboard = rs.getInt("has_smartboard") == 1;
                roomName = rs.getString("name");
            }
        }

        if (booking.isRequiresSmartboard() && !hasSmartboard) {
            throw new BookingConflictException("Feature Mismatch: Room " + roomName + " does not have a smartboard.");
        }

        String cohortSql = "SELECT student_count, name FROM cohorts WHERE cohort_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(cohortSql)) {
            ps.setInt(1, booking.getCohortId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new BookingConflictException("Selected student cohort does not exist.");
                }
                int studentCount = rs.getInt("student_count");
                String cohortName = rs.getString("name");
                if (studentCount > roomCapacity) {
                    throw new BookingConflictException(
                        String.format("Capacity Exceeded: %s (%d students) exceeds %s capacity (%d seats).",
                                cohortName, studentCount, roomName, roomCapacity)
                    );
                }
            }
        }
    }

    private void checkCollision(String sql, int entityId, String day, String newEnd, String newStart, String errorMsg)
            throws SQLException, BookingConflictException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, entityId);
            ps.setString(2, day);
            ps.setString(3, newEnd);
            ps.setString(4, newStart);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    throw new BookingConflictException(errorMsg);
                }
            }
        }
    }

    public void deleteBooking(int bookingId, int actorUserId) throws SQLException {
        boolean previousAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM bookings WHERE booking_id = ?")) {
                ps.setInt(1, bookingId);
                ps.executeUpdate();
            }
            auditLogDAO.logAction(conn, actorUserId, "DELETE_BOOKING", "Deleted Booking #" + bookingId);
            conn.commit();
            ScheduleEventManager.getInstance().notifyScheduleChanged();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(previousAutoCommit);
        }
    }

    /**
     * Dynamically builds a parameterized query based on active JComboBox filters.
     */
    public List<BookingDetail> findBookings(FilterCriteria filter) throws SQLException {
        StringBuilder sql = new StringBuilder("""
            SELECT b.booking_id, bld.name AS building_name, r.name AS room_name, r.type AS room_type,
                   c.title AS course_title, c.type AS course_type, c.department,
                   i.name AS instructor_name, coh.name AS cohort_name, coh.student_count,
                   b.day, b.start_time, b.end_time
            FROM bookings b
            JOIN rooms r ON b.room_id = r.room_id
            JOIN buildings bld ON r.building_id = bld.building_id
            JOIN courses c ON b.course_id = c.course_id
            JOIN instructors i ON b.instructor_id = i.instructor_id
            JOIN cohorts coh ON b.cohort_id = coh.cohort_id
            WHERE 1=1
        """);

        List<Object> params = new ArrayList<>();

        if (filter != null) {
            if (filter.getBuildingId() != null) {
                sql.append(" AND bld.building_id = ?");
                params.add(filter.getBuildingId());
            }
            if (filter.getRoomType() != null && !filter.getRoomType().isBlank()) {
                sql.append(" AND r.type = ?");
                params.add(filter.getRoomType());
            }
            if (filter.getInstructorId() != null) {
                sql.append(" AND b.instructor_id = ?");
                params.add(filter.getInstructorId());
            }
            if (filter.getCohortId() != null) {
                sql.append(" AND b.cohort_id = ?");
                params.add(filter.getCohortId());
            }
            if (filter.getDay() != null && !filter.getDay().isBlank()) {
                sql.append(" AND b.day = ?");
                params.add(filter.getDay());
            }
        }

        sql.append("""
            ORDER BY CASE b.day
                WHEN 'MON' THEN 1 WHEN 'TUE' THEN 2 WHEN 'WED' THEN 3
                WHEN 'THU' THEN 4 WHEN 'FRI' THEN 5 WHEN 'SAT' THEN 6
            END, b.start_time ASC, r.name ASC
        """);

        List<BookingDetail> results = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int idx = 0; idx < params.size(); idx++) {
                ps.setObject(idx + 1, params.get(idx));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(new BookingDetail(
                        rs.getInt("booking_id"),
                        rs.getString("building_name"),
                        rs.getString("room_name"),
                        rs.getString("room_type"),
                        rs.getString("course_title"),
                        rs.getString("course_type"),
                        rs.getString("department"),
                        rs.getString("instructor_name"),
                        rs.getString("cohort_name"),
                        rs.getInt("student_count"),
                        rs.getString("day"),
                        rs.getString("start_time"),
                        rs.getString("end_time")
                    ));
                }
            }
        }
        return results;
    }
}