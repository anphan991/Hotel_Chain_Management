package com.hotel.chain.entity.enums;

public enum VipRank {
    STANDARD(0.0, "Standard"),
    SILVER(5.0, "Silver Member"),
    GOLD(10.0, "Gold Member"),
    PLATINUM(15.0, "Platinum Member");

    private final double discountPercent;
    private final String displayName;

    VipRank(double discountPercent, String displayName) {
        this.discountPercent = discountPercent;
        this.displayName = displayName;
    }

    public double getDiscountPercent() {
        return discountPercent;
    }

    public String getDisplayName() {
        return displayName;
    }
}
