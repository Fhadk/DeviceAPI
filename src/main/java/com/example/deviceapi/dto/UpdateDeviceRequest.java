package com.example.deviceapi.dto;

import com.example.deviceapi.entity.DeviceState;
import jakarta.validation.constraints.Size;

public record UpdateDeviceRequest(
        @Size(min = 1, max = 120) String name,
        @Size(min = 1, max = 120) String brand,
        DeviceState state
) {
}
