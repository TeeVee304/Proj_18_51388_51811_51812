package STCSM.toolmanager.security;

import STCSM.toolmanager.model.RevokedToken;
import STCSM.toolmanager.repository.RevokedTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class TokenRevocationService {

    private static final Logger log = LoggerFactory.getLogger(TokenRevocationService.class);

    private final RevokedTokenRepository repository;
    private final JwtService jwtService;

    public TokenRevocationService(RevokedTokenRepository repository, JwtService jwtService) {
        this.repository = repository;
        this.jwtService = jwtService;
    }

    @Transactional
    public void revoke(String token) {
        try {
            String jti = jwtService.extractJti(token);
            if (jti == null || jti.isBlank()) {
                return;
            }
            Instant expiresAt = jwtService.extractExpirationInstant(token);
            repository.save(new RevokedToken(jti, expiresAt));
        } catch (io.jsonwebtoken.security.SignatureException | io.jsonwebtoken.ExpiredJwtException e) {
            log.debug("Token revocation skipped (expired or invalid signature).");
        } catch (Exception e) {
            log.warn("Token revocation skipped: {}", e.getMessage());
        }
    }

    public boolean isRevoked(String jti) {
        if (jti == null || jti.isBlank()) {
            return false;
        }
        return repository.existsById(jti);
    }

    @Scheduled(fixedDelay = 3600000)
    @Transactional
    public void purgeExpired() {
        int removed = repository.deleteExpired(Instant.now());
        if (removed > 0) {
            log.debug("Purged {} expired revoked tokens.", removed);
        }
    }
}
