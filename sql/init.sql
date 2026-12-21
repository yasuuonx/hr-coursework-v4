CREATE TABLE IF NOT EXISTS departments (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    location VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS employees (
    id SERIAL PRIMARY KEY,
    first_name VARCHAR(50) NOT NULL,
    last_name VARCHAR(50) NOT NULL,
    position VARCHAR(100) NOT NULL,
    salary NUMERIC(12, 2) NOT NULL CHECK (salary >= 0),
    hire_date DATE NOT NULL DEFAULT CURRENT_DATE,
    department_id INTEGER NOT NULL REFERENCES departments(id) ON DELETE RESTRICT
);

INSERT INTO departments (name, location) VALUES
    ('Відділ розробки', 'Корпус А, пов. 3'),
    ('Відділ тестування', 'Корпус А, пов. 2'),
    ('Відділ кадрів', 'Корпус Б, пов. 1')
ON CONFLICT (name) DO NOTHING;

INSERT INTO employees (first_name, last_name, position, salary, hire_date, department_id) VALUES
    ('Олександр', 'Коваленко', 'Senior Java Developer', 65000.00, '2022-03-15', 1),
    ('Марія', 'Шевченко', 'Middle Java Developer', 48000.00, '2023-06-01', 1),
    ('Дмитро', 'Бондаренко', 'Junior Developer', 28000.00, '2025-01-10', 1),
    ('Анна', 'Ткаченко', 'QA Lead', 45000.00, '2021-09-20', 2),
    ('Ігор', 'Мельник', 'QA Engineer', 32000.00, '2024-02-12', 2),
    ('Олена', 'Савченко', 'HR Manager', 35000.00, '2022-11-05', 3);
