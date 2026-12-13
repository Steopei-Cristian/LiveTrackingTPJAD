package com.livetracking.auth.token;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

@ConfigurationProperties("jwt")
public record JwtProperties(Resource privateKeyLocation, Resource publicKeyLocation, Duration ttl) {}
