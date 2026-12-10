package com.industrialerp.masters.service;

import com.industrialerp.masters.exception.BadRequestException;
import com.industrialerp.masters.exception.ConflictException;

final class Versions {

    static final String STALE = "Someone else changed this record after you opened it. "
            + "Your changes were not saved. Reload the page and make them again.";

    private Versions() {
    }

    static void requireCurrent(Integer expected, int actual) {
        if (expected == null) {
            throw new BadRequestException("version is required when updating a record.");
        }
        if (expected != actual) {
            throw new ConflictException(STALE);
        }
    }
}
