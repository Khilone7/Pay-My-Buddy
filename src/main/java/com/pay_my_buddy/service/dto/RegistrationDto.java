package com.pay_my_buddy.service.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistrationDto(@NotBlank @Size(min=3,max=15) String username,
                              @NotBlank @Email String email,
                              @NotBlank @Size(min=3,max=30) String password) {
}
