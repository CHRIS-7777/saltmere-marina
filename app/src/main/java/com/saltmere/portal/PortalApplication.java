package com.saltmere.portal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class PortalApplication {
    public static void main(String[] args) throws Exception {
        GateController.start();
        CameraServer.start();
        SpringApplication.run(PortalApplication.class, args);
    }
}
