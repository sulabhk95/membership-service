package com.firstclub.membership.domain.tier;

public enum TierLevel {
    NONE(0),
    SILVER(1),
    GOLD(2),
    PLATINUM(3);

    private final int rank;

    TierLevel(int rank) {
        this.rank = rank;
    }

    public int rank() {
        return rank;
    }
}
