package com.pomegranate.backend.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private JwtTokenProvider tokenProvider;
    private static final String TEST_SECRET = "super_secret_jwt_key_for_testing_purposes_at_least_256_bits_long_12345";

    @BeforeEach
    void setUp() {
        tokenProvider = new JwtTokenProvider(TEST_SECRET, 2);
    }

    @Test
    @DisplayName("Should generate a valid JWT token and parse username")
    void testGenerateAndValidateToken() {
        UserDetails userDetails = new User(
                "farmer_ramesh",
                "dummy_hash",
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_FARMER"))
        );

        String token = tokenProvider.generateTokenFromUsername("farmer_ramesh", userDetails);
        assertThat(token).isNotNull().isNotBlank();

        boolean isValid = tokenProvider.validateToken(token);
        assertThat(isValid).isTrue();

        String parsedUsername = tokenProvider.getUsernameFromToken(token);
        assertThat(parsedUsername).isEqualTo("farmer_ramesh");
    }

    @Test
    @DisplayName("Should reject malformed or tampered token")
    void testRejectMalformedToken() {
        boolean isValid = tokenProvider.validateToken("invalid.jwt.token.string");
        assertThat(isValid).isFalse();
    }

    @Test
    @DisplayName("Should reject expired token")
    void testRejectExpiredToken() {
        // Create token provider with 0-hour expiration
        JwtTokenProvider expiredProvider = new JwtTokenProvider(TEST_SECRET, -1);
        UserDetails userDetails = new User("farmer_ramesh", "dummy", Collections.emptyList());
        String expiredToken = expiredProvider.generateTokenFromUsername("farmer_ramesh", userDetails);

        boolean isValid = tokenProvider.validateToken(expiredToken);
        assertThat(isValid).isFalse();
    }
}
