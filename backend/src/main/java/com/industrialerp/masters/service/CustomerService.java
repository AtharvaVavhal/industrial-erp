package com.industrialerp.masters.service;

import com.industrialerp.masters.dto.Option;
import com.industrialerp.masters.dto.PageResponse;
import com.industrialerp.masters.dto.CustomerRequest;
import com.industrialerp.masters.dto.CustomerResponse;
import com.industrialerp.masters.entity.Customer;
import com.industrialerp.masters.exception.ConflictException;
import com.industrialerp.masters.exception.NotFoundException;
import com.industrialerp.masters.mapper.RequestMapper;
import com.industrialerp.masters.repository.ItemCustomerMappingRepository;
import com.industrialerp.masters.repository.LookupType;
import com.industrialerp.masters.repository.CustomerRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerService {

    private final CustomerRepository customers;
    private final ItemCustomerMappingRepository mappings;
    private final LookupService lookups;
    private final PartyLookups partyLookups;

    CustomerService(CustomerRepository customers, ItemCustomerMappingRepository mappings, LookupService lookups,
            PartyLookups partyLookups) {
        this.customers = customers;
        this.mappings = mappings;
        this.lookups = lookups;
        this.partyLookups = partyLookups;
    }

    public PageResponse<CustomerResponse> search(String q, int page, int size) {
        String term = Paging.term(q);
        return PageResponse.of(customers.findByCustCodeContainingIgnoreCaseOrCustNameContainingIgnoreCase(
                term, term, Paging.of(page, size, Sort.by("custCode"))), CustomerResponse::from);
    }

    public List<Option> options() {
        return customers.options();
    }

    public CustomerResponse get(Integer id) {
        return CustomerResponse.from(find(id));
    }

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        if (customers.existsByCustCodeIgnoreCase(request.custCode())) {
            throw duplicate(request.custCode());
        }
        return save(request, new Customer());
    }

    @Transactional
    public CustomerResponse update(Integer id, CustomerRequest request) {
        Customer customer = find(id);
        Versions.requireCurrent(request.version(), customer.getVersion());
        if (customers.existsByCustCodeIgnoreCaseAndIdNot(request.custCode(), id)) {
            throw duplicate(request.custCode());
        }
        return save(request, customer);
    }

    @Transactional
    public void delete(Integer id) {
        Customer customer = find(id);
        long mapped = mappings.countByCustomerId(id);
        if (mapped > 0) {
            throw new ConflictException("Customer is mapped to " + mapped + " item(s). Remove the mappings first.");
        }
        customers.delete(customer);
    }

    private CustomerResponse save(CustomerRequest request, Customer customer) {
        var previous = PartyLookups.Previous.of(customer);
        RequestMapper.apply(request, customer);
        partyLookups.apply(customer, previous);
        lookups.resolve(LookupType.CUSTOMER_TYPES, customer.getCustomerTypeId());
        lookups.resolve(LookupType.CONSIGNEES, customer.getConsigneeId());
        return CustomerResponse.from(customers.saveAndFlush(customer));
    }

    private Customer find(Integer id) {
        return customers.findById(id).orElseThrow(() -> new NotFoundException("Customer " + id + " not found."));
    }

    private static ConflictException duplicate(String code) {
        return new ConflictException("Customer code '" + code + "' already exists.");
    }
}
