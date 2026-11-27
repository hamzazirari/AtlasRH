package com.atlasrh.atlasrh_api.integration;

import com.atlasrh.atlasrh_api.dto.EmployeeDTO;
import com.atlasrh.atlasrh_api.dto.EmployeeRequestDTO;
import com.atlasrh.atlasrh_api.entity.Department;
import com.atlasrh.atlasrh_api.repository.ContractRepository;
import com.atlasrh.atlasrh_api.repository.DepartmentRepository;
import com.atlasrh.atlasrh_api.repository.EmployeeRepository;
import com.atlasrh.atlasrh_api.repository.LeaveRequestRepository;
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
class EmployeeIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private LeaveRequestRepository leaveRequestRepository;

    @Autowired
    private ContractRepository contractRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    private Department department;

    private String baseUrl() {
        return "http://localhost:" + port + "/api/employees";
    }

    @BeforeEach
    void setUp() {
        leaveRequestRepository.deleteAll();
        contractRepository.deleteAll();
        employeeRepository.deleteAll();
        departmentRepository.deleteAll();

        department = departmentRepository.save(Department.builder()
                .name("IT")
                .description("Service informatique")
                .build());
    }

    // Scénario 1 : créer un employé valide -> flux complet create + getById
    @Test
    void shouldCreateAndRetrieveEmployee() {
        // Given
        EmployeeRequestDTO request = EmployeeRequestDTO.builder()
                .matricule("EMP001")
                .lastName("Dupont")
                .firstName("Jean")
                .email("jean.dupont@atlasrh.com")
                .jobTitle("Développeur")
                .hireDate(LocalDate.of(2023, 1, 15))
                .departmentId(department.getId())
                .managerId(null)
                .build();

        // When : créer l'employé
        ResponseEntity<EmployeeDTO> createResponse = restTemplate.postForEntity(
                baseUrl(), request, EmployeeDTO.class);

        // Then : vérifier la création
        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(createResponse.getBody()).isNotNull();
        assertThat(createResponse.getBody().getMatricule()).isEqualTo("EMP001");

        // When : récupérer par id
        Long id = createResponse.getBody().getId();
        ResponseEntity<EmployeeDTO> getResponse = restTemplate.getForEntity(
                baseUrl() + "/" + id, EmployeeDTO.class);

        // Then : vérifier la récupération
        assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getResponse.getBody().getEmail()).isEqualTo("jean.dupont@atlasrh.com");
    }

    // Scénario 2 : créer un manager puis un subordonné, consulter l'équipe -> flux complet manager/équipe
    @Test
    void shouldCreateManagerWithSubordinateAndGetTeam() {
        // Given : créer le manager
        EmployeeRequestDTO managerRequest = EmployeeRequestDTO.builder()
                .matricule("MGR001")
                .lastName("Dupont")
                .firstName("Jean")
                .email("jean.dupont@atlasrh.com")
                .jobTitle("Manager")
                .hireDate(LocalDate.of(2020, 1, 1))
                .departmentId(department.getId())
                .managerId(null)
                .build();

        ResponseEntity<EmployeeDTO> managerResponse = restTemplate.postForEntity(
                baseUrl(), managerRequest, EmployeeDTO.class);

        assertThat(managerResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long managerId = managerResponse.getBody().getId();

        // When : créer un subordonné avec ce manager
        EmployeeRequestDTO subRequest = EmployeeRequestDTO.builder()
                .matricule("EMP001")
                .lastName("Martin")
                .firstName("Sophie")
                .email("sophie.martin@atlasrh.com")
                .jobTitle("Développeuse")
                .hireDate(LocalDate.of(2023, 3, 1))
                .departmentId(department.getId())
                .managerId(managerId)
                .build();

        ResponseEntity<EmployeeDTO> subResponse = restTemplate.postForEntity(
                baseUrl(), subRequest, EmployeeDTO.class);

        assertThat(subResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // Then : consulter l'équipe du manager
        ResponseEntity<EmployeeDTO[]> teamResponse = restTemplate.getForEntity(
                baseUrl() + "/" + managerId + "/team", EmployeeDTO[].class);

        assertThat(teamResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(teamResponse.getBody()).hasSize(1);
        assertThat(teamResponse.getBody()[0].getMatricule()).isEqualTo("EMP001");
    }

    // Scénario 3 : créer un employé avec un matricule déjà utilisé -> doit retourner 409
    @Test
    void shouldRefuseCreatingEmployeeWithDuplicateMatricule() {
        // Given : créer un premier employé
        EmployeeRequestDTO request = EmployeeRequestDTO.builder()
                .matricule("EMP001")
                .lastName("Dupont")
                .firstName("Jean")
                .email("jean.dupont@atlasrh.com")
                .jobTitle("Développeur")
                .hireDate(LocalDate.of(2023, 1, 15))
                .departmentId(department.getId())
                .build();

        restTemplate.postForEntity(baseUrl(), request, EmployeeDTO.class);

        // When : créer un 2ème avec le même matricule
        EmployeeRequestDTO duplicate = EmployeeRequestDTO.builder()
                .matricule("EMP001")
                .lastName("Martin")
                .firstName("Sophie")
                .email("sophie.martin@atlasrh.com")
                .jobTitle("Développeuse")
                .hireDate(LocalDate.of(2023, 3, 1))
                .departmentId(department.getId())
                .build();

        ResponseEntity<String> duplicateResponse = restTemplate.postForEntity(
                baseUrl(), duplicate, String.class);

        // Then : doit retourner 409
        assertThat(duplicateResponse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
}