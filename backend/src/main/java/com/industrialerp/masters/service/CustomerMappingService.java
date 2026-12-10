package com.industrialerp.masters.service;

import com.industrialerp.masters.dto.CustomerMappingRequest;
import com.industrialerp.masters.dto.MappingResponse;
import com.industrialerp.masters.dto.PageResponse;
import com.industrialerp.masters.entity.ItemCustomerMapping;
import com.industrialerp.masters.exception.BadRequestException;
import com.industrialerp.masters.exception.ConflictException;
import com.industrialerp.masters.exception.NotFoundException;
import com.industrialerp.masters.repository.CustomerRepository;
import com.industrialerp.masters.repository.ItemCustomerMappingRepository;
import com.industrialerp.masters.repository.ItemRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.HashSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerMappingService {

    private final ItemCustomerMappingRepository mappings;
    private final ItemRepository items;
    private final CustomerRepository customers;
    private final EntityManager entityManager;

    CustomerMappingService(ItemCustomerMappingRepository mappings, ItemRepository items, CustomerRepository customers,
            EntityManager entityManager) {
        this.mappings = mappings;
        this.items = items;
        this.customers = customers;
        this.entityManager = entityManager;
    }

    public PageResponse<MappingResponse> search(Integer itemId, Integer customerId, String q, int page, int size) {
        return PageResponse.of(mappings.search(itemId, customerId, Paging.term(q), Paging.of(page, size)), m -> m);
    }

    @Transactional
    public MappingResponse create(CustomerMappingRequest request) {
        if (!items.existsById(request.itemId())) {
            throw new BadRequestException("Unknown item id " + request.itemId() + ".");
        }
        if (!customers.existsById(request.customerId())) {
            throw new BadRequestException("Unknown customer id " + request.customerId() + ".");
        }
        if (mappings.existsByItemIdAndCustomerId(request.itemId(), request.customerId())) {
            throw new ConflictException("This customer is already mapped to the item.");
        }
        bumpVersion(request.itemId());
        var saved = mappings.saveAndFlush(new ItemCustomerMapping(request.itemId(), request.customerId()));
        return mappings.view(saved.getId());
    }

    @Transactional
    public void delete(Integer id) {
        var mapping = mappings.findById(id)
                .orElseThrow(() -> new NotFoundException("Customer mapping " + id + " not found."));
        bumpVersion(mapping.getItemId());
        mappings.delete(mapping);
    }

    /** So that an item form opened before this change cannot save over it. */
    private void bumpVersion(Integer itemId) {
        entityManager.lock(items.getReferenceById(itemId), LockModeType.PESSIMISTIC_FORCE_INCREMENT);
    }

    /**
     * Makes the item's customer list match the given ids, keeping existing rows. Null leaves it unchanged.
     * Runs inside the caller's transaction, so a failure also rolls back the item.
     */
    @Transactional
    public void replaceForItem(Integer itemId, List<Integer> customerIds) {
        if (customerIds == null) {
            return;
        }
        var wanted = new HashSet<>(customerIds);
        if (wanted.size() != customerIds.size()) {
            throw new ConflictException("The same customer was added more than once.");
        }
        if (customers.findAllById(wanted).size() != wanted.size()) {
            throw new BadRequestException("One or more customer ids do not exist.");
        }
        var existing = mappings.findByItemId(itemId);
        mappings.deleteAll(existing.stream().filter(m -> !wanted.contains(m.getCustomerId())).toList());
        var present = existing.stream().map(ItemCustomerMapping::getCustomerId).toList();
        mappings.saveAll(customerIds.stream()
                .filter(id -> !present.contains(id))
                .map(id -> new ItemCustomerMapping(itemId, id))
                .toList());
        mappings.flush();
    }
}
