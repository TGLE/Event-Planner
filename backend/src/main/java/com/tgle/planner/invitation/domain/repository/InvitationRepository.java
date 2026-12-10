package com.tgle.planner.invitation.domain.repository;

import com.tgle.planner.invitation.application.projections.ReceivedInvitationSummary;
import com.tgle.planner.invitation.application.projections.SentInvitationSummary;
import com.tgle.planner.invitation.domain.search.InvitationFilter;
import com.tgle.planner.invitation.domain.model.Invitation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InvitationRepository {
    Optional<Invitation> findByEventIdAndInviteeId(Long eventId, Long inviteeId);
    Optional<Invitation> findByEventIdAndInviteePublicId(Long eventId, Long inviteePublicId);
    List<Invitation> findByEventIdAndInviteeIds(Long eventId, Collection<Long> inviteeIds);
    Page<ReceivedInvitationSummary> findReceivedInvitations(
            Long inviteeId, InvitationFilter filter, Instant now, Pageable pageable);
    Page<SentInvitationSummary> findSentInvitations(
            Long eventId, InvitationFilter filter, Instant now, Pageable pageable);
    void delete(Invitation invitation);
    Invitation save(Invitation invitation);
    List<Invitation> saveAll(List<Invitation> invitations);
}
