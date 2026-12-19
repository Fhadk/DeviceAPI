package com.example.deviceapi.service;

import com.example.deviceapi.dto.CreateDeviceRequest;
import com.example.deviceapi.dto.UpdateDeviceRequest;
import com.example.deviceapi.entity.Device;
import com.example.deviceapi.entity.DeviceState;
import com.example.deviceapi.event.DeviceStateChangedEvent;
import com.example.deviceapi.exception.ConflictException;
import com.example.deviceapi.exception.NotFoundException;
import com.example.deviceapi.repository.DeviceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class DeviceServiceTest {
    @Mock
    DeviceRepository repository;
    @Mock
    org.springframework.context.ApplicationEventPublisher events;
    @InjectMocks
    DeviceService service;
    UUID id;
    Device device;

    @BeforeEach
    void setup() {
        MockitoAnnotations.openMocks(this);
        id = UUID.randomUUID();
        device = new Device("Pixel", "Google", DeviceState.AVAILABLE);
    }

    @Test
    void createDefaultsStateToAvailable() {
        when(repository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        var result = service.create(new CreateDeviceRequest(" Pixel ", " Google ", null));
        assertEquals("Pixel", result.name());
        assertEquals(DeviceState.AVAILABLE, result.state());
    }

    @Test
    void updatePublishesOnlyWhenStateChanges() {
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(device));
        when(repository.saveAndFlush(device)).thenReturn(device);
        service.update(id, new UpdateDeviceRequest(null, null, DeviceState.IN_USE));
        verify(events).publishEvent(new DeviceStateChangedEvent(id, DeviceState.AVAILABLE, DeviceState.IN_USE));
    }

    @Test
    void updateDoesNotPublishWhenStateUnchanged() {
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(device));
        when(repository.saveAndFlush(device)).thenReturn(device);
        service.update(id, new UpdateDeviceRequest("Pixel 2", null, DeviceState.AVAILABLE));
        verify(events, never()).publishEvent(any());
    }

    @Test
    void cannotRenameInUseDevice() {
        device.setState(DeviceState.IN_USE);
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(device));
        assertThrows(ConflictException.class, () -> service.update(id, new UpdateDeviceRequest("New", null, null)));
    }

    @Test
    void cannotDeleteInUseDevice() {
        device.setState(DeviceState.IN_USE);
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(device));
        assertThrows(ConflictException.class, () -> service.delete(id));
        verify(repository, never()).delete(any(Device.class));
    }

    @Test
    void rejectsEmptyPatch() {
        assertThrows(IllegalArgumentException.class,
                () -> service.update(id, new UpdateDeviceRequest(null, null, null)));
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsWhitespaceOnlyPatchName() {
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(device));
        assertThrows(IllegalArgumentException.class,
                () -> service.update(id, new UpdateDeviceRequest("   ", null, null)));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void sameStateDoesNotPublishNotification() {
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(device));
        when(repository.saveAndFlush(device)).thenReturn(device);
        service.update(id, new UpdateDeviceRequest(null, null, DeviceState.AVAILABLE));
        verify(events, never()).publishEvent(any());
    }

    @Test
    void missingDeviceReturnsNotFound() {
        when(repository.findById(id)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.get(id));
    }
}
