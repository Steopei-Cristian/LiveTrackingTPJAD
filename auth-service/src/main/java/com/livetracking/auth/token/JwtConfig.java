package com.livetracking.auth.token;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.io.IOException;
import java.io.InputStream;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * Wires what token signing needs: the RSA key pair from the configured PEM files, and the system clock. Needs the key
 * files to exist when the service starts.
 */
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class JwtConfig {

    /** Creates the configuration class; Spring instantiates it, it holds no state. */
    public JwtConfig() {}

    /**
     * Loads the private and public keys and builds the encoder that signs tokens with RS256. Skipped when another
     * encoder bean exists (tests supply their own).
     *
     * @param properties the key locations
     * @return the encoder used by {@link TokenService}
     * @throws IOException if a key file cannot be read
     */
    @Bean
    @ConditionalOnMissingBean
    public JwtEncoder jwtEncoder(JwtProperties properties) throws IOException {
        RSAPrivateKey privateKey;
        try (InputStream in = properties.privateKeyLocation().getInputStream()) {
            privateKey = RsaKeyConverters.pkcs8().convert(in);
        }
        RSAPublicKey publicKey;
        try (InputStream in = properties.publicKeyLocation().getInputStream()) {
            publicKey = RsaKeyConverters.x509().convert(in);
        }
        RSAKey rsaKey = new RSAKey.Builder(publicKey).privateKey(privateKey).build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(rsaKey)));
    }

    /**
     * Provides the clock used to timestamp tokens. Skipped when another clock bean exists (tests supply a fixed one).
     *
     * @return the UTC system clock
     */
    @Bean
    @ConditionalOnMissingBean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
