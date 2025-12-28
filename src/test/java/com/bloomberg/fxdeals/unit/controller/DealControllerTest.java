package com.bloomberg.fxdeals.unit.controller;

import com.bloomberg.fxdeals.controller.DealController;
import com.bloomberg.fxdeals.exception.GlobalExceptionHandler;
import com.bloomberg.fxdeals.model.dto.DealRequest;
import com.bloomberg.fxdeals.model.dto.DealResult;
import com.bloomberg.fxdeals.model.dto.ImportResponse;
import com.bloomberg.fxdeals.model.enums.ImportStatus;
import com.bloomberg.fxdeals.service.DealService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("DealController Tests")
class DealControllerTest {

    @Mock
    private DealService dealService;

    @InjectMocks
    private DealController dealController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(dealController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
    }

    private DealRequest createValidDealRequest(String dealId) {
        return DealRequest.builder()
                .dealUniqueId(dealId)
                .fromCurrencyCode("USD")
                .toCurrencyCode("EUR")
                .dealTimestamp(LocalDateTime.now())
                .dealAmount(new BigDecimal("1000.00"))
                .build();
    }

    @Nested
    @DisplayName("POST /api/v1/deals tests")
    class ImportDealsTests {

        @Test
        @DisplayName("Should return 200 OK when all deals are imported successfully")
        void shouldReturn200WhenAllDealsSucceed() throws Exception {
            List<DealRequest> requests = Collections.singletonList(createValidDealRequest("FX-001"));
            ImportResponse response = ImportResponse.builder()
                    .status(ImportStatus.SUCCESS)
                    .totalReceived(1)
                    .successCount(1)
                    .failedCount(0)
                    .results(Collections.singletonList(DealResult.success("FX-001")))
                    .build();

            when(dealService.importDeals(anyList())).thenReturn(response);

            mockMvc.perform(post("/api/v1/deals")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(requests)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("SUCCESS"))
                    .andExpect(jsonPath("$.totalReceived").value(1))
                    .andExpect(jsonPath("$.successCount").value(1))
                    .andExpect(jsonPath("$.failedCount").value(0));
        }

        @Test
        @DisplayName("Should return 207 Multi-Status when some deals fail")
        void shouldReturn207WhenSomeDealsFail() throws Exception {
            List<DealRequest> requests = Arrays.asList(
                    createValidDealRequest("FX-001"),
                    createValidDealRequest("FX-002")
            );
            ImportResponse response = ImportResponse.builder()
                    .status(ImportStatus.PARTIAL)
                    .totalReceived(2)
                    .successCount(1)
                    .failedCount(1)
                    .results(Arrays.asList(
                            DealResult.success("FX-001"),
                            DealResult.failed("FX-002", Collections.singletonList("Error"))
                    ))
                    .build();

            when(dealService.importDeals(anyList())).thenReturn(response);

            mockMvc.perform(post("/api/v1/deals")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(requests)))
                    .andExpect(status().isMultiStatus())
                    .andExpect(jsonPath("$.status").value("PARTIAL"));
        }

        @Test
        @DisplayName("Should return 400 Bad Request when all deals fail")
        void shouldReturn400WhenAllDealsFail() throws Exception {
            List<DealRequest> requests = Collections.singletonList(createValidDealRequest("FX-001"));
            ImportResponse response = ImportResponse.builder()
                    .status(ImportStatus.FAILED)
                    .totalReceived(1)
                    .successCount(0)
                    .failedCount(1)
                    .results(Collections.singletonList(
                            DealResult.failed("FX-001", Collections.singletonList("Validation error"))
                    ))
                    .build();

            when(dealService.importDeals(anyList())).thenReturn(response);

            mockMvc.perform(post("/api/v1/deals")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(requests)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value("FAILED"));
        }

        @Test
        @DisplayName("Should return 400 Bad Request for empty request body")
        void shouldReturn400ForEmptyRequestBody() throws Exception {
            when(dealService.importDeals(anyList())).thenReturn(ImportResponse.error("Request list cannot be empty"));

            mockMvc.perform(post("/api/v1/deals")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("[]"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Should return proper response structure for multiple deals")
        void shouldReturnProperResponseStructure() throws Exception {
            List<DealRequest> requests = Arrays.asList(
                    createValidDealRequest("FX-001"),
                    createValidDealRequest("FX-002")
            );
            List<DealResult> results = Arrays.asList(
                    DealResult.success("FX-001"),
                    DealResult.duplicate("FX-002")
            );
            ImportResponse response = ImportResponse.builder()
                    .status(ImportStatus.PARTIAL)
                    .totalReceived(2)
                    .successCount(1)
                    .failedCount(1)
                    .results(results)
                    .build();

            when(dealService.importDeals(anyList())).thenReturn(response);

            mockMvc.perform(post("/api/v1/deals")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(requests)))
                    .andExpect(jsonPath("$.results[0].dealUniqueId").value("FX-001"))
                    .andExpect(jsonPath("$.results[0].status").value("SUCCESS"))
                    .andExpect(jsonPath("$.results[1].dealUniqueId").value("FX-002"))
                    .andExpect(jsonPath("$.results[1].status").value("DUPLICATE"));
        }
    }
}


