package com.tgle.planner.user.infrastructure.persistence.mapper;

import com.tgle.planner.user.application.projections.PublicUserSummary;
import com.tgle.planner.user.application.projections.UserIdentity;
import com.tgle.planner.user.application.projections.UserName;
import com.tgle.planner.user.domain.TokenCooldown;
import com.tgle.planner.user.domain.User;
import com.tgle.planner.user.infrastructure.persistence.entity.TokenCooldownsEmbeddable;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.user.infrastructure.persistence.projections.PublicUserSummaryView;
import com.tgle.planner.user.infrastructure.persistence.projections.UserIdentityView;
import com.tgle.planner.user.infrastructure.persistence.projections.UserNameView;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserPersistenceMapper {

    UserEntity toJpaEntity(User user);

    User toDomainEntity(UserEntity userEntity);

    @Mapping(target = "id", ignore = true)
    void updateJpaEntity(User user, @MappingTarget UserEntity userEntity);

    UserIdentity toIdentity(UserIdentityView view);

    UserName toName(UserNameView view);

    PublicUserSummary toSummary(PublicUserSummaryView view);

    List<UserEntity> toJpaEntityList(List<User> users);

    List<User> toDomainEntityList(List<UserEntity> usersEntities);

    TokenCooldownsEmbeddable toJpaEntity(TokenCooldown tokenCooldown);

    TokenCooldown toDomainEntity(TokenCooldownsEmbeddable tokenCooldownsEmbeddable);
}
