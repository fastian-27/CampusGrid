package com.campusgrid.dao;

import com.campusgrid.db.DatabaseManager;
import com.campusgrid.model.EquipmentRequestDetail;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class EquipmentRequestDAO {
    private final Connection conn;
    private final AuditLogDAO auditLogDAO;

    public EquipmentRequestDAO() {
        this.conn = DatabaseManager.getInstance().getConnection();
        this.auditLogDAO = new AuditLogDAO();
    }

    public void submitRequest(int bookingId, int equipmentId, int requestedQty, int requestedByUserId) throws SQLException {
        boolean prevAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            String sql = """
                INSERT INTO equipment_requests (booking_id, equipment_id, requested_qty, status, requested_by)
                VALUES (?, ?, ?, 'PENDING', ?)
            """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, bookingId);
                ps.setInt(2, equipmentId);
                ps.setInt(3, requestedQty);
                ps.setInt(4, requestedByUserId);
                ps.executeUpdate();
            }

            auditLogDAO.logAction(conn, requestedByUserId, "REQUEST_EQUIPMENT",
                String.format("Requested %dx Equipment #%d for Booking #%d", requestedQty, equipmentId, bookingId));

            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(prevAutoCommit);
        }
    }

    /**
     * Atomically validates stock availability for the booking's exact time slot
     * before approving or rejecting a request.
     */
    public void processRequestDecision(int requestId, boolean approve, int reviewerUserId)
            throws BookingConflictException, SQLException {
        boolean prevAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);

        try {
            if (!approve) {
                updateStatusAndAudit(requestId, "REJECTED", reviewerUserId);
                conn.commit();
                return;
            }

            // 1. Fetch request details, total stock, and target booking time window
            String infoSql = """
                SELECT er.equipment_id, er.requested_qty, er.status,
                       e.name AS equip_name, e.quantity AS total_stock,
                       b.day, b.start_time, b.end_time
                FROM equipment_requests er
                JOIN equipment e ON er.equipment_id = e.equipment_id
                JOIN bookings b ON er.booking_id = b.booking_id
                WHERE er.request_id = ?
            """;

            int equipmentId, requestedQty, totalStock;
            String currentStatus, equipName, day, startTime, endTime;

            try (PreparedStatement ps = conn.prepareStatement(infoSql)) {
                ps.setInt(1, requestId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new BookingConflictException("Equipment request #" + requestId + " not found.");
                    }
                    equipmentId = rs.getInt("equipment_id");
                    requestedQty = rs.getInt("requested_qty");
                    currentStatus = rs.getString("status");
                    equipName = rs.getString("equip_name");
                    totalStock = rs.getInt("total_stock");
                    day = rs.getString("day");
                    startTime = rs.getString("start_time");
                    endTime = rs.getString("end_time");
                }
            }

            if (!"PENDING".equals(currentStatus)) {
                throw new BookingConflictException("Request #" + requestId + " has already been processed (" + currentStatus + ").");
            }

            // 2. Sum already-allocated units during overlapping bookings on the same day
            String allocatedSql = """
                SELECT COALESCE(SUM(er.requested_qty), 0)
                FROM equipment_requests er
                JOIN bookings b ON er.booking_id = b.booking_id
                WHERE er.equipment_id = ?
                  AND er.status IN ('APPROVED', 'FULFILLED')
                  AND b.day = ?
                  AND b.start_time < ?
                  AND b.end_time > ?
            """;

            int allocatedDuringSlot = 0;
            try (PreparedStatement ps = conn.prepareStatement(allocatedSql)) {
                ps.setInt(1, equipmentId);
                ps.setString(2, day);
                ps.setString(3, endTime);
                ps.setString(4, startTime);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        allocatedDuringSlot = rs.getInt(1);
                    }
                }
            }

            int remainingStock = totalStock - allocatedDuringSlot;
            if (requestedQty > remainingStock) {
                throw new BookingConflictException(
                    String.format("Insufficient Stock: Only %d unit(s) of '%s' available on %s (%s-%s); %d requested.",
                            remainingStock, equipName, day, startTime, endTime, requestedQty)
                );
            }

            // 3. Approve and log atomically
            updateStatusAndAudit(requestId, "APPROVED", reviewerUserId);
            conn.commit();

        } catch (BookingConflictException | SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(prevAutoCommit);
        }
    }

    private void updateStatusAndAudit(int requestId, String newStatus, int reviewerUserId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE equipment_requests SET status = ? WHERE request_id = ?")) {
            ps.setString(1, newStatus);
            ps.setInt(2, requestId);
            ps.executeUpdate();
        }
        auditLogDAO.logAction(conn, reviewerUserId, "EQUIPMENT_REQUEST_" + newStatus,
                "Request #" + requestId + " marked as " + newStatus);
    }

    public List<EquipmentRequestDetail> getAllRequests() throws SQLException {
        String sql = """
            SELECT er.request_id, er.booking_id, er.equipment_id, e.name AS equip_name,
                   er.requested_qty, er.status, u.username,
                   c.title AS course_title, r.name AS room_name, b.day, b.start_time, b.end_time
            FROM equipment_requests er
            JOIN equipment e ON er.equipment_id = e.equipment_id
            JOIN users u ON er.requested_by = u.user_id
            JOIN bookings b ON er.booking_id = b.booking_id
            JOIN courses c ON b.course_id = c.course_id
            JOIN rooms r ON b.room_id = r.room_id
            ORDER BY CASE er.status WHEN 'PENDING' THEN 1 ELSE 2 END, er.request_id DESC
        """;

        List<EquipmentRequestDetail> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new EquipmentRequestDetail(
                    rs.getInt("request_id"),
                    rs.getInt("booking_id"),
                    rs.getInt("equipment_id"),
                    rs.getString("equip_name"),
                    rs.getInt("requested_qty"),
                    rs.getString("status"),
                    rs.getString("username"),
                    rs.getString("course_title"),
                    rs.getString("room_name"),
                    rs.getString("day"),
                    rs.getString("start_time"),
                    rs.getString("end_time")
                ));
            }
        }
        return list;
    }

    public List<String> getApprovedEquipmentForBooking(int bookingId) throws SQLException {
        String sql = """
            SELECT e.name, er.requested_qty, er.status
            FROM equipment_requests er
            JOIN equipment e ON er.equipment_id = e.equipment_id
            WHERE er.booking_id = ?
        """;
        List<String> items = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(rs.getInt("requested_qty") + "x " + rs.getString("name") + " [" + rs.getString("status") + "]");
                }
            }
        }
        return items;
    }
}