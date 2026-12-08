package com.industrialerp.masters.service;

import com.industrialerp.masters.dto.LookupResponse;
import com.industrialerp.masters.entity.Party;
import com.industrialerp.masters.repository.LookupType;
import org.springframework.stereotype.Component;

/** Validates the lookup ids shared by customer and supplier and copies their names into the text columns. */
@Component
class PartyLookups {

    private final LookupService lookups;

    PartyLookups(LookupService lookups) {
        this.lookups = lookups;
    }

    void apply(Party party) {
        LookupResponse city = lookups.resolve(LookupType.CITIES, party.getCityId());
        party.setStateId(lookups.parentOf(city, party.getStateId(), "city"));
        LookupResponse state = lookups.resolve(LookupType.STATES, party.getStateId());
        party.setCountryId(lookups.parentOf(state, party.getCountryId(), "state"));
        LookupResponse country = lookups.resolve(LookupType.COUNTRIES, party.getCountryId());
        LookupResponse branch = lookups.resolve(LookupType.BRANCHES, party.getBranchId());
        LookupResponse user = lookups.resolve(LookupType.USERS, party.getLoginUserId());

        if (city != null) {
            party.setCity(city.name());
        }
        if (state != null) {
            party.setState(state.name());
        }
        if (country != null) {
            party.setCountry(country.name());
        }
        if (branch != null) {
            // "Branch" is also free text, so a typed value is kept.
            if (party.getBranch() == null) {
                party.setBranch(branch.name());
            }
            party.setLoginBranch(branch.name());
        }
        if (user != null) {
            party.setUsername(user.name());
        }
    }
}
