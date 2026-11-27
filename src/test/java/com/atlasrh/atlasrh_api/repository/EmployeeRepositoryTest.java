package com.atlasrh.atlasrh_api.repository;

import com.atlasrh.atlasrh_api.entity.Department;
import com.atlasrh.atlasrh_api.entity.Employee;
import com.atlasrh.atlasrh_api.enums.EmployeeStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class EmployeeRepositoryTest {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    private Department department;
    private Employee manager;
    private Employee employee;

    @BeforeEach
    void setUp() {
        employeeRepository.deleteAll();
        departmentRepository.deleteAll();

        department = departmentRepository.save(Department.builder()
                .name("IT")
                .description("Service informatique")
                .build());

        manager = employeeRepository.save(Employee.builder()
                .matricule("MGR001")
                .lastName("Dupont")
                .firstName("Jean")
                .email("jean.dupont@atlasrh.com")
                .jobTitle("Manager")
                .hireDate(LocalDate.of(2020, 1, 1))
                .department(department)
                .status(EmployeeStatus.ACTIVE)
                .build());

        employee = employeeRepository.save(Employee.builder()
                .matricule("EMP001")
                .lastName("Martin")
                .firstName("Sophie")
                .email("sophie.martin@atlasrh.com")
                .jobTitle("Développeuse")
                .hireDate(LocalDate.of(2023, 3, 1))
                .department(department)
                .manager(manager)
                .status(EmployeeStatus.ACTIVE)
                .build());
    }

    // Teste que existsByMatricule retourne true quand le matricule existe -> règle unicité
    @Test
    void shouldReturnTrueWhenMatriculeExists() {
        assertThat(employeeRepository.existsByMatricule("EMP001")).isTrue();
    }

    // Teste que existsByEmail retourne true quand l'email existe -> règle unicité
    @Test
    void shouldReturnTrueWhenEmailExists() {
        assertThat(employeeRepository.existsByEmail("sophie.martin@atlasrh.com")).isTrue();
    }

    // Teste findByMatricule retourne le bon employé
    @Test
    void shouldFindEmployeeByMatricule() {
        Optional<Employee> result = employeeRepository.findByMatricule("EMP001");
        assertThat(result).isPresent();
        assertThat(result.get().getFirstName()).isEqualTo("Sophie");
    }

    // Teste findByManagerId retourne les subordonnés du manager
    @Test
    void shouldReturnTeamMembersOfManager() {
        List<Employee> team = employeeRepository.findByManagerId(manager.getId());
        assertThat(team).hasSize(1);
        assertThat(team.get(0).getMatricule()).isEqualTo("EMP001");
    }

    // Teste la recherche par nom avec pagination -> filtre et pagine correctement
    @Test
    void shouldSearchEmployeeByNameWithPagination() {
        PageRequest pageable = PageRequest.of(0, 10, Sort.by("lastName"));
        Page<Employee> result = employeeRepository.search("Martin", null, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getMatricule()).isEqualTo("EMP001");
    }

    // Teste la recherche par département -> retourne uniquement les employés de ce département
    @Test
    void shouldSearchEmployeeByDepartment() {
        PageRequest pageable = PageRequest.of(0, 10);
        Page<Employee> result = employeeRepository.search(null, department.getId(), pageable);

        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    // Teste la recherche sans filtre -> retourne tous les employés
    @Test
    void shouldReturnAllEmployeesWhenNoFilter() {
        PageRequest pageable = PageRequest.of(0, 10);
        Page<Employee> result = employeeRepository.search(null, null, pageable);

        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    // Teste la pagination -> retourne exactement le bon nombre d'éléments par page
    @Test
    void shouldReturnCorrectPageSize() {
        PageRequest pageable = PageRequest.of(0, 1);
        Page<Employee> result = employeeRepository.search(null, null, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getTotalPages()).isEqualTo(2);
    }
}