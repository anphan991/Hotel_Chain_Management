package com.hotel.chain.service;

import com.hotel.chain.dto.request.ChangePasswordRequest;
import com.hotel.chain.dto.request.ProfileUpdateRequest;
import com.hotel.chain.dto.response.UserProfileDTO;
import org.springframework.web.multipart.MultipartFile;

/**
 * UC11 & UC12 (REQ-012, REQ-013) - Quản lý hồ sơ cá nhân, ảnh đại diện và đổi mật khẩu tài khoản đã đăng nhập.
 */
public interface AccountProfileService {

    UserProfileDTO getProfile(Long accountId);

    UserProfileDTO updateProfile(Long accountId, ProfileUpdateRequest request);

    UserProfileDTO uploadAvatar(Long accountId, MultipartFile avatarFile);

    void changePassword(Long accountId, ChangePasswordRequest request);
}
