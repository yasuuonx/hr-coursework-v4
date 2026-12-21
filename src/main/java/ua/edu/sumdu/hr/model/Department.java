package ua.edu.sumdu.hr.model;

public class Department {
    private int id;
    private String name;
    private String location;
    private int employeeCount;

    public Department() {}

    public Department(int id, String name, String location, int employeeCount) {
        this.id = id;
        this.name = name;
        this.location = location;
        this.employeeCount = employeeCount;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public int getEmployeeCount() { return employeeCount; }
    public void setEmployeeCount(int employeeCount) { this.employeeCount = employeeCount; }

    @Override
    public String toString() {
        return name + " (ID: " + id + ")";
    }
}
