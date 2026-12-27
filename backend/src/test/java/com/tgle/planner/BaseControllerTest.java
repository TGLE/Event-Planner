package com.tgle.planner;

import com.tgle.planner.helpers.AuthenticatedUser;
import com.tgle.planner.notification.infrastructure.persistence.repository.NotificationJpaRepository;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.user.infrastructure.persistence.repository.UserJpaRepository;
import com.tgle.planner.util.JwtTestUtil;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class BaseControllerTest extends BaseIntegrationTest {

    @Autowired
    protected UserJpaRepository userJpaRepository;

    @Autowired
    protected NotificationJpaRepository notificationJpaRepository;

    @Autowired
    protected JwtTestUtil jwtTestUtil;

    protected String accessToken;
    protected UserEntity user;

    protected UserEntity signIn(Long publicId, String firstName, String lastName) {
        AuthenticatedUser authenticatedUser = createAuthenticatedUser(publicId, firstName, lastName);
        accessToken = authenticatedUser.accessToken();
        return authenticatedUser.user();
    }

    protected String accessTokenFor(Long publicId) {
        UserEntity otherUser = userJpaRepository.save(UserTestFactory.createPrivateUser(publicId, "Jane", "Doe"));
        return accessTokenFor(otherUser);
    }

    protected String accessTokenFor(UserEntity user) {
        return jwtTestUtil.createAccessToken(user);
    }

    protected AuthenticatedUser createAuthenticatedUser(Long publicId, String firstName, String lastName) {
        UserEntity user = userJpaRepository.save(UserTestFactory.createPrivateUser(publicId, firstName, lastName));
        String token = accessTokenFor(user);
        return new AuthenticatedUser(user, token);
    }
}
