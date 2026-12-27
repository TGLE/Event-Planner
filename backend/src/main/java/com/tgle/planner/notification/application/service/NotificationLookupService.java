package com.tgle.planner.notification.application.service;

import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.notification.application.projections.NotificationSummary;
import com.tgle.planner.notification.domain.Notification;
import com.tgle.planner.notification.domain.NotificationRepository;
import com.tgle.planner.notification.domain.criteria.NotificationFilterCriteria;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationLookupService {

    private static final int REPLAY_LIMIT = 100;

    private final NotificationRepository notificationRepository;

    @Transactional(readOnly = true)
    public Notification findByPublicIdAndRecipientId(Long publicId, Long recipientId) {
        return notificationRepository.findByPublicIdAndRecipientId(publicId, recipientId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification"));
    }

    @Transactional(readOnly = true)
    public Page<NotificationSummary> getNotifications(
            Long recipientId, NotificationFilterCriteria criteria, Pageable pageable
    ) {
        Pageable sortedPageable = getSortedPageable(pageable, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return notificationRepository.findNotifications(recipientId, criteria.filter(), sortedPageable);
    }

    @Transactional(readOnly = true)
    public long countUnread(Long recipientId) {
        return notificationRepository.countUnread(recipientId);
    }

    private Pageable getSortedPageable(Pageable pageable, Sort sort) {
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }

    @Transactional(readOnly = true)
    public List<NotificationSummary> getMissed(Long recipientId, Long afterPublicId) {
        return notificationRepository.findAfter(recipientId, afterPublicId, REPLAY_LIMIT);
    }
}
