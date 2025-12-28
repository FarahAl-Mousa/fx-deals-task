package com.bloomberg.fxdeals.model.dto;

import com.bloomberg.fxdeals.model.enums.DealStatus;
import com.bloomberg.fxdeals.model.enums.ImportStatus;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ImportResponse {
    private final ImportStatus status;
    private final int totalReceived;
    private final int successCount;
    private final int failedCount;
    private final List<DealResult> results;

    public static ImportResponse fromResults(List<DealResult> results) {
        int success = (int) results.stream().filter(r -> r.getStatus() == DealStatus.SUCCESS).count();
        int failed = results.size() - success;
        ImportStatus status = failed == 0 ? ImportStatus.SUCCESS : success == 0 ? ImportStatus.FAILED : ImportStatus.PARTIAL;
        return new ImportResponse(status, results.size(), success, failed, results);
    }

    public static ImportResponse error(String message) {
        return new ImportResponse(ImportStatus.FAILED, 0, 0, 1, List.of(DealResult.failed("unknown", List.of(message))));
    }

    public static ImportResponse errors(List<String> messages) {
        return new ImportResponse(ImportStatus.FAILED, 0, 0, 1, List.of(DealResult.failed("unknown", messages)));
    }
}
