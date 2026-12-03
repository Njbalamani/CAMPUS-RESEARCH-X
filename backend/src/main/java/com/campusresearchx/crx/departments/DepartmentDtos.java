package com.campusresearchx.crx.departments;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class DepartmentDtos {

    private DepartmentDtos() {
    }

    public record Request(@NotBlank @Size(max = 150) String name,
                          @NotBlank @Size(max = 20) String code,
                          String description,
                          String email,
                          String phone,
                          String headOfDepartment,
                          boolean active) {
    }

    public record Summary(Long id, String name, String code, String description, String email, String phone,
                          String headOfDepartment, boolean active, long researcherCount) {
    }
}
