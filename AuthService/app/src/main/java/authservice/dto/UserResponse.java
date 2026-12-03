package authservice.dto;

import authservice.service.CustomUserDetails;

import java.util.Set;

public record UserResponse(String userId, String username, Set<String> roles) {

    public static UserResponse from(CustomUserDetails user) {
        return new UserResponse(user.getUserId(), user.getUsername(), user.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .collect(java.util.stream.Collectors.toUnmodifiableSet()));
    }
}
