package com.eventzone.config;

import com.eventzone.repository.RevokedTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidationException;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtEncoderConfigTest {

    private static final String ISSUER = "eventzone-auth";
    private static final String AUDIENCE = "eventzone-api";
    private static final String SECRET = Base64.getEncoder().encodeToString(new byte[32]);

    @Mock private RevokedTokenRepository revokedTokens;

    private final JwtEncoderConfig config = new JwtEncoderConfig();
    private JwtEncoder encoder;
    private JwtDecoder decoder;

    @BeforeEach
    void setUp() {
        SecretKey key = config.jwtSigningKey(SECRET);
        encoder = config.jwtEncoder(key);
        decoder = config.jwtDecoder(key, revokedTokens, ISSUER, AUDIENCE);
    }

    private String token(Consumer<JwtClaimsSet.Builder> customizer) {
        Instant now = Instant.now();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder().issuer(ISSUER).audience(List.of(AUDIENCE))
                .subject("user@test.com").id("token-1").issuedAt(now).expiresAt(now.plusSeconds(600));
        customizer.accept(claims);
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims.build()))
                .getTokenValue();
    }

    @Test
    void signingKeyIsHmacSha256FromBase64Secret() {
        SecretKey key = config.jwtSigningKey(SECRET);

        assertThat(key.getAlgorithm()).isEqualTo("HmacSHA256");
        assertThat(key.getEncoded()).hasSize(32);
    }

    @Test
    void signingKeyRejectsSecretShorterThan32Bytes() {
        String shortSecret = Base64.getEncoder().encodeToString(new byte[31]);

        assertThatThrownBy(() -> config.jwtSigningKey(shortSecret))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least 32 random bytes");
    }

    @Test
    void decoderAcceptsValidUnrevokedToken() {
        when(revokedTokens.existsById("token-1")).thenReturn(false);

        Jwt jwt = decoder.decode(token(c -> { }));

        assertThat(jwt.getSubject()).isEqualTo("user@test.com");
        assertThat(jwt.getId()).isEqualTo("token-1");
        verify(revokedTokens).existsById("token-1");
    }

    @Test
    void decoderRejectsRevokedToken() {
        when(revokedTokens.existsById("token-1")).thenReturn(true);

        assertThatThrownBy(() -> decoder.decode(token(c -> { })))
                .isInstanceOf(JwtValidationException.class)
                .hasMessageContaining("Token has been revoked");
    }

    @Test
    void decoderRejectsTokenWithoutIdWithoutQueryingRevocations() {
        assertThatThrownBy(() -> decoder.decode(token(c -> c.claims(claims -> claims.remove("jti")))))
                .isInstanceOf(JwtValidationException.class)
                .hasMessageContaining("Token has been revoked");
        verifyNoInteractions(revokedTokens);
    }

    @Test
    void decoderRejectsTokenWithoutAudience() {
        when(revokedTokens.existsById("token-1")).thenReturn(false);

        assertThatThrownBy(() -> decoder.decode(token(c -> c.claims(claims -> claims.remove("aud")))))
                .isInstanceOf(JwtValidationException.class)
                .hasMessageContaining("aud");
    }

    @Test
    void decoderRejectsTokenForAnotherAudience() {
        when(revokedTokens.existsById("token-1")).thenReturn(false);

        assertThatThrownBy(() -> decoder.decode(token(c -> c.audience(List.of("other-api")))))
                .isInstanceOf(JwtValidationException.class)
                .hasMessageContaining("aud");
    }

    @Test
    void decoderRejectsTokenFromAnotherIssuer() {
        when(revokedTokens.existsById("token-1")).thenReturn(false);

        assertThatThrownBy(() -> decoder.decode(token(c -> c.issuer("someone-else"))))
                .isInstanceOf(JwtValidationException.class)
                .hasMessageContaining("iss");
    }

    @Test
    void decoderRejectsTokenSignedWithAnotherKey() {
        JwtEncoder otherEncoder = config.jwtEncoder(
                config.jwtSigningKey(Base64.getEncoder().encodeToString("x".repeat(32).getBytes())));
        Instant now = Instant.now();
        String foreign = otherEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().issuer(ISSUER).audience(List.of(AUDIENCE)).id("token-1").issuedAt(now)
                        .expiresAt(now.plusSeconds(60)).build())).getTokenValue();

        assertThatThrownBy(() -> decoder.decode(foreign))
                .isInstanceOf(org.springframework.security.oauth2.jwt.BadJwtException.class);
    }
}
