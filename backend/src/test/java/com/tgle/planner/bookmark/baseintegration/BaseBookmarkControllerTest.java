package com.tgle.planner.bookmark.baseintegration;

import com.tgle.planner.bookmark.infrastructure.persistence.entity.BookmarkEntity;
import com.tgle.planner.bookmark.infrastructure.persistence.repository.BookmarkJpaRepository;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

public class BaseBookmarkControllerTest extends BaseEventControllerTest {

    protected BookmarkEntity bookmark;

    @Override
    @BeforeEach
    protected void setUp() {
        super.setUp();
        user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
    }

    protected void assertNoBookmarkCreated() {
        assertThat(bookmarkJpaRepository.findAll()).isEmpty();
    }

    protected void assertOnlyBookmark(UserEntity user) {
        assertThat(bookmarkJpaRepository.findAll())
                .singleElement()
                .satisfies(saved -> {
                    assertThat(saved.getEvent().getId()).isEqualTo(event.getId());
                    assertThat(saved.getUser().getId()).isEqualTo(user.getId());
                });
    }

    protected String bookmarkPath(Long publicId) {
        return eventPath(publicId) + "/bookmark";
    }
}
