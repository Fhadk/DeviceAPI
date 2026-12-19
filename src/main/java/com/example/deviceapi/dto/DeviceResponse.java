package com.example.deviceapi.dto;

import com.example.deviceapi.entity.Device;
import com.example.deviceapi.entity.DeviceState;

import java.time.Instant;
import java.util.UUID;

public record DeviceResponse(UUID id, String name, String brand, DeviceState state, Instant createdAt) {
    public static DeviceResponse from(Device d) {
        return new DeviceResponse(d.getId(), d.getName(), d.getBrand(), d.getState(), d.getCreatedAt());
    }
}
