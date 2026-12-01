package com.campusgrid.ui;

import com.campusgrid.dao.AuthDAO;
import com.campusgrid.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.Optional;

public class LoginFrame extends JFrame {
    private final AuthDAO authDAO = new AuthDAO();

    public LoginFrame() {
        setTitle("CampusGrid Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(360, 200);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridLayout(3, 2, 8, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JTextField userField = new JTextField("admin");
        JPasswordField passField = new JPasswordField("admin123");
        JButton loginBtn = new JButton("Sign In");

        loginBtn.addActionListener(e -> {
            try {
                Optional<User> user = authDAO.authenticate(
                    userField.getText(),
                    new String(passField.getPassword())
                );
                if (user.isPresent()) {
                    dispose();
                    DashboardFactory.createDashboard(user.get()).setVisible(true);
                } else {
                    JOptionPane.showMessageDialog(this, "Invalid username or password.", "Auth Failed", JOptionPane.ERROR_MESSAGE);
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database Error: " + ex.getMessage());
            }
        });

        panel.add(new JLabel("Username:")); panel.add(userField);
        panel.add(new JLabel("Password:")); panel.add(passField);
        panel.add(new JLabel(""));          panel.add(loginBtn);

        add(panel);
    }
}