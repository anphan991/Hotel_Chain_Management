package com.hotel.chain.entity.enums;

public enum Role {
    ROLE_ADMIN("Chủ chuỗi / Admin"),
    ROLE_MANAGER("Quản lý chi nhánh"),
    ROLE_RECEPTIONIST("Lễ tân"),
    ROLE_HOUSEKEEPER("Buồng phòng"),
    ROLE_CUSTOMER("Khách hàng");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
