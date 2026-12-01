package com.campusgrid.dao;

import com.campusgrid.db.DatabaseManager;
import com.campusgrid.model.ComboItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class LookupDAO {
    private final Connection conn;

    public LookupDAO() {
        this.conn = DatabaseManager.getInstance().getConnection();
    }

    public List<ComboItem> getBuildings(boolean includeAllOption) throws SQLException {
        return fetchComboItems("SELECT building_id, name FROM buildings ORDER BY name", includeAllOption, "All Buildings");
    }

    public List<ComboItem> getRooms() throws SQLException {
        String sql = """
            SELECT r.room_id, b.name || ' - ' || r.name || ' (' || r.type || ', Cap: ' || r.capacity || ')'
            FROM rooms r JOIN buildings b ON r.building_id = b.building_id
            ORDER BY b.name, r.name
        """;
        return fetchComboItems(sql, false, null);
    }

    public List<ComboItem> getInstructors(boolean includeAllOption) throws SQLException {
        return fetchComboItems("SELECT instructor_id, name FROM instructors ORDER BY name", includeAllOption, "All Instructors");
    }

    public List<ComboItem> getCohorts(boolean includeAllOption) throws SQLException {
        String sql = "SELECT cohort_id, name || ' (' || student_count || ' students)' FROM cohorts ORDER BY name";
        return fetchComboItems(sql, includeAllOption, "All Cohorts");
    }

    public List<ComboItem> getCourses() throws SQLException {
        String sql = "SELECT course_id, title || ' [' || type || ']' FROM courses ORDER BY title";
        return fetchComboItems(sql, false, null);
    }

    public List<ComboItem> getEquipmentItems() throws SQLException {
        String sql = "SELECT equipment_id, name || ' (Total Stock: ' || quantity || ')' FROM equipment ORDER BY name";
        return fetchComboItems(sql, false, null);
    }

    private List<ComboItem> fetchComboItems(String sql, boolean includeAllOption, String allLabel) throws SQLException {
        List<ComboItem> items = new ArrayList<>();
        if (includeAllOption) {
            items.add(new ComboItem(null, allLabel));
        }
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(new ComboItem(rs.getInt(1), rs.getString(2)));
            }
        }
        return items;
    }
}