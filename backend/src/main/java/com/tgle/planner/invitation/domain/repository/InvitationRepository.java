package com.tgle.planner.invitation.domain.repository;

import com.tgle.planner.invitation.domain.model.Invitation;

import java.util.List;

public interface InvitationRepository {
    Invitation save(Invitation invitation);
    List<Invitation> saveAll(List<Invitation> invitations);
}
