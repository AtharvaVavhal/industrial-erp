package com.industrialerp.masters.controller;

import com.industrialerp.masters.dto.LookupRequest;
import com.industrialerp.masters.dto.LookupResponse;
import com.industrialerp.masters.service.LookupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Lookups")
@RestController
@RequestMapping("/api/lookups/{type}")
public class LookupController {

    private static final String TYPES = "type: countries, states, cities, branches, users, categories, "
            + "sub-categories, manufacturers, colours, units, customer-types, supplier-types, consignees";

    private final LookupService service;

    public LookupController(LookupService service) {
        this.service = service;
    }

    @Operation(summary = "List dropdown values", description = TYPES)
    @GetMapping
    public List<LookupResponse> list(@PathVariable String type, @RequestParam(required = false) Integer parentId) {
        return service.list(type, parentId);
    }

    @Operation(summary = "Add a dropdown value", description = TYPES)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LookupResponse create(@PathVariable String type, @Valid @RequestBody LookupRequest request) {
        return service.create(type, request);
    }
}
