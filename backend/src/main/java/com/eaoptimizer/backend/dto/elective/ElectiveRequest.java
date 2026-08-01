package com.eaoptimizer.backend.dto.elective;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Create/update payload for an elective. ADMIN can create/edit any; FACULTY can create/edit their own. */
public record ElectiveRequest(
        @NotBlank(message = "Title is required")
        String title,

        String description,

        @NotBlank(message = "Department is required")
        String department,

        @NotBlank(message = "Course code is required")
        String courseCode,

        /** OE set name this elective belongs to (e.g. \"OE-1\"). */
        @NotBlank(message = "OE set is required")
        String oeSet,

        @NotNull(message = "Capacity is required")
        @Min(value = 1, message = "Capacity must be at least 1")
        Integer capacity,

        /**
         * Only meaningful when an ADMIN submits this request. Ignored for FACULTY actors
         * (auto-assigned to themselves). See ElectiveService.create/update.
         */
        Long facultyId,
        String electiveType,
        Integer semester
) {
}
