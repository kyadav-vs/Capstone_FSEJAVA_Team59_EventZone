package com.eventzone;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

import static org.mockito.Mockito.mockStatic;

class EventZoneApplicationMainTest {

    @Test
    void mainStartsSpringApplication() {
        String[] args = { "--server.port=0" };
        try (MockedStatic<SpringApplication> spring = mockStatic(SpringApplication.class)) {
            EventZoneApplication.main(args);

            spring.verify(() -> SpringApplication.run(EventZoneApplication.class, args));
        }
    }
}
