package com.atlasrh.atlasrh_api.controller;

import com.atlasrh.atlasrh_api.dto.DepartmentDTO;
import com.atlasrh.atlasrh_api.dto.DepartmentRequestDTO;
import com.atlasrh.atlasrh_api.dto.EmployeeDTO;
import com.atlasrh.atlasrh_api.dto.EmployeeRequestDTO;
import com.atlasrh.atlasrh_api.exception.ConflictException;
import com.atlasrh.atlasrh_api.exception.ResourceNotFoundException;
import com.atlasrh.atlasrh_api.service.DepartmentService;
import com.atlasrh.atlasrh_api.service.EmployeeService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;


import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EmployeeController.class)
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmployeeService employeeService;

    @Autowired
    private ObjectMapper objectMapper;

    private EmployeeDTO employeeDTO;
    private EmployeeRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        objectMapper.registerModule(new JavaTimeModule());

        employeeDTO = EmployeeDTO.builder()
                .id(1L)
                .matricule("EMP001")
                .lastName("Dupont")
                .firstName("Jean")
                .email("jean.dupont@atlasrh.com")
                .jobTitle("Développeur")
                .hireDate(LocalDate.of(2023, 1, 15))
                .departmentId(1L)
                .departmentName("IT")
                .build();

        requestDTO = EmployeeRequestDTO.builder()
                .matricule("EMP001")
                .lastName("Dupont")
                .firstName("Jean")
                .email("jean.dupont@atlasrh.com")
                .jobTitle("Développeur")
                .hireDate(LocalDate.of(2023, 1, 15))
                .departmentId(1L)
                .managerId(null)
                .build();
    }

    // Teste la création d'un employé valide -> doit retourner 201 avec le DTO créé
    @Test
    void shouldReturn201WhenCreatingValidEmployee() throws Exception {
        when(employeeService.create(any(EmployeeRequestDTO.class))).thenReturn(employeeDTO);

        mockMvc.perform(post("/api/employees")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.matricule").value("EMP001"))
                .andExpect(jsonPath("$.firstName").value("Jean"));
    }

    // Teste la création d'un employé avec un matricule déjà existant -> doit retourner 409
    @Test
    void shouldReturn409WhenMatriculeAlreadyExists() throws Exception {
        when(employeeService.create(any(EmployeeRequestDTO.class)))
                .thenThrow(new ConflictException("Un employé avec ce matricule existe déjà"));

        mockMvc.perform(post("/api/employees")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isConflict());
    }

    // Teste la création d'un employé avec un email vide -> doit retourner 400 (Bean Validation)
    @Test
    void shouldReturn400WhenEmailIsBlank() throws Exception {
        requestDTO.setEmail("");

        mockMvc.perform(post("/api/employees")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isBadRequest());
    }

    // Teste la récupération d'un employé par son id -> doit retourner 200 avec le bon JSON
    @Test
    void shouldReturn200WhenGettingExistingEmployee() throws Exception {
        when(employeeService.getById(1L)).thenReturn(employeeDTO);

        mockMvc.perform(get("/api/employees/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.matricule").value("EMP001"));
    }

    // Teste la récupération d'un employé inexistant -> doit retourner 404
    @Test
    void shouldReturn404WhenEmployeeDoesNotExist() throws Exception {
        when(employeeService.getById(99L))
                .thenThrow(new ResourceNotFoundException("Employé introuvable avec l'id : 99"));

        mockMvc.perform(get("/api/employees/99"))
                .andExpect(status().isNotFound());
    }

    // Teste la recherche des employés avec pagination -> doit retourner 200 avec une page de résultats
    @Test
    void shouldReturn200WhenSearchingEmployees() throws Exception {
        when(employeeService.search(any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(employeeDTO), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/api/employees")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].matricule").value("EMP001"));
    }

    // Teste la récupération de l'équipe d'un manager -> doit retourner 200 avec la liste
    @Test
    void shouldReturn200WhenGettingManagerTeam() throws Exception {
        when(employeeService.getTeam(1L)).thenReturn(List.of(employeeDTO));

        mockMvc.perform(get("/api/employees/1/team"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].matricule").value("EMP001"));
    }

    // Teste la récupération de l'équipe d'un manager inexistant -> doit retourner 404
    @Test
    void shouldReturn404WhenManagerDoesNotExistForTeam() throws Exception {
        when(employeeService.getTeam(99L))
                .thenThrow(new ResourceNotFoundException("Manager introuvable avec l'id : 99"));

        mockMvc.perform(get("/api/employees/99/team"))
                .andExpect(status().isNotFound());
    }
}