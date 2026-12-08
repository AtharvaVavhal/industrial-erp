package com.industrialerp.masters.dto;

import java.time.LocalDateTime;
import java.util.List;

public record DashboardSummary(long items, long customers, long suppliers,
        long customerMappings, long supplierMappings, List<RecentItem> recentItems) {

    public record RecentItem(Integer id, String itemCode, String itemName, LocalDateTime systemEntryDate) {
    }
}
