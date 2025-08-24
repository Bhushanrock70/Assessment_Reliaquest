package com.reliaquest.api.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.reliaquest.api.model.ApiResponse;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.EmployeeInput;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;

class EmployeeServiceTest {

    @InjectMocks
    private EmployeeService employeeService;

    @Mock
    private RestTemplate restTemplate;

    private Employee employee1;
    private Employee employee2;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        employee1 = new Employee("1", "Bhushan", 50000, 30, "Software Engineer", "bhushan@company.com");
        employee2 = new Employee("2", "Sanjay", 70000, 35, "Senior Software Engineer", "sanjay@company.com");
    }


    @Test
    void fetchAllEmployees_shouldReturnList() {
        ApiResponse<Employee[]> apiResponse = new ApiResponse<>();
        apiResponse.setData(new Employee[] {employee1, employee2});
        ResponseEntity<ApiResponse<Employee[]>> response = new ResponseEntity<>(apiResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                anyString(),
                eq(HttpMethod.GET),
                isNull(),
                ArgumentMatchers.<ParameterizedTypeReference<ApiResponse<Employee[]>>>any()))
                .thenReturn(response);

        List<Employee> result = employeeService.fetchAllEmployees();
        assertEquals(2, result.size());
        assertEquals("Bhushan", result.get(0).getName());
        assertEquals("Sanjay", result.get(1).getName());

        verify(restTemplate, times(1))
                .exchange(
                        eq("http://localhost:8112/api/v1/employee"),
                        eq(HttpMethod.GET),
                        isNull(),
                        ArgumentMatchers.<ParameterizedTypeReference<ApiResponse<Employee[]>>>any());
    }

    @Test
    void getEmployeeById_shouldReturnEmployee() {
        ApiResponse<Employee> apiResponse = new ApiResponse<>();
        apiResponse.setData(employee1);
        ResponseEntity<ApiResponse<Employee>> response = new ResponseEntity<>(apiResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                contains("/1"),
                eq(HttpMethod.GET),
                isNull(),
                ArgumentMatchers.<ParameterizedTypeReference<ApiResponse<Employee>>>any()))
                .thenReturn(response);

        Employee result = employeeService.getEmployeeById("1");
        assertEquals("Bhushan", result.getName());
    }

    @Test
    void searchEmployeesWithCache_shouldReturnMatchingEmployees() {
        List<Employee> employees = List.of(employee1, employee2);
        List<Employee> result = employeeService.searchEmployeesWithCache(employees, "bhushan");
        assertEquals(1, result.size());
        assertEquals("Bhushan", result.get(0).getName());
    }

    @Test
    void getHighestSalaryWithCache_shouldReturnMaxSalary() {
        List<Employee> employees = List.of(employee1, employee2);
        Integer maxSalary = employeeService.getHighestSalaryWithCache(employees);
        assertEquals(70000, maxSalary);
    }

    @Test
    void getTop10HighestEarningNamesWithCache_shouldReturnSortedNames() {
        Employee employee3 = new Employee("3", "Parth", 90000, 40, "Manager", "parth@company.com");
        Employee employee4 = new Employee("4", "Maya", 95000, 38, "Team Lead", "maya@company.com");
        List<Employee> employees = List.of(employee1, employee2, employee3, employee4);
        List<String> topNames = employeeService.getTop10HighestEarningNamesWithCache(employees);
        assertEquals(List.of("Maya", "Parth", "Sanjay", "Bhushan"), topNames);
    }

    @Test
    void createEmployee_shouldReturnCreatedEmployee() {
        EmployeeInput input = new EmployeeInput("Parth", 60000, 28, "Manager");

        ApiResponse<Employee> apiResponse = new ApiResponse<>();
        apiResponse.setData(employee1);
        ResponseEntity<ApiResponse<Employee>> response = new ResponseEntity<>(apiResponse, HttpStatus.OK);

        when(restTemplate.exchange(
                anyString(),
                eq(HttpMethod.POST),
                any(),
                ArgumentMatchers.<ParameterizedTypeReference<ApiResponse<Employee>>>any()))
                .thenReturn(response);

        Employee result = employeeService.createEmployee(input);
        assertEquals("Bhushan", result.getName());
    }

    @Test
    void deleteEmployee_shouldReturnEmployeeName() {
        ApiResponse<Employee> apiResponse = new ApiResponse<>();
        apiResponse.setData(employee1);
        ResponseEntity<ApiResponse<Employee>> getResponse = new ResponseEntity<>(apiResponse, HttpStatus.OK);

        ApiResponse<Boolean> deleteResponseObj = new ApiResponse<>();
        deleteResponseObj.setData(true);
        ResponseEntity<ApiResponse<Boolean>> deleteResponse = new ResponseEntity<>(deleteResponseObj, HttpStatus.OK);

        when(restTemplate.exchange(
                contains("/1"),
                eq(HttpMethod.GET),
                isNull(),
                ArgumentMatchers.<ParameterizedTypeReference<ApiResponse<Employee>>>any()))
                .thenReturn(getResponse);

        when(restTemplate.exchange(
                anyString(),
                eq(HttpMethod.DELETE),
                any(),
                ArgumentMatchers.<ParameterizedTypeReference<ApiResponse<Boolean>>>any()))
                .thenReturn(deleteResponse);

        String name = employeeService.deleteEmployee("1");
        assertEquals("Bhushan", name);
    }


    @Test
    void fetchAllEmployees_rateLimitingWorks() {
        Employee emp1 = new Employee();
        emp1.setId("1");
        emp1.setName("Bhushan");

        ApiResponse<Employee[]> response = new ApiResponse<>();
        response.setData(new Employee[] {emp1});
        ResponseEntity<ApiResponse<Employee[]>> responseEntity = new ResponseEntity<>(response, HttpStatus.OK);

        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class)))
                .thenReturn(responseEntity);

        long start = System.currentTimeMillis();
        employeeService.fetchAllEmployees();
        employeeService.fetchAllEmployees();
        employeeService.fetchAllEmployees();
        long duration = System.currentTimeMillis() - start;

        assertTrue(duration >= 400);
    }
}
