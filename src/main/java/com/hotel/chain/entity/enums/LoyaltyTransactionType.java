package com.hotel.chain.entity.enums;

public enum LoyaltyTransactionType {
    EARN("Tích điểm lưu trú"),
    SEASONAL_BONUS("Thưởng điểm mùa cao điểm"),
    REDEEM("Đổi điểm giảm tiền phòng"),
    REFUND("Hoàn điểm khi hủy giữ chỗ"),
    ADJUST("Điều chỉnh từ quản trị");

    private final String label;

    LoyaltyTransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
