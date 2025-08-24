package com.reliaquest.api.service;

import com.reliaquest.api.model.ApiResponse;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.EmployeeInput;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException.TooManyRequests;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private static final Logger logger = LoggerFactory.getLogger(EmployeeService.class);

    private final RestTemplate restTemplate;
    private static final String BASE_URL = "http://localhost:8112/api/v1/employee";

    // Simple Java rate-limiter: max 5 requests/sec
    private long lastRequestTime = 0;
    private final long minIntervalMs = 200;

    private synchronized void rateLimit() {
        long now = System.currentTimeMillis();
        long wait = minIntervalMs - (now - lastRequestTime);
        if (wait > 0) {
            logger.info("Rate limiting: waiting {} ms before next request", wait);
            try {
                Thread.sleep(wait);
            } catch (InterruptedException ignored) {
            }
        }
        lastRequestTime = System.currentTimeMillis();
    }

    private <T> T executeWithRetry(Supplier<T> apiCall) {
        int attempts = 0;
        int maxAttempts = 5;
        long wait = 1000;

        while (true) {
            rateLimit();
            try {
                return apiCall.get();
            } catch (TooManyRequests e) {
                attempts++;
                logger.warn("Received 429 Too Many Requests. Attempt {}/{}", attempts, maxAttempts);

                if (attempts >= maxAttempts) {
                    logger.error("Max retry attempts reached. Giving up.");
                    throw e;
                }

                String retryAfter =
                        e.getResponseHeaders() != null ? e.getResponseHeaders().getFirst("Retry-After") : null;
                if (retryAfter != null) {
                    try {
                        wait = Long.parseLong(retryAfter) * 1000;
                    } catch (NumberFormatException ignored) {
                    }
                    logger.info("Respecting Retry-After header: waiting {} ms", wait);
                } else {
                    logger.info("Exponential backoff: waiting {} ms before next retry", wait);
                }

                try {
                    Thread.sleep(wait);
                } catch (InterruptedException ignored) {
                }
                wait *= 2;
            }
        }
    }

    @Cacheable(value = "employeesCache")
    public List<Employee> fetchAllEmployees() {
        ResponseEntity<ApiResponse<Employee[]>> response = executeWithRetry(() -> restTemplate.exchange(
                BASE_URL, HttpMethod.GET, null, new ParameterizedTypeReference<ApiResponse<Employee[]>>() {}));
        Employee[] employees = Objects.requireNonNull(response.getBody()).getData();
        return Arrays.asList(Optional.ofNullable(employees).orElse(new Employee[0]));
    }

    public Employee getEmployeeById(String id) {
        ResponseEntity<ApiResponse<Employee>> response = executeWithRetry(() -> restTemplate.exchange(
                BASE_URL + "/" + id, HttpMethod.GET, null, new ParameterizedTypeReference<ApiResponse<Employee>>() {}));
        return Objects.requireNonNull(response.getBody()).getData();
    }

    public Employee createEmployee(EmployeeInput input) {
        HttpEntity<EmployeeInput> request = new HttpEntity<>(input);
        ResponseEntity<ApiResponse<Employee>> response = executeWithRetry(() -> restTemplate.exchange(
                BASE_URL, HttpMethod.POST, request, new ParameterizedTypeReference<ApiResponse<Employee>>() {}));
        return Objects.requireNonNull(response.getBody()).getData();
    }

    public String deleteEmployee(String id) {
        Employee employee = getEmployeeById(id);
        Map<String, String> request = Map.of("name", employee.getName());
        HttpEntity<Map<String, String>> httpEntity = new HttpEntity<>(request);

        executeWithRetry(() -> restTemplate.exchange(
                BASE_URL, HttpMethod.DELETE, httpEntity, new ParameterizedTypeReference<ApiResponse<Boolean>>() {}));
        return employee.getName();
    }

    // Cached list methods
    public List<Employee> searchEmployeesWithCache(List<Employee> employees, String nameFragment) {
        String searchLower = nameFragment.toLowerCase();
        return employees.stream()
                .filter(emp ->
                        emp.getName() != null && emp.getName().toLowerCase().contains(searchLower))
                .collect(Collectors.toList());
    }

    public Integer getHighestSalaryWithCache(List<Employee> employees) {
        return employees.stream()
                .map(Employee::getSalary)
                .max(Integer::compareTo)
                .orElse(0);
    }

    public List<String> getTop10HighestEarningNamesWithCache(List<Employee> employees) {
        return employees.stream()
                .sorted(Comparator.comparing(Employee::getSalary).reversed())
                .limit(10)
                .map(Employee::getName)
                .collect(Collectors.toList());
    }
}
