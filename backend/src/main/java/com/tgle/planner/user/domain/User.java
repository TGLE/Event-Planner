package com.tgle.planner.user.domain;

import com.tgle.planner.core.errorhandling.exception.*;
import com.tgle.planner.token.domain.TokenType;
import com.tgle.planner.user.domain.data.UserCreateData;
import com.tgle.planner.user.domain.data.UserUpdateData;
import com.tgle.planner.user.enums.ProfileVisibility;
import com.tgle.planner.user.enums.Role;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Singular;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class User {
    @EqualsAndHashCode.Include
    private final Long id;
    private final Long publicId;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final String password;
    private final List<Role> roles;
    private final ProfileVisibility visibility;
    private final boolean locked;
    private final boolean enabled;
    private final Map<TokenType, TokenCooldown> cooldowns;

    @Builder(toBuilder = true)
    private User(Long id, Long publicId, String firstName, String lastName, String email, String password,
                 @Singular List<Role> roles, ProfileVisibility visibility, boolean locked, boolean enabled,
                 @Singular Map<TokenType, TokenCooldown> cooldowns
    ) {
        this.id = id;
        this.publicId = Objects.requireNonNull(publicId, "Public ID must not be null");
        this.firstName = Objects.requireNonNull(firstName, "First name must not be null");
        this.lastName = Objects.requireNonNull(lastName, "Last name must not be null");
        this.email = Objects.requireNonNull(email, "Email must not be null");
        this.password = Objects.requireNonNull(password, "Password must not be null");

        List<Role> assignedRoles = new ArrayList<>(roles == null ? List.of() : roles);
        if (!assignedRoles.contains(Role.USER)) {
            assignedRoles.add(Role.USER);
        }
        this.roles = List.copyOf(assignedRoles);

        this.visibility = visibility == null ? ProfileVisibility.PRIVATE : visibility;
        this.locked = locked;
        this.enabled = enabled;
        this.cooldowns = cooldowns == null ? Map.of() : Map.copyOf(cooldowns);
    }

    public static User create(UserCreateData data, Long publicId, String password, List<Role> roles, boolean enabled) {
        return User.builder()
                .publicId(publicId)
                .firstName(data.firstName())
                .lastName(data.lastName())
                .email(data.email())
                .password(password)
                .roles(roles)
                .enabled(enabled)
                .build();
    }

    public User update(UserUpdateData data) {
        return toBuilder()
                .firstName(data.firstName() != null ? data.firstName() : firstName)
                .lastName(data.lastName() != null ? data.lastName() : lastName)
                .visibility(data.visibility() != null ? data.visibility() : visibility)
                .build();
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public User updateEmail(String email) {
        return toBuilder()
                .email(email)
                .build();
    }

    public User updatePassword(String hashedPassword) {
        return toBuilder()
                .password(hashedPassword)
                .build();
    }

    public User lock() {
        if (locked) {
            return this;
        }
        return toBuilder()
                .locked(true)
                .build();
    }

    public User unlock() {
        if (!locked) {
            return this;
        }
        return toBuilder()
                .locked(false)
                .build();
    }

    public User enable() {
        if (enabled) {
            return this;
        }
        return toBuilder()
                .enabled(true)
                .build();
    }

    public User disable() {
        if (!enabled) {
            return this;
        }
        return toBuilder()
                .enabled(false)
                .build();
    }

    public void ensureUniqueEmail(String newEmail) {
        if (email.equalsIgnoreCase(newEmail)) {
            throw new InvalidEmailException("New email must be different from current email");
        }
    }

    public void ensureNotEnabled() {
        if (isEnabled()) {
            throw new UserAlreadyVerifiedException("User account is already verified");
        }
    }

    public void ensureEnabled() {
        if (!isEnabled()) {
            throw new UserNotVerifiedException("User account has not been verified");
        }
    }

    public void checkCooldown(TokenType type, Duration resetWindow, List<Duration> cooldowns, Instant now) {
        TokenCooldown cooldown = this.cooldowns.get(type);
        if (cooldown == null || cooldown.getResendCount() == 0) {
            return;
        }
        if (cooldown.isCycleExpired(resetWindow, now)) {
            return;
        }
        if (cooldown.isCooldownActive(cooldowns, now)) {
            throw new TokenCooldownException();
        }
    }

    public User changeProfileVisibility(ProfileVisibility visibility) {
        return toBuilder()
                .visibility(visibility)
                .build();
    }

    public User advanceCooldown(TokenType type, Duration resetWindow, Instant now) {
        TokenCooldown current = cooldowns.getOrDefault(type, TokenCooldown.builder()
                .resendCount(0)
                .build());

        TokenCooldown updated = current.next(resetWindow, now);
        return this.toBuilder()
                .cooldown(type, updated)
                .build();
    }

    public void ensureProfileViewableBy(Long userId) {
        if (isOwner(userId)) {
            return;
        }
        if (isProfilePublic()) {
            return;
        }
        throw new UserNotViewableException("Profile is not viewable");
    }

    public boolean isProfilePublic() {
        return visibility == ProfileVisibility.PUBLIC;
    }

    public boolean isOwner(Long userId) {
        return userId != null && userId.equals(id);
    }
}
