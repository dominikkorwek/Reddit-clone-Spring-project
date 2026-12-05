package dodo.reddit.config;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenVerifierTest {

    private final SecretKey key = Keys.hmacShaKeyFor(
            "test-secret-key-that-is-long-enough-for-hmac-sha-256-signing".getBytes());
    private final JwtTokenVerifier verifier = new JwtTokenVerifier(key);

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private Authentication runFilter(String token) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (token != null) request.addHeader("Authorization", "Bearer " + token);
        MockFilterChain chain = new MockFilterChain();
        verifier.doFilter(request, new MockHttpServletResponse(), chain);
        assertNotNull(chain.getRequest(), "filter chain must continue");
        return SecurityContextHolder.getContext().getAuthentication();
    }

    private String token(Date expiration, SecretKey signingKey) {
        return Jwts.builder()
                .subject("alice")
                .claim("authorities", List.of("ROLE_USER"))
                .issuedAt(new Date(System.currentTimeMillis() - 10_000))
                .expiration(expiration)
                .signWith(signingKey)
                .compact();
    }

    @Test
    void validTokenAuthenticatesUser() throws Exception {
        Authentication auth = runFilter(token(new Date(System.currentTimeMillis() + 60_000), key));

        assertNotNull(auth);
        assertEquals("alice", auth.getName());
        assertEquals(List.of("ROLE_USER"),
                auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
    }

    @Test
    void expiredTokenIsNotAuthenticated() throws Exception {
        assertNull(runFilter(token(new Date(System.currentTimeMillis() - 1_000), key)));
    }

    @Test
    void tokenSignedWithOtherKeyIsNotAuthenticated() throws Exception {
        SecretKey other = Keys.hmacShaKeyFor(
                "another-secret-key-that-is-long-enough-for-hmac-sha-256".getBytes());
        assertNull(runFilter(token(new Date(System.currentTimeMillis() + 60_000), other)));
    }

    @Test
    void garbageTokenIsNotAuthenticated() throws Exception {
        assertNull(runFilter("not-a-jwt"));
    }

    @Test
    void noHeaderPassesThrough() throws Exception {
        assertNull(runFilter(null));
    }
}
