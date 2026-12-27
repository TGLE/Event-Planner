package com.tgle.planner.invitation.application.service;

import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.invitation.application.projections.ReceivedInvitationSummary;
import com.tgle.planner.invitation.application.projections.SentInvitationSummary;
import com.tgle.planner.invitation.domain.criteria.InvitationFilterCriteria;
import com.tgle.planner.invitation.domain.criteria.InvitationSortOption;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import com.tgle.planner.invitation.domain.model.Invitation;
import com.tgle.planner.invitation.domain.repository.InvitationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class InvitationLookupService {

    private final InvitationRepository invitationRepository;

    @Transactional(readOnly = true)
    public Invitation findByEventIdAndInviteeId(Long eventId, Long inviteeId) {
        return invitationRepository.findByEventIdAndInviteeId(eventId, inviteeId)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation"));
    }

    @Transactional(readOnly = true)
    public Invitation findByEventIdAndInviteePublicId(Long eventId, Long inviteePublicId) {
        return invitationRepository.findByEventIdAndInviteePublicId(eventId, inviteePublicId)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation"));
    }

    @Transactional(readOnly = true)
    public List<Invitation> findByEventIdAndInviteeIds(Long eventId, Collection<Long> inviteeIds) {
        if (inviteeIds.isEmpty()) {
            return List.of();
        }
        return invitationRepository.findByEventIdAndInviteeIds(eventId, inviteeIds);
    }

    @Transactional(readOnly = true)
    public Set<Long> findPendingInviteeIds(Long eventId, Instant now) {
        return invitationRepository.findInviteeIdsByEventIdAndStatus(eventId, InvitationStatus.PENDING, now);
    }

    @Transactional(readOnly = true)
    public Page<ReceivedInvitationSummary> getReceivedInvitations(
            Long inviteeId, InvitationFilterCriteria criteria, Instant now, Pageable pageable
    ) {
        Pageable sortedPageable = getSortedPageable(pageable, getSort(criteria.sortOption()));
        return invitationRepository.findReceivedInvitations(inviteeId, criteria.filter(), now, sortedPageable);
    }

    @Transactional(readOnly = true)
    public Page<SentInvitationSummary> getSentInvitations(
            Long eventId, InvitationFilterCriteria criteria, Instant now, Pageable pageable
    ) {
        Pageable sortedPageable = getSortedPageable(pageable, getSort(criteria.sortOption()));
        return invitationRepository.findSentInvitations(eventId, criteria.filter(), now, sortedPageable);
    }

    private Pageable getSortedPageable(Pageable pageable, Sort sort) {
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }

    private Sort getSort(InvitationSortOption sortOption) {
        InvitationSortOption sort = sortOption != null ? sortOption : InvitationSortOption.NEWEST;
        return switch (sort) {
            case NEWEST -> Sort.by(Sort.Direction.DESC, "createdAt", "id");
            case OLDEST -> Sort.by(Sort.Direction.ASC, "createdAt", "id");
        };
    }
}
