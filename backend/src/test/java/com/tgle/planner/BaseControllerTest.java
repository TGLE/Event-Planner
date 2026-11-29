package com.tgle.planner;

import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.UserEntity;
import com.tgle.planner.user.infrastructure.persistence.UserJpaRepository;
import com.tgle.planner.util.JwtTestUtil;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class BaseControllerTest extends BaseIntegrationTest {

    @Autowired
    protected UserJpaRepository userJpaRepository;

    @Autowired
    protected JwtTestUtil jwtTestUtil;

    protected String accessToken;

    protected UserEntity signIn(Long publicId, String firstName, String lastName) {
        UserEntity user = userJpaRepository.save(UserTestFactory.createPrivateUser(publicId, firstName, lastName));
        accessToken = jwtTestUtil.createAccessToken(user);
        return user;
    }

    protected String createOtherUserAccessToken(Long publicId) {
        UserEntity otherUser = userJpaRepository.save(UserTestFactory.createPrivateUser(publicId, "Jane", "Doe"));
        return jwtTestUtil.createAccessToken(otherUser);
    }
}
