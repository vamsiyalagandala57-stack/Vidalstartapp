package com.vamsi.vidalHealth;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@SpringBootApplication
public class vidal implements CommandLineRunner {

    public static void main(String[] args) {
        SpringApplication.run(vidal.class, args);
    }

    @Override
    public void run(String... args) {

        try {

            RestTemplate restTemplate = new RestTemplate();

            String name = "John Doe";
            String regNo = "REG12347";
            String email = "john@example.com";

            String generateUrl =
                    "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

            Map<String, String> requestBody = new HashMap<>();
            requestBody.put("name", name);
            requestBody.put("regNo", regNo);
            requestBody.put("email", email);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, String>> request =
                    new HttpEntity<>(requestBody, headers);

            ResponseEntity<Map> response =
                    restTemplate.postForEntity(generateUrl, request, Map.class);

            Map<String, Object> responseBody = response.getBody();

            String webhookUrl = responseBody.get("webhook").toString();
            String accessToken = responseBody.get("accessToken").toString();

            System.out.println("Webhook URL: " + webhookUrl);
            System.out.println("Access Token: " + accessToken);

            int lastTwoDigits =
                    Integer.parseInt(regNo.substring(regNo.length() - 2));

            boolean isEven = lastTwoDigits % 2 == 0;

            String finalQuery;

            if (isEven) {
                finalQuery =
                        "SELECT d.DEPARTMENT_NAME, " +
                                "AVG(TIMESTAMPDIFF(YEAR, e.DOB, CURDATE())) AS AVERAGE_AGE, " +
                                "GROUP_CONCAT(CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) " +
                                "ORDER BY e.EMP_ID SEPARATOR ', ') AS EMPLOYEE_LIST " +
                                "FROM DEPARTMENT d " +
                                "JOIN EMPLOYEE e ON d.DEPARTMENT_ID = e.DEPARTMENT " +
                                "JOIN PAYMENTS p ON e.EMP_ID = p.EMP_ID " +
                                "WHERE p.AMOUNT > 70000 " +
                                "GROUP BY d.DEPARTMENT_ID, d.DEPARTMENT_NAME " +
                                "ORDER BY d.DEPARTMENT_ID DESC";
            } else {
                finalQuery =
                        "SELECT d.DEPARTMENT_NAME, emp.SALARY, emp.EMPLOYEE_NAME, emp.AGE " +
                                "FROM DEPARTMENT d " +
                                "JOIN ( " +
                                "   SELECT e.DEPARTMENT, e.EMP_ID, " +
                                "   CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) AS EMPLOYEE_NAME, " +
                                "   SUM(p.AMOUNT) AS SALARY, " +
                                "   TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) AS AGE " +
                                "   FROM EMPLOYEE e " +
                                "   JOIN PAYMENTS p ON e.EMP_ID = p.EMP_ID " +
                                "   WHERE DAY(p.PAYMENT_TIME) <> 1 " +
                                "   GROUP BY e.DEPARTMENT, e.EMP_ID, e.FIRST_NAME, e.LAST_NAME, e.DOB " +
                                ") emp " +
                                "JOIN ( " +
                                "   SELECT DEPARTMENT, MAX(SALARY) AS MAX_SALARY " +
                                "   FROM ( " +
                                "       SELECT e.DEPARTMENT, e.EMP_ID, SUM(p.AMOUNT) AS SALARY " +
                                "       FROM EMPLOYEE e " +
                                "       JOIN PAYMENTS p ON e.EMP_ID = p.EMP_ID " +
                                "       WHERE DAY(p.PAYMENT_TIME) <> 1 " +
                                "       GROUP BY e.DEPARTMENT, e.EMP_ID " +
                                "   ) t GROUP BY DEPARTMENT " +
                                ") max_emp " +
                                "ON emp.DEPARTMENT = max_emp.DEPARTMENT " +
                                "AND emp.SALARY = max_emp.MAX_SALARY " +
                                "JOIN DEPARTMENT d2 ON d2.DEPARTMENT_ID = emp.DEPARTMENT";
            }

            HttpHeaders authHeaders = new HttpHeaders();
            authHeaders.setContentType(MediaType.APPLICATION_JSON);
            authHeaders.setBearerAuth(accessToken);   // ✅ CORRECT WAY

            Map<String, String> finalBody = new HashMap<>();
            finalBody.put("finalQuery", finalQuery);

            HttpEntity<Map<String, String>> finalRequest =
                    new HttpEntity<>(finalBody, authHeaders);

            ResponseEntity<String> finalResponse =
                    restTemplate.postForEntity(webhookUrl, finalRequest, String.class);

            System.out.println("Final Response: " + finalResponse.getBody());

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}