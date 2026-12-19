package com.example.deviceapi.service;

import com.example.deviceapi.event.DeviceStateChangedEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class DeviceNotificationService {
    private final Set<SseEmitter> subscribers = ConcurrentHashMap.newKeySet();
    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        subscribers.add(emitter);
        emitter.onCompletion(() -> subscribers.remove(emitter));
        emitter.onTimeout(() -> subscribers.remove(emitter));
        emitter.onError(error -> subscribers.remove(emitter));
        try { emitter.send(SseEmitter.event().name("connected").data("subscribed")); }
        catch (IOException e) { subscribers.remove(emitter); emitter.completeWithError(e); }
        return emitter;
    }
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStateChanged(DeviceStateChangedEvent event) {
        var payload = new StateChangePayload(event.deviceId(), event.previousState(), event.newState());
        for (SseEmitter emitter : subscribers) {
            try { emitter.send(SseEmitter.event().name("device-state-changed").data(payload)); }
            catch (IOException | IllegalStateException ex) { subscribers.remove(emitter); emitter.complete(); }
        }
    }
    public record StateChangePayload(java.util.UUID deviceId,
        com.example.deviceapi.entity.DeviceState previousState,
        com.example.deviceapi.entity.DeviceState newState) {}
}
