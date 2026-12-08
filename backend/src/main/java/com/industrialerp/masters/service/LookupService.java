package com.industrialerp.masters.service;

import com.industrialerp.masters.dto.LookupRequest;
import com.industrialerp.masters.dto.LookupResponse;
import com.industrialerp.masters.exception.BadRequestException;
import com.industrialerp.masters.exception.ConflictException;
import com.industrialerp.masters.exception.NotFoundException;
import com.industrialerp.masters.repository.LookupRepository;
import com.industrialerp.masters.repository.LookupType;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LookupService {

    private final LookupRepository lookups;

    public LookupService(LookupRepository lookups) {
        this.lookups = lookups;
    }

    public List<LookupResponse> list(String path, Integer parentId) {
        return lookups.findAll(type(path), parentId);
    }

    @Transactional
    public LookupResponse create(String path, LookupRequest request) {
        LookupType type = type(path);
        if (request.name().length() > type.maxLength()) {
            throw new BadRequestException("name must be at most " + type.maxLength() + " characters.");
        }
        Integer parentId = null;
        if (type.parent() != null) {
            if (request.parentId() == null) {
                throw new BadRequestException("parentId is required for " + path + ".");
            }
            parentId = require(type.parent(), request.parentId()).id();
        }
        if (lookups.exists(type, request.name(), parentId)) {
            throw new ConflictException("'" + request.name() + "' already exists in " + path + ".");
        }
        return new LookupResponse(lookups.insert(type, request.name(), parentId), request.name(), parentId);
    }

    /** Resolves a referenced id, rejecting unknown ones. Returns null when no id was given. */
    public LookupResponse resolve(LookupType type, Integer id) {
        return id == null ? null : require(type, id);
    }

    /** Resolves a parent/child pair; a missing parent is taken from the child, a mismatch is rejected. */
    public Integer parentOf(LookupResponse child, Integer parentId, String childName) {
        if (child == null) {
            return parentId;
        }
        if (parentId != null && !Objects.equals(parentId, child.parentId())) {
            throw new BadRequestException("The selected " + childName + " does not belong to the selected parent.");
        }
        return child.parentId();
    }

    private LookupResponse require(LookupType type, Integer id) {
        return lookups.findById(type, id)
                .orElseThrow(() -> new BadRequestException("Unknown id " + id + " for " + type.path() + "."));
    }

    private static LookupType type(String path) {
        return LookupType.fromPath(path)
                .orElseThrow(() -> new NotFoundException("Unknown lookup type '" + path + "'."));
    }
}
