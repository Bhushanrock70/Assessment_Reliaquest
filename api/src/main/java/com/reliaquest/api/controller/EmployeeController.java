package com.reliaquest.api.controller;

import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.EmployeeInput;
import com.reliaquest.api.service.EmployeeService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/employee")
@RequiredArgsConstructor
public class EmployeeController implements IEmployeeController<Employee, EmployeeInput> {

    private final EmployeeService employeeService;

    // ThreadLocal cache per request
    private final ThreadLocal<List<Employee>> requestCache = new ThreadLocal<>();

    private List<Employee> getCachedEmployees() {
        List<Employee> cached = requestCache.get();
        if (cached == null) {
            cached = employeeService.fetchAllEmployees();
            requestCache.set(cached);
        }
        return cached;
    }

    @Override
    public ResponseEntity<List<Employee>> getAllEmployees() {
        requestCache.remove();
        return ResponseEntity.ok(employeeService.fetchAllEmployees());
    }

    @Override
    public ResponseEntity<List<Employee>> getEmployeesByNameSearch(String searchString) {
        requestCache.remove();
        List<Employee> employees = getCachedEmployees();
        return ResponseEntity.ok(employeeService.searchEmployeesWithCache(employees, searchString));
    }

    @Override
    public ResponseEntity<Employee> getEmployeeById(String id) {
        return ResponseEntity.ok(employeeService.getEmployeeById(id));
    }

    @Override
    public ResponseEntity<Integer> getHighestSalaryOfEmployees() {
        requestCache.remove();
        List<Employee> employees = getCachedEmployees();
        return ResponseEntity.ok(employeeService.getHighestSalaryWithCache(employees));
    }

    @Override
    public ResponseEntity<List<String>> getTopTenHighestEarningEmployeeNames() {
        requestCache.remove();
        List<Employee> employees = getCachedEmployees();
        return ResponseEntity.ok(employeeService.getTop10HighestEarningNamesWithCache(employees));
    }

    @Override
    public ResponseEntity<Employee> createEmployee(EmployeeInput employeeInput) {
        return ResponseEntity.ok(employeeService.createEmployee(employeeInput));
    }

    @DeleteMapping("/{id}")
    @Override
    public ResponseEntity<String> deleteEmployeeById(String id) {
        return ResponseEntity.ok(employeeService.deleteEmployee(id));
    }
}
