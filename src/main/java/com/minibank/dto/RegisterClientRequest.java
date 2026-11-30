package com.minibank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterClientRequest(
        @NotBlank(message = "The name can not be empty")
        @Size(max = 64, message = "The name must not exceed 255 characters")
        String name,

        @NotBlank(message = "The email can not be empty")
        @Size(max = 64, message = "The email must not exceed 255 characters")
        String email) {
}
