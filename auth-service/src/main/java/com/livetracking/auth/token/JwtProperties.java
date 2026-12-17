package com.livetracking.auth.token;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

/**
 * Settings under the {@code jwt} prefix of application.yml, bound at startup. Needs the PEM key files on disk (generated
 * into {@code secrets/}).
 *
 * @param privateKeyLocation location of the PKCS#8 PEM private key used to sign tokens ({@code JWT_PRIVATE_KEY});
 *                           must be readable
 * @param publicKeyLocation  location of the X.509 PEM public key matching it ({@code JWT_PUBLIC_KEY}); the gateway
 *                           verifies tokens with the same key
 * @param ttl                how long an issued token stays valid, for example {@code 8h}; must be positive
 */
@ConfigurationProperties("jwt")
public record JwtProperties(Resource privateKeyLocation, Resource publicKeyLocation, Duration ttl) {}
