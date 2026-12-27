package com.tgle.planner.invitation.baseintegration;

import com.tgle.planner.ApiPaths;

public abstract class BaseOrganizerInvitationControllerTest extends BaseInvitationControllerTest {

    protected String invitationPath(Long eventPublicId) {
        return ApiPaths.EVENTS + "/" + eventPublicId + ApiPaths.INVITATIONS;
    }
}
