package com.example.deviceapi.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum DeviceState {
    AVAILABLE("available"), IN_USE("in-use"), INACTIVE("inactive");
    private final String value;

    DeviceState(String value) {
        this.value = value;
    }

    @JsonValue
    public String value() {
        return value;
    }

    @JsonCreator
    public static DeviceState from(String value) {
        if (value == null) return null;
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (DeviceState state : values())
            if (state.value.equals(normalized) || state.name().equalsIgnoreCase(normalized)) return state;
        throw new IllegalArgumentException("Unsupported device state: " + value);
    }
}
