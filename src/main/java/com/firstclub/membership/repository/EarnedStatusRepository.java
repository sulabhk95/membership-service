package com.firstclub.membership.repository;

import com.firstclub.membership.domain.earned.EarnedStatus;
import com.firstclub.membership.domain.subscription.UserId;

import java.util.Optional;

public interface EarnedStatusRepository {

    EarnedStatus save(EarnedStatus earnedStatus);

    Optional<EarnedStatus> findByUserId(UserId userId);

    void deleteByUserId(UserId userId);
}
