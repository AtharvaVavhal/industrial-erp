package com.industrialerp.masters.controller;

import com.industrialerp.masters.dto.CustomerMappingRequest;
import com.industrialerp.masters.dto.MappingResponse;
import com.industrialerp.masters.dto.PageResponse;
import com.industrialerp.masters.service.CustomerMappingService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Item-Customer Mapping")
@RestController
@RequestMapping("/api/mappings/customers")
public class CustomerMappingController {

    private final CustomerMappingService service;

    public CustomerMappingController(CustomerMappingService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<MappingResponse> search(@RequestParam(required = false) Integer itemId,
            @RequestParam(required = false) Integer customerId, @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.search(itemId, customerId, q, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MappingResponse create(@Valid @RequestBody CustomerMappingRequest request) {
        return service.create(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }
}
