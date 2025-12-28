package com.bloomberg.fxdeals.model.dto;

import com.bloomberg.fxdeals.model.enums.DealStatus;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class DealResult {
    private final String dealUniqueId;
    private final DealStatus status;
    private final List<String> errors;

    public static DealResult success(String dealUniqueId) {
        return DealResult.builder().dealUniqueId(dealUniqueId).status(DealStatus.SUCCESS).build();
    }

    public static DealResult failed(String dealUniqueId, List<String> errors) {
        return DealResult.builder().dealUniqueId(dealUniqueId).status(DealStatus.FAILED).errors(errors).build();
    }

    public static DealResult duplicate(String dealUniqueId) {
        return DealResult.builder().dealUniqueId(dealUniqueId).status(DealStatus.DUPLICATE)
                .errors(List.of("Deal with this ID already exists")).build();
    }
}
