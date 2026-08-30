package com.zhwxp.sample.spring.boot.tcp.server;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "tcp.server.port=0")
public class ApplicationTests {

    @Test
    public void contextLoads() {
    }

}
