package com.industrialerp.masters.service;

import com.industrialerp.masters.export.XlsxWorkbook;
import com.industrialerp.masters.export.XlsxWorkbook.Sheet;
import com.industrialerp.masters.repository.MasterExportRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
// All item and mapping sheets see the same MySQL snapshot, even during concurrent edits.
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class MasterExportService {
    private final MasterExportRepository repository;

    public MasterExportService(MasterExportRepository repository) {
        this.repository = repository;
    }

    public byte[] items(String q) {
        String term = Paging.term(q);
        return XlsxWorkbook.write(List.of(
                new Sheet("Item Master", repository.items(term)),
                new Sheet("Customer Mappings", repository.customerMappings(term)),
                new Sheet("Supplier Mappings", repository.supplierMappings(term))));
    }

    public byte[] customers(String q) {
        return XlsxWorkbook.write(List.of(new Sheet("Customer Master", repository.customers(Paging.term(q)))));
    }

    public byte[] suppliers(String q) {
        return XlsxWorkbook.write(List.of(new Sheet("Supplier Master", repository.suppliers(Paging.term(q)))));
    }
}
