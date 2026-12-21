package ua.edu.sumdu.hr.db;

import ua.edu.sumdu.hr.model.Employee;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EmployeeDAO {
    private final DatabaseManager dbManager;

    public EmployeeDAO(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public List<Employee> findByDepartmentId(int departmentId) throws SQLException {
        String sql = """
                SELECT e.id, e.first_name, e.last_name, e.position, e.salary, e.hire_date,
                       e.department_id, d.name AS dept_name
                FROM employees e
                JOIN departments d ON e.department_id = d.id
                WHERE e.department_id = ?
                ORDER BY e.last_name, e.first_name
                """;
        List<Employee> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Employee(
                            rs.getInt("id"),
                            rs.getString("first_name"),
                            rs.getString("last_name"),
                            rs.getString("position"),
                            rs.getBigDecimal("salary"),
                            rs.getDate("hire_date").toLocalDate(),
                            rs.getInt("department_id"),
                            rs.getString("dept_name")
                    ));
                }
            }
        }
        return list;
    }

    public void insert(Employee emp) throws SQLException {
        String sql = """
                INSERT INTO employees (first_name, last_name, position, salary, hire_date, department_id)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, emp.getFirstName());
            ps.setString(2, emp.getLastName());
            ps.setString(3, emp.getPosition());
            ps.setBigDecimal(4, emp.getSalary());
            ps.setDate(5, Date.valueOf(emp.getHireDate()));
            ps.setInt(6, emp.getDepartmentId());
            ps.executeUpdate();
        }
    }

    public void update(Employee emp) throws SQLException {
        String sql = """
                UPDATE employees
                SET first_name = ?, last_name = ?, position = ?, salary = ?, hire_date = ?, department_id = ?
                WHERE id = ?
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, emp.getFirstName());
            ps.setString(2, emp.getLastName());
            ps.setString(3, emp.getPosition());
            ps.setBigDecimal(4, emp.getSalary());
            ps.setDate(5, Date.valueOf(emp.getHireDate()));
            ps.setInt(6, emp.getDepartmentId());
            ps.setInt(7, emp.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int employeeId) throws SQLException {
        String sql = "DELETE FROM employees WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, employeeId);
            ps.executeUpdate();
        }
    }
}
