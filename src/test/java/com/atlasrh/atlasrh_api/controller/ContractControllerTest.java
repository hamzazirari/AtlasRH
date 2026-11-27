package com.atlasrh.atlasrh_api.controller;

import com.atlasrh.atlasrh_api.dto.ContractDTO;
import com.atlasrh.atlasrh_api.dto.ContractRequestDTO;
import com.atlasrh.atlasrh_api.enums.ContractType;
import com.atlasrh.atlasrh_api.exception.ConflictException;
import com.atlasrh.atlasrh_api.exception.ResourceNotFoundException;
import com.atlasrh.atlasrh_api.service.ContractService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ContractController.class)
class ContractControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ContractService contractService;

    @Autowired
    private ObjectMapper objectMapper;

    private ContractDTO contractDTO;
    private ContractRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        objectMapper.registerModule(new JavaTimeModule());

        contractDTO = ContractDTO.builder()
                .id(1L)
                .type(ContractType.CDI)
                .startDate(LocalDate.of(2023, 1, 15))
                .grossSalary(BigDecimal.valueOf(3500))
                .employeeId(1L)
                .employeeFullName("Jean Dupont")
                .build();

        requestDTO = ContractRequestDTO.builder()
                .type(ContractType.CDI)
                .startDate(LocalDate.of(2023, 1, 15))
                .endDate(null)
                .grossSalary(BigDecimal.valueOf(3500))
                .employeeId(1L)
                .build();
    }

    // Teste la création d'un contrat valide -> doit retourner 201
    @Test
    void shouldReturn201WhenCreatingValidContract() throws Exception {
        when(contractService.create(any(ContractRequestDTO.class))).thenReturn(contractDTO);

        mockMvc.perform(post("/api/contracts")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("CDI"));
    }

    // Teste la création d'un contrat pour un employé qui a déjà un contrat en cours -> doit retourner 409
    @Test
    void shouldReturn409WhenEmployeeAlreadyHasOngoingContract() throws Exception {
        when(contractService.create(any(ContractRequestDTO.class)))
                .thenThrow(new ConflictException("Cet employé a déjà un contrat en cours"));

        mockMvc.perform(post("/api/contracts")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isConflict());
    }

    // Teste la création d'un contrat CDD sans date de fin -> doit retourner 409
    @Test
    void shouldReturn409WhenCddHasNoEndDate() throws Exception {
        requestDTO.setType(ContractType.CDD);
        requestDTO.setEndDate(null);

        when(contractService.create(any(ContractRequestDTO.class)))
                .thenThrow(new ConflictException("Un contrat CDD ou STAGE doit avoir une date de fin"));

        mockMvc.perform(post("/api/contracts")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isConflict());
    }

    // Teste la terminaison d'un contrat en cours -> doit retourner 200
    @Test
    void shouldReturn200WhenTerminatingContract() throws Exception {
        when(contractService.terminate(1L)).thenReturn(contractDTO);

        mockMvc.perform(put("/api/contracts/1/terminate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    // Teste la terminaison d'un contrat déjà terminé -> doit retourner 409
    @Test
    void shouldReturn409WhenTerminatingAlreadyTerminatedContract() throws Exception {
        when(contractService.terminate(1L))
                .thenThrow(new ConflictException("Ce contrat est déjà terminé"));

        mockMvc.perform(put("/api/contracts/1/terminate"))
                .andExpect(status().isConflict());
    }

    // Teste la récupération de l'historique des contrats d'un employé -> doit retourner 200
    @Test
    void shouldReturn200WhenGettingContractHistory() throws Exception {
        when(contractService.getHistory(1L)).thenReturn(List.of(contractDTO));

        mockMvc.perform(get("/api/contracts/employee/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("CDI"));
    }

    // Teste la récupération de l'historique pour un employé inexistant -> doit retourner 404
    @Test
    void shouldReturn404WhenEmployeeDoesNotExistForHistory() throws Exception {
        when(contractService.getHistory(99L))
                .thenThrow(new ResourceNotFoundException("Employé introuvable avec l'id : 99"));

        mockMvc.perform(get("/api/contracts/employee/99"))
                .andExpect(status().isNotFound());
    }
}