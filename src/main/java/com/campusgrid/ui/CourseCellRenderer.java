package com.campusgrid.ui;

import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;

public class CourseCellRenderer extends DefaultTableCellRenderer {
    private static final Color LECTURE_BG  = new Color(232, 244, 253); // Soft Blue
    private static final Color LAB_BG      = new Color(232, 248, 238); // Soft Green
    private static final Color WORKSHOP_BG = new Color(254, 245, 231); // Soft Amber

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
            boolean isSelected, boolean hasFocus, int row, int column) {
        Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

        if (!isSelected) {
            String courseType = String.valueOf(table.getModel().getValueAt(row, 6));
            c.setBackground(switch (courseType) {
                case "LAB" -> LAB_BG;
                case "WORKSHOP" -> WORKSHOP_BG;
                default -> LECTURE_BG;
            });
            c.setForeground(Color.DARK_GRAY);
        }
        return c;
    }
}