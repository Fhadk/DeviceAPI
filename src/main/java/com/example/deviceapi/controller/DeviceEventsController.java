package com.example.deviceapi.controller;

import com.example.deviceapi.service.DeviceNotificationService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/events")
public class DeviceEventsController {
    private final DeviceNotificationService notifications;

    public DeviceEventsController(DeviceNotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping(value = "/devices", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe() {
        return notifications.subscribe();
    }
}
