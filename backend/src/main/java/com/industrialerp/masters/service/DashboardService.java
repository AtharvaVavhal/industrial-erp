package com.industrialerp.masters.service;

import com.industrialerp.masters.dto.DashboardSummary;
import com.industrialerp.masters.repository.CustomerRepository;
import com.industrialerp.masters.repository.ItemCustomerMappingRepository;
import com.industrialerp.masters.repository.ItemRepository;
import com.industrialerp.masters.repository.ItemSupplierMappingRepository;
import com.industrialerp.masters.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final ItemRepository items;
    private final CustomerRepository customers;
    private final SupplierRepository suppliers;
    private final ItemCustomerMappingRepository customerMappings;
    private final ItemSupplierMappingRepository supplierMappings;

    DashboardService(ItemRepository items, CustomerRepository customers, SupplierRepository suppliers,
            ItemCustomerMappingRepository customerMappings, ItemSupplierMappingRepository supplierMappings) {
        this.items = items;
        this.customers = customers;
        this.suppliers = suppliers;
        this.customerMappings = customerMappings;
        this.supplierMappings = supplierMappings;
    }

    public DashboardSummary summary() {
        return new DashboardSummary(items.count(), customers.count(), suppliers.count(),
                customerMappings.count(), supplierMappings.count(),
                items.findTop5ByOrderByIdDesc().stream()
                        .map(i -> new DashboardSummary.RecentItem(
                                i.getId(), i.getItemCode(), i.getItemName(), i.getSystemEntryDate()))
                        .toList());
    }
}
