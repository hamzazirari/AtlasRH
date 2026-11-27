package com.atlasrh.atlasrh_api.controller;

import com.atlasrh.atlasrh_api.dto.LeaveDecisionDTO;
import com.atlasrh.atlasrh_api.dto.LeaveRequestDTO;
import com.atlasrh.atlasrh_api.enums.LeaveStatus;
import com.atlasrh.atlasrh_api.exception.ConflictException;
import com.atlasrh.atlasrh_api.exception.ResourceNotFoundException;
import com.atlasrh.atlasrh_api.service.LeaveRequestService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(LeaveRequestController.class)
class LeaveRequestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LeaveRequestService leaveRequestService;

    @Autowired
    private ObjectMapper objectMapper;

    private LeaveRequestDTO leaveRequestDTO;

    @BeforeEach
    void setUp() {
        leaveRequestDTO = LeaveRequestDTO.builder()
                .id(1L)
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2026, 12, 5))
                .workingDays(5)
                .status(LeaveStatus.EN_ATTENTE)
                .employeeId(2L)
                .employeeFullName("Sophie Martin")
                .leaveTypeId(1L)
                .leaveTypeName("ANNUEL")
                .build();
    }

    // Teste la récupération des demandes en attente pour un manager -> doit retourner 200 avec la liste
    @Test
    void shouldReturn200WhenGettingPendingRequestsForManager() throws Exception {
        when(leaveRequestService.getPendingForManager(1L)).thenReturn(List.of(leaveRequestDTO));

        mockMvc.perform(get("/api/leave-requests/manager/1/pending"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("EN_ATTENTE"))
                .andExpect(jsonPath("$[0].employeeFullName").value("Sophie Martin"));
    }

    // Teste la récupération des demandes pour un manager inexistant -> doit retourner 404
    @Test
    void shouldReturn404WhenManagerDoesNotExist() throws Exception {
        when(leaveRequestService.getPendingForManager(99L))
                .thenThrow(new ResourceNotFoundException("Manager introuvable avec l'id : 99"));

        mockMvc.perform(get("/api/leave-requests/manager/99/pending"))
                .andExpect(status().isNotFound());
    }

    // Teste l'approbation d'une demande EN_ATTENTE -> doit retourner 200
    @Test
    void shouldReturn200WhenApprovingPendingRequest() throws Exception {
        leaveRequestDTO.setStatus(LeaveStatus.APPROUVEE);
        when(leaveRequestService.approve(1L)).thenReturn(leaveRequestDTO);

        mockMvc.perform(put("/api/leave-requests/1/approve"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROUVEE"));
    }

    // Teste l'approbation d'une demande déjà traitée -> doit retourner 409
    @Test
    void shouldReturn409WhenApprovingAlreadyProcessedRequest() throws Exception {
        when(leaveRequestService.approve(1L))
                .thenThrow(new ConflictException("Seule une demande EN_ATTENTE peut être traitée"));

        mockMvc.perform(put("/api/leave-requests/1/approve"))
                .andExpect(status().isConflict());
    }

    // Teste le refus d'une demande avec un commentaire valide -> doit retourner 200
    @Test
    void shouldReturn200WhenRefusingWithValidComment() throws Exception {
        LeaveDecisionDTO decision = LeaveDecisionDTO.builder()
                .comment("Trop de monde en congé")
                .build();

        leaveRequestDTO.setStatus(LeaveStatus.REFUSEE);
        when(leaveRequestService.refuse(eq(1L), any(LeaveDecisionDTO.class)))
                .thenReturn(leaveRequestDTO);

        mockMvc.perform(put("/api/leave-requests/1/refuse")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(decision)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUSEE"));
    }

    // Teste le refus d'une demande sans commentaire -> doit retourner 409
    @Test
    void shouldReturn409WhenRefusingWithoutComment() throws Exception {
        LeaveDecisionDTO decision = LeaveDecisionDTO.builder()
                .comment("")
                .build();

        when(leaveRequestService.refuse(eq(1L), any(LeaveDecisionDTO.class)))
                .thenThrow(new ConflictException("Un commentaire est obligatoire pour refuser"));

        mockMvc.perform(put("/api/leave-requests/1/refuse")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(decision)))
                .andExpect(status().isConflict());
    }

    // Teste le refus d'une demande inexistante -> doit retourner 404
    @Test
    void shouldReturn404WhenRefusingNonExistentRequest() throws Exception {
        LeaveDecisionDTO decision = LeaveDecisionDTO.builder()
                .comment("Un commentaire valide")
                .build();

        when(leaveRequestService.refuse(eq(99L), any(LeaveDecisionDTO.class)))
                .thenThrow(new ResourceNotFoundException("Demande introuvable avec l'id : 99"));

        mockMvc.perform(put("/api/leave-requests/99/refuse")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(decision)))
                .andExpect(status().isNotFound());
    }
}