package com.atlasrh.atlasrh_api.integration;

import com.atlasrh.atlasrh_api.dto.DepartmentDTO;
import com.atlasrh.atlasrh_api.dto.DepartmentRequestDTO;
import com.atlasrh.atlasrh_api.entity.Department;
import com.atlasrh.atlasrh_api.entity.Employee;
import com.atlasrh.atlasrh_api.enums.EmployeeStatus;
import com.atlasrh.atlasrh_api.repository.DepartmentRepository;
import com.atlasrh.atlasrh_api.repository.EmployeeRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class DepartmentIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    private String baseUrl() {
        return "http://localhost:" + port + "/api/departments";
    }

    @BeforeEach
    void setUp() {
        employeeRepository.deleteAll();
        departmentRepository.deleteAll();
    }

    // Scénario 1 : créer un département puis le récupérer -> flux complet create + getById
    @Test
    void shouldCreateAndRetrieveDepartment() {
        // Given
        DepartmentRequestDTO request = DepartmentRequestDTO.builder()
                .name("IT")
                .description("Service informatique")
                .build();

        // When : créer le département
        ResponseEntity<DepartmentDTO> createResponse = restTemplate.postForEntity(
                baseUrl(), request, DepartmentDTO.class);

        // Then : vérifier la création
        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(createResponse.getBody()).isNotNull();
        assertThat(createResponse.getBody().getName()).isEqualTo("IT");

        // When : récupérer par id
        Long id = createResponse.getBody().getId();
        ResponseEntity<DepartmentDTO> getResponse = restTemplate.getForEntity(
                baseUrl() + "/" + id, DepartmentDTO.class);

        // Then : vérifier la récupération
        assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getResponse.getBody().getName()).isEqualTo("IT");
    }

    // Scénario 2 : tenter de supprimer un département qui contient des employés -> doit échouer avec 409
    @Test
    void shouldRefuseDeletionOfDepartmentWithEmployees() {
        // Given : créer un département
        Department department = departmentRepository.save(Department.builder()
                .name("RH")
                .description("Service RH")
                .build());

        // Given : ajouter un employé dans ce département
        employeeRepository.save(Employee.builder()
                .matricule("EMP001")
                .lastName("Dupont")
                .firstName("Jean")
                .email("jean.dupont@atlasrh.com")
                .jobTitle("Développeur")
                .hireDate(LocalDate.of(2023, 1, 15))
                .department(department)
                .status(EmployeeStatus.ACTIVE)
                .build());

        // When : tenter de supprimer le département
        ResponseEntity<Void> deleteResponse = restTemplate.exchange(
                baseUrl() + "/" + department.getId(),
                HttpMethod.DELETE,
                null,
                Void.class);

        // Then : doit échouer avec 409
        assertThat(deleteResponse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Then : le département doit toujours exister en base
        assertThat(departmentRepository.findById(department.getId())).isPresent();
    }

    // Scénario 3 : créer deux départements avec le même nom -> le 2ème doit échouer avec 409
    @Test
    void shouldRefuseCreatingDepartmentWithDuplicateName() {
        // Given : créer un premier département
        DepartmentRequestDTO request = DepartmentRequestDTO.builder()
                .name("Finance")
                .description("Service financier")
                .build();

        restTemplate.postForEntity(baseUrl(), request, DepartmentDTO.class);

        // When : créer un 2ème avec le même nom
        ResponseEntity<String> duplicateResponse = restTemplate.postForEntity(
                baseUrl(), request, String.class);

        // Then : doit retourner 409
        assertThat(duplicateResponse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    // Scénario 4 : récupérer un département inexistant -> doit retourner 404
    @Test
    void shouldReturn404ForNonExistentDepartment() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                baseUrl() + "/9999", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}