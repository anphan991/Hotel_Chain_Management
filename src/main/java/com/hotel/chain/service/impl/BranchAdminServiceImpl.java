package com.hotel.chain.service.impl;

import com.hotel.chain.dto.request.BranchFormRequest;
import com.hotel.chain.dto.response.BranchAdminRowDTO;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.exception.DuplicateResourceException;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.service.BranchAdminService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class BranchAdminServiceImpl implements BranchAdminService {

    private final HotelBranchRepository branchRepository;

    public BranchAdminServiceImpl(HotelBranchRepository branchRepository) {
        this.branchRepository = branchRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BranchAdminRowDTO> searchBranches(String keyword, Boolean active, Pageable pageable) {
        String normalizedKeyword = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase() : null;

        List<BranchAdminRowDTO> filtered = branchRepository.findAll().stream()
            .filter(b -> active == null || Boolean.TRUE.equals(active) == Boolean.TRUE.equals(b.getIsActive()))
            .filter(b -> normalizedKeyword == null || matchesKeyword(b, normalizedKeyword))
            .sorted((a, b) -> Long.compare(
                a.getId() != null ? a.getId() : 0L,
                b.getId() != null ? b.getId() : 0L))
            .map(this::toRow)
            .toList();

        int fromIndex = Math.min((int) pageable.getOffset(), filtered.size());
        int toIndex = Math.min(fromIndex + pageable.getPageSize(), filtered.size());
        return new PageImpl<>(filtered.subList(fromIndex, toIndex), pageable, filtered.size());
    }

    @Override
    @Transactional(readOnly = true)
    public BranchAdminRowDTO getBranchRow(Long branchId) {
        return toRow(findBranch(branchId));
    }

    @Override
    @Transactional
    public void createBranch(BranchFormRequest form) {
        String branchCode = form.getBranchCode().trim();
        if (branchRepository.existsByBranchCodeIgnoreCase(branchCode)) {
            throw new DuplicateResourceException("branchCode",
                "Mã chi nhánh '" + branchCode + "' đã tồn tại trong hệ thống.");
        }

        branchRepository.save(HotelBranch.builder()
            .branchCode(branchCode)
            .branchName(form.getBranchName().trim())
            .address(form.getAddress().trim())
            .city(form.getCity().trim())
            .phone(form.getPhone().trim())
            .email(normalizeEmail(form.getEmail()))
            .imageUrl(StringUtils.hasText(form.getImageUrl()) ? form.getImageUrl().trim() : null)
            .starRating(form.getStarRating())
            .description(StringUtils.hasText(form.getDescription()) ? form.getDescription().trim() : null)
            .isActive(Boolean.TRUE.equals(form.getIsActive()))
            .build());
    }

    @Override
    @Transactional
    public void updateBranch(Long branchId, BranchFormRequest form) {
        HotelBranch branch = findBranch(branchId);
        String branchCode = form.getBranchCode().trim();

        if (!branchCode.equalsIgnoreCase(branch.getBranchCode())
            && branchRepository.existsByBranchCodeIgnoreCase(branchCode)) {
            throw new DuplicateResourceException("branchCode",
                "Mã chi nhánh '" + branchCode + "' đã tồn tại trong hệ thống.");
        }

        branch.setBranchCode(branchCode);
        branch.setBranchName(form.getBranchName().trim());
        branch.setAddress(form.getAddress().trim());
        branch.setCity(form.getCity().trim());
        branch.setPhone(form.getPhone().trim());
        branch.setEmail(normalizeEmail(form.getEmail()));
        branch.setImageUrl(StringUtils.hasText(form.getImageUrl()) ? form.getImageUrl().trim() : null);
        branch.setStarRating(form.getStarRating());
        branch.setDescription(StringUtils.hasText(form.getDescription()) ? form.getDescription().trim() : null);
        branch.setIsActive(Boolean.TRUE.equals(form.getIsActive()));
        branchRepository.save(branch);
    }

    @Override
    @Transactional
    public void toggleActive(Long branchId) {
        HotelBranch branch = findBranch(branchId);
        branch.setIsActive(!Boolean.TRUE.equals(branch.getIsActive()));
        branchRepository.save(branch);
    }

    private HotelBranch findBranch(Long branchId) {
        return branchRepository.findById(branchId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chi nhánh #" + branchId));
    }

    private String normalizeEmail(String email) {
        return StringUtils.hasText(email) ? email.trim().toLowerCase() : null;
    }

    private boolean matchesKeyword(HotelBranch branch, String keyword) {
        return contains(branch.getBranchCode(), keyword)
            || contains(branch.getBranchName(), keyword)
            || contains(branch.getCity(), keyword)
            || contains(branch.getAddress(), keyword)
            || contains(branch.getPhone(), keyword)
            || contains(branch.getEmail(), keyword);
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase().contains(keyword);
    }

    private BranchAdminRowDTO toRow(HotelBranch branch) {
        return BranchAdminRowDTO.builder()
            .id(branch.getId())
            .branchCode(branch.getBranchCode())
            .branchName(branch.getBranchName())
            .address(branch.getAddress())
            .city(branch.getCity())
            .phone(branch.getPhone())
            .email(branch.getEmail())
            .starRating(branch.getStarRating())
            .imageUrl(branch.getImageUrl())
            .description(branch.getDescription())
            .active(Boolean.TRUE.equals(branch.getIsActive()))
            .createdAt(branch.getCreatedAt())
            .build();
    }
}
