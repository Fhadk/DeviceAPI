package com.example.deviceapi.service;

import com.example.deviceapi.dto.*;
import com.example.deviceapi.entity.*;
import com.example.deviceapi.event.DeviceStateChangedEvent;
import com.example.deviceapi.exception.*;
import com.example.deviceapi.repository.DeviceRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service
public class DeviceService {
    private final DeviceRepository repository;
    private final ApplicationEventPublisher events;

    public DeviceService(DeviceRepository repository, ApplicationEventPublisher events) {
        this.repository = repository;
        this.events = events;
    }

    @Transactional
    public DeviceResponse create(CreateDeviceRequest request) {
        String name = normalizeRequired(request.name(), "name");
        String brand = normalizeRequired(request.brand(), "brand");
        Device device = new Device(name, brand,
            request.state() == null ? DeviceState.AVAILABLE : request.state());
        return DeviceResponse.from(repository.saveAndFlush(device));
    }

    @Transactional(readOnly = true)
    public DeviceResponse get(UUID id) { return DeviceResponse.from(find(id)); }

    @Transactional(readOnly = true)
    public List<DeviceResponse> getAll() {
        return repository.findAll().stream().map(DeviceResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<DeviceResponse> byBrand(String brand) {
        return repository.findByBrandIgnoreCase(normalizeRequired(brand, "brand"))
            .stream().map(DeviceResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<DeviceResponse> byState(DeviceState state) {
        if (state == null) throw new IllegalArgumentException("state is required");
        return repository.findByState(state).stream().map(DeviceResponse::from).toList();
    }

    @Transactional
    public DeviceResponse update(UUID id, UpdateDeviceRequest request) {
        if (request == null || (request.name() == null && request.brand() == null && request.state() == null)) {
            throw new IllegalArgumentException("PATCH must contain at least one updatable field");
        }

        Device device = repository.findByIdForUpdate(id)
            .orElseThrow(() -> new NotFoundException("Device not found: " + id));

        String name = request.name() == null ? null : normalizeRequired(request.name(), "name");
        String brand = request.brand() == null ? null : normalizeRequired(request.brand(), "brand");
        boolean changesIdentity = (name != null && !name.equals(device.getName()))
            || (brand != null && !brand.equals(device.getBrand()));

        if (device.getState() == DeviceState.IN_USE && changesIdentity) {
            throw new ConflictException("Name and brand cannot be changed while a device is in use");
        }
        if (name != null) device.setName(name);
        if (brand != null) device.setBrand(brand);

        DeviceState previous = device.getState();
        if (request.state() != null) device.setState(request.state());
        Device saved = repository.saveAndFlush(device);

        // The listener uses AFTER_COMMIT: a failed transaction never emits an SSE notification.
        if (previous != saved.getState()) {
            events.publishEvent(new DeviceStateChangedEvent(id, previous, saved.getState()));
        }
        return DeviceResponse.from(saved);
    }

    @Transactional
    public void delete(UUID id) {
        Device device = repository.findByIdForUpdate(id)
            .orElseThrow(() -> new NotFoundException("Device not found: " + id));
        if (device.getState() == DeviceState.IN_USE) {
            throw new ConflictException("An in-use device cannot be deleted");
        }
        repository.delete(device);
    }

    private Device find(UUID id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Device not found: " + id));
    }

    private static String normalizeRequired(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        String normalized = value.trim();
        if (normalized.length() > 120) {
            throw new IllegalArgumentException(field + " must be at most 120 characters");
        }
        return normalized;
    }
}
