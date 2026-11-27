package com.atlasrh.atlasrh_api.repository;

import com.atlasrh.atlasrh_api.entity.Department;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class DepartmentRepositoryTest {

    @Autowired
    private DepartmentRepository departmentRepository;

    private Department department;

    @BeforeEach
    void setUp() {
        departmentRepository.deleteAll();

        department = Department.builder()
                .name("IT")
                .description("Service informatique")
                .build();

        departmentRepository.save(department);
    }

    // Teste que existsByName retourne true quand le nom existe -> règle unicité du nom
    @Test
    void shouldReturnTrueWhenNameExists() {
        boolean exists = departmentRepository.existsByName("IT");
        assertThat(exists).isTrue();
    }

    // Teste que existsByName retourne false quand le nom n'existe pas
    @Test
    void shouldReturnFalseWhenNameDoesNotExist() {
        boolean exists = departmentRepository.existsByName("RH");
        assertThat(exists).isFalse();
    }

    // Teste que findByName retourne le bon département quand il existe
    @Test
    void shouldFindDepartmentByName() {
        Optional<Department> result = departmentRepository.findByName("IT");
        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo("IT");
    }

    // Teste que findByName retourne vide quand le nom n'existe pas
    @Test
    void shouldReturnEmptyWhenNameNotFound() {
        Optional<Department> result = departmentRepository.findByName("INEXISTANT");
        assertThat(result).isEmpty();
    }

    // Teste que save persiste bien le département en base
    @Test
    void shouldSaveDepartmentSuccessfully() {
        Department newDept = Department.builder()
                .name("Finance")
                .description("Service financier")
                .build();

        Department saved = departmentRepository.save(newDept);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("Finance");
    }
}