package com.example.deviceapi.controller;

import com.example.deviceapi.dto.CreateDeviceRequest;
import com.example.deviceapi.dto.DeviceResponse;
import com.example.deviceapi.dto.UpdateDeviceRequest;
import com.example.deviceapi.entity.DeviceState;
import com.example.deviceapi.service.DeviceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/devices")
public class DeviceController {
    private final DeviceService service;

    public DeviceController(DeviceService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeviceResponse create(@Valid @RequestBody CreateDeviceRequest request) {
        return service.create(request);
    }

    @GetMapping
    public List<DeviceResponse> all() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public DeviceResponse one(@PathVariable UUID id) {
        return service.get(id);
    }

    @GetMapping("/by-brand")
    public List<DeviceResponse> byBrand(@RequestParam String brand) {
        return service.byBrand(brand);
    }

    @GetMapping("/by-state")
    public List<DeviceResponse> byState(@RequestParam String state) {
        return service.byState(DeviceState.from(state));
    }

    @PatchMapping("/{id}")
    public DeviceResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateDeviceRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
