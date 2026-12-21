package ua.edu.sumdu.hr.db;

import ua.edu.sumdu.hr.model.Department;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DepartmentDAO {
    private final DatabaseManager dbManager;

    public DepartmentDAO(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public List<Department> findAllWithEmployeeCount(boolean sortByCountDesc) throws SQLException {
        String order = sortByCountDesc ? "DESC" : "ASC";
        String sql = """
                SELECT d.id, d.name, d.location, COUNT(e.id) AS emp_count
                FROM departments d
                LEFT JOIN employees e ON d.id = e.department_id
                GROUP BY d.id, d.name, d.location
                ORDER BY emp_count %s, d.name ASC
                """.formatted(order);

        List<Department> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Department(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("location"),
                        rs.getInt("emp_count")
                ));
            }
        }
        return list;
    }

    public void insert(Department dept) throws SQLException {
        String sql = "INSERT INTO departments (name, location) VALUES (?, ?)";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dept.getName());
            ps.setString(2, dept.getLocation());
            ps.executeUpdate();
        }
    }

    public void update(Department dept) throws SQLException {
        String sql = "UPDATE departments SET name = ?, location = ? WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dept.getName());
            ps.setString(2, dept.getLocation());
            ps.setInt(3, dept.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int departmentId) throws SQLException {
        String sql = "DELETE FROM departments WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, departmentId);
            ps.executeUpdate();
        }
    }
}
