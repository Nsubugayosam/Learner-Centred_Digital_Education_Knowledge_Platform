package com.nilechainlabs.learning.goal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Owner IDs are deliberately not accepted from the browser. */
public record CreateGoalRequest(
    @NotBlank @Size(max = 200) String title,
    @Size(max = 4000) String description,
    LocalDate targetDate) {}
