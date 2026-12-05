package com.hotel.chain.service;

import com.hotel.chain.dto.request.BranchFormRequest;
import com.hotel.chain.dto.response.BranchAdminRowDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * UC24 - Quản lý chi nhánh khách sạn toàn chuỗi.
 */
public interface BranchAdminService {

    /**
     * Danh sách chi nhánh có phân trang, lọc theo từ khóa và trạng thái hoạt động.
     */
    Page<BranchAdminRowDTO> searchBranches(String keyword, Boolean active, Pageable pageable);

    /**
     * Lấy dữ liệu một chi nhánh để Admin chỉnh sửa.
     */
    BranchAdminRowDTO getBranchRow(Long branchId);

    /**
     * Admin mở mới chi nhánh; hệ thống kiểm tra mã chi nhánh duy nhất.
     *
     * @throws com.hotel.chain.exception.DuplicateResourceException khi mã chi nhánh đã tồn tại.
     */
    void createBranch(BranchFormRequest form);

    /**
     * Admin cập nhật thông tin chi nhánh hiện có.
     *
     * @throws com.hotel.chain.exception.DuplicateResourceException khi mã chi nhánh bị trùng.
     */
    void updateBranch(Long branchId, BranchFormRequest form);

    /**
     * Admin chuyển trạng thái hoạt động của chi nhánh (tạm ngừng / mở lại).
     */
    void toggleActive(Long branchId);
}
