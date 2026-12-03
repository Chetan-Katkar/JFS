package authservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank
        @Size(min = 3, max = 50)
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "may contain letters, numbers, dots, underscores, and hyphens")
        String username,

        @NotBlank
        @Size(min = 8, max = 72)
        String password
) {
}
