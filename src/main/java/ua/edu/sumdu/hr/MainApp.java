package ua.edu.sumdu.hr;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import ua.edu.sumdu.hr.db.DatabaseManager;
import ua.edu.sumdu.hr.db.DepartmentDAO;
import ua.edu.sumdu.hr.db.EmployeeDAO;
import ua.edu.sumdu.hr.model.Department;
import ua.edu.sumdu.hr.model.Employee;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;

public class MainApp extends Application {

    private DepartmentDAO departmentDAO;
    private EmployeeDAO employeeDAO;

    private final ObservableList<Department> departments = FXCollections.observableArrayList();
    private final ObservableList<Employee> departmentEmployees = FXCollections.observableArrayList();

    private TableView<Department> deptTable;
    private TableView<Employee> empTable;
    private Label selectedDeptLabel;
    private boolean sortDesc = true;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        if (!showLoginDialog()) {
            Platform.exit();
            return;
        }

        primaryStage.setTitle("Управління персоналом і підрозділами (Варіант 4)");
        Scene scene = new Scene(buildMainView(), 1100, 650);
        primaryStage.setScene(scene);
        primaryStage.show();

        refreshDepartments();
    }

    private boolean showLoginDialog() {
        Dialog<DatabaseManager> dialog = new Dialog<>();
        dialog.setTitle("Підключення до PostgreSQL");
        dialog.setHeaderText("Введіть параметри підключення до бази даних");

        ButtonType connectBtn = new ButtonType("Підключитися", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(connectBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField urlField = new TextField("jdbc:postgresql://localhost:5432/company_db");
        urlField.setPrefWidth(300);
        TextField userField = new TextField("postgres");
        PasswordField passField = new PasswordField();

        grid.add(new Label("JDBC URL:"), 0, 0);
        grid.add(urlField, 1, 0);
        grid.add(new Label("Логін:"), 0, 1);
        grid.add(userField, 1, 1);
        grid.add(new Label("Пароль:"), 0, 2);
        grid.add(passField, 1, 2);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == connectBtn) {
                return new DatabaseManager(urlField.getText().trim(), userField.getText().trim(), passField.getText());
            }
            return null;
        });

        while (true) {
            Optional<DatabaseManager> result = dialog.showAndWait();
            if (result.isEmpty()) return false;
            try {
                DatabaseManager manager = result.get();
                manager.testConnection();
                this.departmentDAO = new DepartmentDAO(manager);
                this.employeeDAO = new EmployeeDAO(manager);
                return true;
            } catch (SQLException ex) {
                showError("Помилка підключення до БД", ex.getMessage());
            }
        }
    }

    @SuppressWarnings("unchecked")
    private SplitPane buildMainView() {
        // Ліва панель: Підрозділи
        deptTable = new TableView<>(departments);

        TableColumn<Department, Integer> dIdCol = new TableColumn<>("ID");
        dIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        dIdCol.setPrefWidth(50);

        TableColumn<Department, String> dNameCol = new TableColumn<>("Назва підрозділу");
        dNameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        dNameCol.setPrefWidth(190);

        TableColumn<Department, String> dLocCol = new TableColumn<>("Розташування");
        dLocCol.setCellValueFactory(new PropertyValueFactory<>("location"));
        dLocCol.setPrefWidth(150);

        TableColumn<Department, Integer> dCountCol = new TableColumn<>("Працівників");
        dCountCol.setCellValueFactory(new PropertyValueFactory<>("employeeCount"));
        dCountCol.setPrefWidth(95);

        deptTable.getColumns().addAll(dIdCol, dNameCol, dLocCol, dCountCol);
        deptTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldVal, newVal) -> loadEmployeesForSelectedDept(newVal));

        Button addDeptBtn = new Button("Додати");
        Button editDeptBtn = new Button("Редагувати");
        Button delDeptBtn = new Button("Видалити");
        Button sortDeptBtn = new Button("Сортувати: за спаданням");
        Button refreshBtn = new Button("Оновити");

        addDeptBtn.setOnAction(e -> showDepartmentDialog(null));
        editDeptBtn.setOnAction(e -> {
            Department sel = deptTable.getSelectionModel().getSelectedItem();
            if (sel != null) showDepartmentDialog(sel);
            else showInfo("Виберіть підрозділ для редагування.");
        });
        delDeptBtn.setOnAction(e -> handleDeleteDepartment());
        sortDeptBtn.setOnAction(e -> {
            sortDesc = !sortDesc;
            sortDeptBtn.setText(sortDesc ? "Сортувати: за спаданням" : "Сортувати: за зростанням");
            refreshDepartments();
        });
        refreshBtn.setOnAction(e -> refreshDepartments());

        FlowPane deptButtons = new FlowPane(8, 8, addDeptBtn, editDeptBtn, delDeptBtn, sortDeptBtn, refreshBtn);
        VBox leftBox = new VBox(10, new Label("Список підрозділів із кількістю працівників:"), deptTable, deptButtons);
        leftBox.setPadding(new Insets(10));
        VBox.setVgrow(deptTable, Priority.ALWAYS);

        // Права панель: Працівники вибраного підрозділу
        selectedDeptLabel = new Label("Працівники підрозділу (оберіть підрозділ ліворуч):");
        empTable = new TableView<>(departmentEmployees);

        TableColumn<Employee, Integer> eIdCol = new TableColumn<>("ID");
        eIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        eIdCol.setPrefWidth(45);

        TableColumn<Employee, String> eLastCol = new TableColumn<>("Прізвище");
        eLastCol.setCellValueFactory(new PropertyValueFactory<>("lastName"));

        TableColumn<Employee, String> eFirstCol = new TableColumn<>("Ім'я");
        eFirstCol.setCellValueFactory(new PropertyValueFactory<>("firstName"));

        TableColumn<Employee, String> ePosCol = new TableColumn<>("Посада");
        ePosCol.setCellValueFactory(new PropertyValueFactory<>("position"));
        ePosCol.setPrefWidth(150);

        TableColumn<Employee, BigDecimal> eSalCol = new TableColumn<>("Зарплата (грн)");
        eSalCol.setCellValueFactory(new PropertyValueFactory<>("salary"));

        TableColumn<Employee, LocalDate> eDateCol = new TableColumn<>("Дата прийняття");
        eDateCol.setCellValueFactory(new PropertyValueFactory<>("hireDate"));

        empTable.getColumns().addAll(eIdCol, eLastCol, eFirstCol, ePosCol, eSalCol, eDateCol);

        Button addEmpBtn = new Button("Додати працівника");
        Button editEmpBtn = new Button("Редагувати");
        Button delEmpBtn = new Button("Видалити");

        addEmpBtn.setOnAction(e -> showEmployeeDialog(null));
        editEmpBtn.setOnAction(e -> {
            Employee sel = empTable.getSelectionModel().getSelectedItem();
            if (sel != null) showEmployeeDialog(sel);
            else showInfo("Виберіть працівника для редагування.");
        });
        delEmpBtn.setOnAction(e -> handleDeleteEmployee());

        HBox empButtons = new HBox(8, addEmpBtn, editEmpBtn, delEmpBtn);
        VBox rightBox = new VBox(10, selectedDeptLabel, empTable, empButtons);
        rightBox.setPadding(new Insets(10));
        VBox.setVgrow(empTable, Priority.ALWAYS);

        SplitPane splitPane = new SplitPane(leftBox, rightBox);
        splitPane.setDividerPositions(0.45);
        return splitPane;
    }

    private void refreshDepartments() {
        Department selected = deptTable.getSelectionModel().getSelectedItem();
        Integer selectedId = selected != null ? selected.getId() : null;
        try {
            departments.setAll(departmentDAO.findAllWithEmployeeCount(sortDesc));
            if (selectedId != null) {
                Optional<Department> match = departments.stream()
                        .filter(d -> d.getId() == selectedId)
                        .findFirst();
                if (match.isPresent()) {
                    deptTable.getSelectionModel().select(match.get());
                } else if (!departments.isEmpty()) {
                    deptTable.getSelectionModel().selectFirst();
                }
            } else if (!departments.isEmpty()) {
                deptTable.getSelectionModel().selectFirst();
            }
            loadEmployeesForSelectedDept(deptTable.getSelectionModel().getSelectedItem());
        } catch (SQLException ex) {
            showError("Помилка завантаження підрозділів", ex.getMessage());
        }
    }

    private void loadEmployeesForSelectedDept(Department dept) {
        if (dept == null) {
            selectedDeptLabel.setText("Працівники підрозділу (оберіть підрозділ ліворуч):");
            departmentEmployees.clear();
            return;
        }
        selectedDeptLabel.setText("Працівники підрозділу «" + dept.getName() + "»:");
        try {
            departmentEmployees.setAll(employeeDAO.findByDepartmentId(dept.getId()));
        } catch (SQLException ex) {
            showError("Помилка завантаження працівників", ex.getMessage());
        }
    }

    private void showDepartmentDialog(Department existing) {
        Dialog<Department> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Новий підрозділ" : "Редагування підрозділу");

        ButtonType saveBtn = new ButtonType("Зберегти", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        TextField nameField = new TextField(existing == null ? "" : existing.getName());
        TextField locField = new TextField(existing == null ? "" : (existing.getLocation() == null ? "" : existing.getLocation()));

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(15));
        grid.add(new Label("Назва*:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Розташування:"), 0, 1);
        grid.add(locField, 1, 1);
        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == saveBtn) {
                Department d = existing == null ? new Department() : existing;
                d.setName(nameField.getText().trim());
                d.setLocation(locField.getText().trim());
                return d;
            }
            return null;
        });

        dialog.showAndWait().ifPresent(d -> {
            if (d.getName().isBlank()) {
                showError("Помилка валідації", "Назва підрозділу не може бути порожньою.");
                return;
            }
            try {
                if (existing == null) departmentDAO.insert(d);
                else departmentDAO.update(d);
                refreshDepartments();
            } catch (SQLException ex) {
                showError("Помилка збереження підрозділу", ex.getMessage());
            }
        });
    }

    private void handleDeleteDepartment() {
        Department sel = deptTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showInfo("Оберіть підрозділ для видалення.");
            return;
        }
        if (sel.getEmployeeCount() > 0) {
            showError("Неможливо видалити", "У підрозділі є працівники. Спочатку видаліть або змініть підрозділ у працівників.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Видалити підрозділ «" + sel.getName() + "»?", ButtonType.YES, ButtonType.NO);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    departmentDAO.delete(sel.getId());
                    refreshDepartments();
                } catch (SQLException ex) {
                    showError("Помилка видалення", ex.getMessage());
                }
            }
        });
    }

    private void showEmployeeDialog(Employee existing) {
        if (departments.isEmpty()) {
            showError("Немає підрозділів", "Спочатку створіть хоча б один підрозділ.");
            return;
        }

        Dialog<Employee> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Новий працівник" : "Редагування працівника");
        ButtonType saveBtn = new ButtonType("Зберегти", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        TextField firstField = new TextField(existing == null ? "" : existing.getFirstName());
        TextField lastField = new TextField(existing == null ? "" : existing.getLastName());
        TextField posField = new TextField(existing == null ? "" : existing.getPosition());
        TextField salField = new TextField(existing == null ? "" : existing.getSalary().toPlainString());
        DatePicker datePicker = new DatePicker(existing == null ? LocalDate.now() : existing.getHireDate());
        ComboBox<Department> deptBox = new ComboBox<>(departments);

        if (existing != null) {
            departments.stream().filter(d -> d.getId() == existing.getDepartmentId()).findFirst().ifPresent(deptBox::setValue);
        } else {
            Department current = deptTable.getSelectionModel().getSelectedItem();
            deptBox.setValue(current != null ? current : departments.get(0));
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(15));
        grid.add(new Label("Ім'я*:"), 0, 0);            grid.add(firstField, 1, 0);
        grid.add(new Label("Прізвище*:"), 0, 1);        grid.add(lastField, 1, 1);
        grid.add(new Label("Посада*:"), 0, 2);          grid.add(posField, 1, 2);
        grid.add(new Label("Зарплата*:"), 0, 3);        grid.add(salField, 1, 3);
        grid.add(new Label("Дата прийняття*:"), 0, 4);  grid.add(datePicker, 1, 4);
        grid.add(new Label("Підрозділ*:"), 0, 5);       grid.add(deptBox, 1, 5);
        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn != saveBtn) return null;
            try {
                String fn = firstField.getText().trim();
                String ln = lastField.getText().trim();
                String pos = posField.getText().trim();
                BigDecimal sal = new BigDecimal(salField.getText().trim().replace(',', '.'));
                LocalDate date = datePicker.getValue();
                Department dept = deptBox.getValue();

                if (fn.isBlank() || ln.isBlank() || pos.isBlank() || date == null || dept == null) {
                    throw new IllegalArgumentException("Усі обов'язкові поля мають бути заповнені.");
                }
                if (sal.compareTo(BigDecimal.ZERO) < 0) {
                    throw new IllegalArgumentException("Заробітна плата не може бути від'ємною.");
                }

                Employee e = existing == null ? new Employee() : existing;
                e.setFirstName(fn);
                e.setLastName(ln);
                e.setPosition(pos);
                e.setSalary(sal);
                e.setHireDate(date);
                e.setDepartmentId(dept.getId());
                return e;
            } catch (Exception ex) {
                showError("Помилка валідації", ex.getMessage());
                return null;
            }
        });

        dialog.showAndWait().ifPresent(emp -> {
            try {
                if (existing == null) employeeDAO.insert(emp);
                else employeeDAO.update(emp);
                refreshDepartments();
            } catch (SQLException ex) {
                showError("Помилка збереження працівника", ex.getMessage());
            }
        });
    }

    private void handleDeleteEmployee() {
        Employee sel = empTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showInfo("Оберіть працівника для видалення.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Видалити працівника " + sel.getLastName() + " " + sel.getFirstName() + "?", ButtonType.YES, ButtonType.NO);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    employeeDAO.delete(sel.getId());
                    refreshDepartments();
                } catch (SQLException ex) {
                    showError("Помилка видалення працівника", ex.getMessage());
                }
            }
        });
    }

    private void showError(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Помилка");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void showInfo(String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Інформація");
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
