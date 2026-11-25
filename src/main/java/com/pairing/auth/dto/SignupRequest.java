package com.pairing.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank
        @Pattern(regexp = "^[a-zA-Z0-9]{4,30}$", message = "영문/숫자 4~30자")
        String loginId,

        @NotBlank
        @Size(min = 8, max = 50, message = "8~50자")
        String password,

        @NotBlank
        @Size(min = 2, max = 30, message = "2~30자")
        String nickname,

        @Email
        @Size(max = 100)
        String email
) {
}
