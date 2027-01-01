package com.tgle.planner.event.application.listener;

import com.tgle.planner.event.application.event.EventPurgedEvent;
import com.tgle.planner.image.application.ImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class EventPurgeListener {

    private final ImageService imageService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleEventPurged(EventPurgedEvent event) {
        imageService.deleteImage(event.imagePath());
    }
}
