package com.reliaquest.api.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.EmployeeInput;
import com.reliaquest.api.service.EmployeeService;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.http.ResponseEntity;

class EmployeeControllerTest {

    @Mock
    private EmployeeService employeeService;

    @InjectMocks
    private EmployeeController controller;

    private Employee employee1;
    private Employee employee2;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        employee1 = new Employee("1", "Bhushan", 50000, 30, "Software Engineer", "bhushan@company.com");
        employee2 = new Employee("2", "Sanjay", 70000, 35, "Senior Software Engineer", "sanjay@company.com");
    }

    @Test
    void getAllEmployees_shouldReturnList() {
        when(employeeService.fetchAllEmployees()).thenReturn(List.of(employee1, employee2));

        ResponseEntity<List<Employee>> response = controller.getAllEmployees();
        assertEquals(2, response.getBody().size());
    }

    @Test
    void getEmployeesByNameSearch_shouldReturnMatchingEmployees() {
        when(employeeService.fetchAllEmployees()).thenReturn(List.of(employee1, employee2));
        when(employeeService.searchEmployeesWithCache(anyList(), eq("bhushan"))).thenReturn(List.of(employee1));

        ResponseEntity<List<Employee>> response = controller.getEmployeesByNameSearch("bhushan");
        assertEquals(1, response.getBody().size());
        assertEquals("Bhushan", response.getBody().get(0).getName());
    }

    @Test
    void getEmployeeById_shouldReturnEmployee() {
        when(employeeService.getEmployeeById("1")).thenReturn(employee1);

        ResponseEntity<Employee> response = controller.getEmployeeById("1");
        assertEquals("Bhushan", response.getBody().getName());
    }

    @Test
    void getHighestSalaryOfEmployees_shouldReturnMaxSalary() {
        when(employeeService.fetchAllEmployees()).thenReturn(List.of(employee1, employee2));
        when(employeeService.getHighestSalaryWithCache(anyList())).thenReturn(70000);

        ResponseEntity<Integer> response = controller.getHighestSalaryOfEmployees();
        assertEquals(70000, response.getBody());
    }

    @Test
    void getTopTenHighestEarningEmployeeNames_shouldReturnNames() {
        when(employeeService.fetchAllEmployees()).thenReturn(List.of(employee1, employee2));
        when(employeeService.getTop10HighestEarningNamesWithCache(anyList())).thenReturn(List.of("Sanjay", "Bhushan"));

        ResponseEntity<List<String>> response = controller.getTopTenHighestEarningEmployeeNames();
        assertEquals(List.of("Sanjay", "Bhushan"), response.getBody());
    }

    @Test
    void createEmployee_shouldReturnCreatedEmployee() {
        EmployeeInput input = new EmployeeInput("Parth", 60000, 28, "Manager");
        when(employeeService.createEmployee(input)).thenReturn(employee1);

        ResponseEntity<Employee> response = controller.createEmployee(input);
        assertEquals("Bhushan", response.getBody().getName());
    }

    @Test
    void deleteEmployeeById_shouldReturnEmployeeName() {
        when(employeeService.deleteEmployee("1")).thenReturn("Bhushan");

        ResponseEntity<String> response = controller.deleteEmployeeById("1");
        assertEquals("Bhushan", response.getBody());
    }
}
