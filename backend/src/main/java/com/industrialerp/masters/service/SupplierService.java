package com.industrialerp.masters.service;

import com.industrialerp.masters.dto.Option;
import com.industrialerp.masters.dto.PageResponse;
import com.industrialerp.masters.dto.SupplierRequest;
import com.industrialerp.masters.dto.SupplierResponse;
import com.industrialerp.masters.entity.Supplier;
import com.industrialerp.masters.exception.ConflictException;
import com.industrialerp.masters.exception.NotFoundException;
import com.industrialerp.masters.mapper.RequestMapper;
import com.industrialerp.masters.repository.ItemSupplierMappingRepository;
import com.industrialerp.masters.repository.LookupType;
import com.industrialerp.masters.repository.SupplierRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SupplierService {

    private final SupplierRepository suppliers;
    private final ItemSupplierMappingRepository mappings;
    private final LookupService lookups;
    private final PartyLookups partyLookups;

    SupplierService(SupplierRepository suppliers, ItemSupplierMappingRepository mappings, LookupService lookups,
            PartyLookups partyLookups) {
        this.suppliers = suppliers;
        this.mappings = mappings;
        this.lookups = lookups;
        this.partyLookups = partyLookups;
    }

    public PageResponse<SupplierResponse> search(String q, int page, int size) {
        String term = Paging.term(q);
        return PageResponse.of(suppliers.findBySuppCodeContainingIgnoreCaseOrSuppNameContainingIgnoreCase(
                term, term, Paging.of(page, size, Sort.by("suppCode"))), SupplierResponse::from);
    }

    public List<Option> options() {
        return suppliers.options();
    }

    public SupplierResponse get(Integer id) {
        return SupplierResponse.from(find(id));
    }

    @Transactional
    public SupplierResponse create(SupplierRequest request) {
        if (suppliers.existsBySuppCodeIgnoreCase(request.suppCode())) {
            throw duplicate(request.suppCode());
        }
        return save(request, new Supplier());
    }

    @Transactional
    public SupplierResponse update(Integer id, SupplierRequest request) {
        Supplier supplier = find(id);
        Versions.requireCurrent(request.version(), supplier.getVersion());
        if (suppliers.existsBySuppCodeIgnoreCaseAndIdNot(request.suppCode(), id)) {
            throw duplicate(request.suppCode());
        }
        return save(request, supplier);
    }

    @Transactional
    public void delete(Integer id) {
        Supplier supplier = find(id);
        long mapped = mappings.countBySupplierId(id);
        if (mapped > 0) {
            throw new ConflictException("Supplier is mapped to " + mapped + " item(s). Remove the mappings first.");
        }
        suppliers.delete(supplier);
    }

    private SupplierResponse save(SupplierRequest request, Supplier supplier) {
        var previous = PartyLookups.Previous.of(supplier);
        RequestMapper.apply(request, supplier);
        partyLookups.apply(supplier, previous);
        lookups.resolve(LookupType.SUPPLIER_TYPES, supplier.getSuppTypeId());
        return SupplierResponse.from(suppliers.saveAndFlush(supplier));
    }

    private Supplier find(Integer id) {
        return suppliers.findById(id).orElseThrow(() -> new NotFoundException("Supplier " + id + " not found."));
    }

    private static ConflictException duplicate(String code) {
        return new ConflictException("Supplier code '" + code + "' already exists.");
    }
}
