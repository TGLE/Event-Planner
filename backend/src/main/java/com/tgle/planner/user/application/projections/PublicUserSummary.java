package com.tgle.planner.user.application.projections;

import com.fasterxml.jackson.annotation.JsonIgnore;

public record PublicUserSummary(
        Long publicId,
        String firstName,
        String lastName
) {

    @JsonIgnore
    public String getFullName() {
        return firstName + " " + lastName;
    }
}
