package com.bloomberg.fxdeals.service;

import com.bloomberg.fxdeals.model.dto.DealRequest;
import com.bloomberg.fxdeals.model.dto.ImportResponse;

import java.util.List;

public interface DealService {
    ImportResponse importDeals(List<DealRequest> dealRequests);
}
