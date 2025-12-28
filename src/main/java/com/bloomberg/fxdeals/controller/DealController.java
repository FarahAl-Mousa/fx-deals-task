package com.bloomberg.fxdeals.controller;

import com.bloomberg.fxdeals.model.dto.DealRequest;
import com.bloomberg.fxdeals.model.dto.ImportResponse;
import com.bloomberg.fxdeals.service.DealService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/deals")
public class DealController {

    private final DealService dealService;

    @PostMapping
    public ResponseEntity<ImportResponse> importDeals(@RequestBody List<DealRequest> requests) {
        log.info("Received import request with {} deals", requests.size());
        ImportResponse response = dealService.importDeals(requests);
        if (response.getFailedCount() > 0) {
            log.warn("Import request resulted in {} failures", response.getFailedCount());
        }
        log.info("Import request processed - Status: {}, Success: {}, Failed: {}", 
                 response.getStatus(), response.getSuccessCount(), response.getFailedCount());
        return ResponseEntity.status(response.getStatus().httpStatus()).body(response);
    }
}
