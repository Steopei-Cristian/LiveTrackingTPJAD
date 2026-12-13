package com.livetracking.gateway;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;

@TestConfiguration
public class TestJwtConfig {

    @Bean
    public KeyPair testKeyPair() throws NoSuchAlgorithmException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    @Bean
    public ReactiveJwtDecoder testReactiveJwtDecoder(KeyPair testKeyPair) {
        return NimbusReactiveJwtDecoder.withPublicKey((RSAPublicKey) testKeyPair.getPublic())
                .build();
    }
}
