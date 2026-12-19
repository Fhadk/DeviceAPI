package com.example.deviceapi.event;

import com.example.deviceapi.entity.DeviceState;

import java.util.UUID;

public record DeviceStateChangedEvent(UUID deviceId, DeviceState previousState, DeviceState newState) {
}
