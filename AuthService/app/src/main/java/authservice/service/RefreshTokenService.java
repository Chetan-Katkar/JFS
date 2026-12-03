package authservice.service;

import authservice.entities.RefreshToken;
import authservice.entities.UserInfo;
import authservice.exception.InvalidRefreshTokenException;
import authservice.repository.RefreshTokenRepository;
import authservice.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final Duration refreshTokenTtl;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            @Value("${security.jwt.refresh-token-ttl:P7D}") Duration refreshTokenTtl
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.refreshTokenTtl = refreshTokenTtl;
    }

    @Transactional
    public String issueFor(String username) {
        UserInfo user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new InvalidRefreshTokenException());
        String rawToken = newRawToken();
        refreshTokenRepository.save(new RefreshToken(hash(rawToken), user, Instant.now().plus(refreshTokenTtl)));
        return rawToken;
    }

    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public RotatedToken rotate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidRefreshTokenException();
        }

        String tokenHash = hash(rawToken);
        RefreshToken storedToken = refreshTokenRepository.findByTokenHashForUpdate(tokenHash)
                .orElseThrow(InvalidRefreshTokenException::new);
        if (!storedToken.getExpiresAt().isAfter(Instant.now())) {
            refreshTokenRepository.delete(storedToken);
            throw new InvalidRefreshTokenException();
        }

        String username = storedToken.getUserInfo().getUsername();
        refreshTokenRepository.delete(storedToken);

        String replacement = newRawToken();
        refreshTokenRepository.save(new RefreshToken(
                hash(replacement), storedToken.getUserInfo(), Instant.now().plus(refreshTokenTtl)));
        return new RotatedToken(username, replacement);
    }

    @Transactional
    public void revoke(String rawToken, String username) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHashForUpdate(hash(rawToken)).ifPresent(storedToken -> {
            if (storedToken.getUserInfo().getUsername().equals(username)) {
                refreshTokenRepository.delete(storedToken);
            }
        });
    }

    private String newRawToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is not available", impossible);
        }
    }

    public record RotatedToken(String username, String rawToken) {
    }
}
