package authservice.service;

import authservice.dto.LoginRequest;
import authservice.dto.SignupRequest;
import authservice.dto.TokenResponse;
import authservice.entities.UserInfo;
import authservice.entities.UserRoles;
import authservice.exception.UsernameAlreadyExistsException;
import authservice.repository.UserRepository;
import authservice.repository.UserRoleRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthenticationService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final JwtService jwtService;

    public AuthenticationService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            UserRoleRepository userRoleRepository,
            PasswordEncoder passwordEncoder,
            RefreshTokenService refreshTokenService,
            JwtService jwtService
    ) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
        this.jwtService = jwtService;
    }

    @Value("${security.jwt.access-token-ttl:PT15M}")
    private java.time.Duration accessTokenTtl;

    @Transactional
    public TokenResponse signup(SignupRequest request) {
        String username = normalizeUsername(request.username());
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password must be no longer than 72 UTF-8 bytes");
        }
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new UsernameAlreadyExistsException();
        }

        UserRoles userRole = userRoleRepository.findByNameIgnoreCase("ROLE_USER")
                .orElseThrow(() -> new IllegalStateException("Default USER role has not been initialized"));
        UserInfo user = new UserInfo();
        user.setUserId(UUID.randomUUID().toString());
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.getRoles().add(userRole);
        UserInfo savedUser = userRepository.saveAndFlush(user);
        return issueTokens(savedUser.getUsername());
    }

    public TokenResponse login(LoginRequest request) {
        String username = normalizeUsername(request.username());
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, request.password()));
        return issueTokens(authentication.getName());
    }

    public TokenResponse refresh(String rawRefreshToken) {
        RefreshTokenService.RotatedToken rotated = refreshTokenService.rotate(rawRefreshToken);
        return createTokenResponse(rotated.username(), rotated.rawToken());
    }

    public void logout(String username, String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken, username);
    }

    private TokenResponse issueTokens(String username) {
        return createTokenResponse(username, refreshTokenService.issueFor(username));
    }

    private TokenResponse createTokenResponse(String username, String refreshToken) {
        return new TokenResponse(jwtService.generateAccessToken(username), refreshToken, "Bearer", accessTokenTtl.toSeconds());
    }

    private String normalizeUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }
}
