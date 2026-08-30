package com.emergency.dispatch.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GeoUtilsTest {

    @Test
    void haversineReturnsZeroForSamePoint() {
        double distance = GeoUtils.haversineKm(28.6139, 77.2090, 28.6139, 77.2090);
        assertEquals(0.0, distance, 0.001);
    }

    @Test
    void haversineCalculatesKnownDistance() {
        // Delhi to Mumbai ~1150 km
        double distance = GeoUtils.haversineKm(28.6139, 77.2090, 19.0760, 72.8777);
        assertEquals(1150.0, distance, 50.0);
    }
}
