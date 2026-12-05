package dodo.reddit.services;

import dodo.reddit.models.RefreshToken;
import dodo.reddit.models.User.User;
import dodo.reddit.repositories.RefreshTokenRepository;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Scope("singleton")
@Transactional
public class TokenService {

    @Value("${application.jwt.expiration-after-days}")
    private Long expirationAfterDays;

    private final SecretKey secretKey;
    private final RefreshTokenRepository refreshTokenRepository;


    public String generateJwtToken(Authentication authResult) {
        List<String> authorities = authResult.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        return Jwts.builder()
                .subject(authResult.getName())
                .claim("authorities", authorities)
                .issuedAt(new Date())
                .expiration(getExpirationInDays())
                .signWith(secretKey)
                .compact();
    }

    public RefreshToken generateRefreshToken(User user){
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(UUID.randomUUID().toString());
        refreshToken.setCreatedDate(Instant.now());
        refreshToken.setUser(user);

        return refreshTokenRepository.save(refreshToken);
    }

    /**
     * Returns the owner of a refresh token, or answers 401 when the token
     * is unknown or was issued before tokens were linked to users.
     */
    public User getUserForRefreshToken(String token){
        return refreshTokenRepository.findOneByToken(token)
                .map(RefreshToken::getUser)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid refresh token"));
    }

    public void deleteRefreshToken(String token){
        refreshTokenRepository.deleteByToken(token);
    }

    public Date getExpirationInDays(){
        return java.sql.Date.valueOf(LocalDate.now().plusDays(expirationAfterDays));
    }
}
