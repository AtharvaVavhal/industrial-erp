package com.industrialerp.masters.service;

import com.industrialerp.masters.dto.SupplierMappingRequest;
import com.industrialerp.masters.dto.MappingResponse;
import com.industrialerp.masters.dto.PageResponse;
import com.industrialerp.masters.entity.ItemSupplierMapping;
import com.industrialerp.masters.exception.BadRequestException;
import com.industrialerp.masters.exception.ConflictException;
import com.industrialerp.masters.exception.NotFoundException;
import com.industrialerp.masters.repository.SupplierRepository;
import com.industrialerp.masters.repository.ItemSupplierMappingRepository;
import com.industrialerp.masters.repository.ItemRepository;
import java.util.HashSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SupplierMappingService {

    private final ItemSupplierMappingRepository mappings;
    private final ItemRepository items;
    private final SupplierRepository suppliers;

    SupplierMappingService(ItemSupplierMappingRepository mappings, ItemRepository items, SupplierRepository suppliers) {
        this.mappings = mappings;
        this.items = items;
        this.suppliers = suppliers;
    }

    public PageResponse<MappingResponse> search(Integer itemId, Integer supplierId, String q, int page, int size) {
        return PageResponse.of(mappings.search(itemId, supplierId, Paging.term(q), Paging.of(page, size)), m -> m);
    }

    @Transactional
    public MappingResponse create(SupplierMappingRequest request) {
        if (!items.existsById(request.itemId())) {
            throw new BadRequestException("Unknown item id " + request.itemId() + ".");
        }
        if (!suppliers.existsById(request.supplierId())) {
            throw new BadRequestException("Unknown supplier id " + request.supplierId() + ".");
        }
        if (mappings.existsByItemIdAndSupplierId(request.itemId(), request.supplierId())) {
            throw new ConflictException("This supplier is already mapped to the item.");
        }
        var saved = mappings.saveAndFlush(new ItemSupplierMapping(request.itemId(), request.supplierId()));
        return mappings.view(saved.getId());
    }

    @Transactional
    public void delete(Integer id) {
        mappings.delete(mappings.findById(id)
                .orElseThrow(() -> new NotFoundException("Supplier mapping " + id + " not found.")));
    }

    /**
     * Makes the item's supplier list match the given ids, keeping existing rows. Null leaves it unchanged.
     * Runs inside the caller's transaction, so a failure also rolls back the item.
     */
    @Transactional
    public void replaceForItem(Integer itemId, List<Integer> supplierIds) {
        if (supplierIds == null) {
            return;
        }
        var wanted = new HashSet<>(supplierIds);
        if (wanted.size() != supplierIds.size()) {
            throw new ConflictException("The same supplier was added more than once.");
        }
        if (suppliers.findAllById(wanted).size() != wanted.size()) {
            throw new BadRequestException("One or more supplier ids do not exist.");
        }
        var existing = mappings.findByItemId(itemId);
        mappings.deleteAll(existing.stream().filter(m -> !wanted.contains(m.getSupplierId())).toList());
        var present = existing.stream().map(ItemSupplierMapping::getSupplierId).toList();
        mappings.saveAll(supplierIds.stream()
                .filter(id -> !present.contains(id))
                .map(id -> new ItemSupplierMapping(itemId, id))
                .toList());
        mappings.flush();
    }
}
