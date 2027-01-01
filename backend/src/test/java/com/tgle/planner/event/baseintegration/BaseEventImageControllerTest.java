package com.tgle.planner.event.baseintegration;

import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.integrationtest.image.ImageTestFactory;
import com.tgle.planner.image.application.ImageStorage;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.ByteArrayInputStream;

public abstract class BaseEventImageControllerTest extends BaseEventControllerTest {

    protected final byte[] image = ImageTestFactory.createDefaultJpeg();

    @Autowired
    protected ImageStorage imageStorage;

    protected EventEntity saveEventWithImage(EventEntity.EventEntityBuilder eventBuilder) {
        return saveEventWithImage(eventBuilder, 1L);
    }

    protected EventEntity saveEventWithImage(EventEntity.EventEntityBuilder eventBuilder, Long publicId) {
        return eventJpaRepository.save(eventBuilder.imagePath(storeImage(publicId)).build());
    }

    protected String storeImage(Long publicId) {
        return imageStorage.store("events/" + publicId, new ByteArrayInputStream(image));
    }

    protected String eventImagePath(Long publicId) {
        return eventPath(publicId) + "/image";
    }
}
