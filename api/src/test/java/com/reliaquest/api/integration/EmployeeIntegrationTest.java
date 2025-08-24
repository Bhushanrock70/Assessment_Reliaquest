package com.reliaquest.api.integration;

import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.EmployeeInput;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class EmployeeIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;
    private EmployeeInput newEmployee;


    @BeforeEach
    void setUp() {
        newEmployee = new EmployeeInput("Bhushan", 55000, 29, "Software Test Engineer");
    }

    @Test
    void getAllEmployees_shouldReturnList() {
        ResponseEntity<List<Employee>> response = restTemplate.exchange(
                "/api/v1/employee",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<List<Employee>>() {}
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().size() > 0);
    }

    @Test
    void getEmployeeById_shouldReturnEmployee() {
        List<Employee> employees = restTemplate.exchange(
                "/api/v1/employee",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<List<Employee>>() {}
        ).getBody();

        assertNotNull(employees);
        String employeeId = employees.get(0).getId();

        ResponseEntity<Employee> response = restTemplate.getForEntity(
                "/api/v1/employee/{id}",
                Employee.class,
                employeeId
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(employeeId, response.getBody().getId());
    }

    @Test
    void getEmployeesByNameSearch_shouldReturnMatchingEmployees() {
        ResponseEntity<List<Employee>> response = restTemplate.exchange(
                "/api/v1/employee/search/Test", // <-- use path variable
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<List<Employee>>() {}
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
    }

    @Test
    void getHighestSalaryOfEmployees_shouldReturnInteger() {
        ResponseEntity<Integer> response = restTemplate.getForEntity(
                "/api/v1/employee/highestSalary",
                Integer.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody() > 0);
    }

    @Test
    void getTopTenHighestEarningEmployeeNames_shouldReturnList() {
        ResponseEntity<List<String>> response = restTemplate.exchange(
                "/api/v1/employee/topTenHighestEarningEmployeeNames",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<List<String>>() {}
        );
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().size() <= 10);
    }

    @Test
    void createEmployee_shouldReturnCreatedEmployee() {
        ResponseEntity<Employee> response = restTemplate.postForEntity(
                "/api/v1/employee",
                newEmployee,
                Employee.class
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(newEmployee.getName(), response.getBody().getName());
        assertEquals(newEmployee.getSalary(), response.getBody().getSalary());
    }

    @Test
    void deleteEmployeeById_shouldReturnEmployeeName() throws InterruptedException {
        Employee created = restTemplate.postForEntity(
                "/api/v1/employee",
                newEmployee,
                Employee.class
        ).getBody();

        assertNotNull(created);

        HttpEntity<Map<String, String>> deleteRequest = new HttpEntity<>(Map.of("name", created.getName()));
        ResponseEntity<String> response = restTemplate.exchange(
                "/api/v1/employee/{id}",
                HttpMethod.DELETE,
                null,
                String.class,
                created.getId()
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(created.getName(), response.getBody());
        Thread.sleep(250);
    }
}
