package com.industrialerp.masters.service;

import com.industrialerp.masters.dto.ItemRequest;
import com.industrialerp.masters.dto.ItemResponse;
import com.industrialerp.masters.dto.LookupResponse;
import com.industrialerp.masters.dto.Option;
import com.industrialerp.masters.dto.PageResponse;
import com.industrialerp.masters.entity.Item;
import com.industrialerp.masters.exception.ConflictException;
import com.industrialerp.masters.exception.NotFoundException;
import com.industrialerp.masters.mapper.RequestMapper;
import com.industrialerp.masters.repository.ItemCustomerMappingRepository;
import com.industrialerp.masters.repository.ItemRepository;
import com.industrialerp.masters.repository.ItemSupplierMappingRepository;
import com.industrialerp.masters.repository.LookupType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ItemService {

    private final ItemRepository items;
    private final ItemCustomerMappingRepository customerMappings;
    private final ItemSupplierMappingRepository supplierMappings;
    private final CustomerMappingService customerMappingService;
    private final SupplierMappingService supplierMappingService;
    private final LookupService lookups;
    private final EntityManager entityManager;

    ItemService(ItemRepository items, ItemCustomerMappingRepository customerMappings,
            ItemSupplierMappingRepository supplierMappings, CustomerMappingService customerMappingService,
            SupplierMappingService supplierMappingService, LookupService lookups, EntityManager entityManager) {
        this.items = items;
        this.customerMappings = customerMappings;
        this.supplierMappings = supplierMappings;
        this.customerMappingService = customerMappingService;
        this.supplierMappingService = supplierMappingService;
        this.lookups = lookups;
        this.entityManager = entityManager;
    }

    /** List rows do not carry mappings; fetch a single item for those. */
    public PageResponse<ItemResponse> search(String q, int page, int size) {
        String term = Paging.term(q);
        return PageResponse.of(items.findByItemCodeContainingIgnoreCaseOrItemNameContainingIgnoreCase(
                term, term, Paging.of(page, size, Sort.by("itemCode"))),
                item -> ItemResponse.from(item, null, null));
    }

    public List<Option> options() {
        return items.options();
    }

    public ItemResponse get(Integer id) {
        return detail(find(id));
    }

    @Transactional
    public ItemResponse create(ItemRequest request) {
        if (items.existsByItemCodeIgnoreCase(request.itemCode())) {
            throw duplicate(request.itemCode());
        }
        return save(request, new Item());
    }

    @Transactional
    public ItemResponse update(Integer id, ItemRequest request) {
        Item item = find(id);
        Versions.requireCurrent(request.version(), item.getVersion());
        // Forced, because a change to the mappings alone does not touch the item row. It also locks
        // the row, so a save running at the same time fails instead of overwriting this one.
        entityManager.lock(item, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
        if (items.existsByItemCodeIgnoreCaseAndIdNot(request.itemCode(), id)) {
            throw duplicate(request.itemCode());
        }
        return save(request, item);
    }

    /** Mappings are removed by the database cascade. */
    @Transactional
    public void delete(Integer id) {
        items.delete(find(id));
    }

    private ItemResponse save(ItemRequest request, Item item) {
        RequestMapper.apply(request, item);
        applyLookups(item);
        Item saved = items.saveAndFlush(item);
        customerMappingService.replaceForItem(saved.getId(), request.customerIds());
        supplierMappingService.replaceForItem(saved.getId(), request.supplierIds());
        return detail(saved);
    }

    private void applyLookups(Item item) {
        LookupResponse subCategory = lookups.resolve(LookupType.SUB_CATEGORIES, item.getSubCategoryId());
        item.setCategoryId(lookups.parentOf(subCategory, item.getCategoryId(), "sub-category"));
        lookups.resolve(LookupType.CATEGORIES, item.getCategoryId());
        lookups.resolve(LookupType.MANUFACTURERS, item.getManufacturerId());

        LookupResponse colour = lookups.resolve(LookupType.COLOURS, item.getColourId());
        if (colour != null) {
            item.setColor(colour.name());
        }
        LookupResponse unit = lookups.resolve(LookupType.UNITS, item.getUnitId());
        if (unit != null) {
            item.setUom(unit.name());
        }
        LookupResponse user = lookups.resolve(LookupType.USERS, item.getUserId());
        if (user != null) {
            item.setUsername(user.name());
        }
        LookupResponse branch = lookups.resolve(LookupType.BRANCHES, item.getBranchId());
        if (branch != null) {
            item.setLoginBranch(branch.name());
        }
    }

    private ItemResponse detail(Item item) {
        return ItemResponse.from(item, customerMappings.partnersOf(item.getId()),
                supplierMappings.partnersOf(item.getId()));
    }

    private Item find(Integer id) {
        return items.findById(id).orElseThrow(() -> new NotFoundException("Item " + id + " not found."));
    }

    private static ConflictException duplicate(String code) {
        return new ConflictException("Item code '" + code + "' already exists.");
    }
}
