package com.hotel.chain.service;

import com.hotel.chain.dto.request.RegisterRequest;
import com.hotel.chain.entity.Account;

public interface AuthService {

    /**
     * UC01 - Đăng ký tài khoản thành viên. Tài khoản được tạo ở trạng thái chưa kích hoạt
     * ({@code is_active = false}) và gửi email chứa liên kết xác nhận (thông qua UC31).
     */
    Account registerCustomer(RegisterRequest request);

    /**
     * UC01 - Xác nhận tài khoản qua token trong email, kích hoạt tài khoản ({@code is_active = true}).
     *
     * @throws IllegalArgumentException khi token không tồn tại hoặc đã hết hạn.
     */
    Account confirmAccount(String token);
}
