package com.livetracking.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestJwtConfig.class)
class GatewayApplicationTests {

    @Test
    void contextLoads() {}
}
