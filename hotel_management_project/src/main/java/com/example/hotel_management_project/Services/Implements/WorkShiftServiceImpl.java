package com.example.hotel_management_project.Services.Implements;

import com.example.hotel_management_project.Converter.WorkShiftConverter;
import com.example.hotel_management_project.DTO.CustomException;
import com.example.hotel_management_project.DTO.Request.WorkShiftRequest;
import com.example.hotel_management_project.DTO.Response.PageResponse;
import com.example.hotel_management_project.DTO.Response.WorkShiftResponse;
import com.example.hotel_management_project.Models.Entity.WorkShift;
import com.example.hotel_management_project.Models.Enums.ErrorCode;
import com.example.hotel_management_project.Repository.WorkShiftRepo;
import com.example.hotel_management_project.Services.WorkShiftService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class WorkShiftServiceImpl implements WorkShiftService {
    private WorkShiftRepo workShiftRepo;
    private WorkShiftConverter workShiftConverter;

    public WorkShiftServiceImpl(WorkShiftConverter workShiftConverter, WorkShiftRepo workShiftRepo) {
        this.workShiftConverter = workShiftConverter;
        this.workShiftRepo = workShiftRepo;
    }

    @Override
    public PageResponse<WorkShiftResponse> getAllWorkShifts(Pageable pageable) {
        Page<WorkShift> page = workShiftRepo.findByActiveTrue(pageable);
        List<WorkShiftResponse> content = page.getContent().stream()
                .map(workShiftConverter::toWorkShiftResponse)
                .collect(Collectors.toList());

        return PageResponse.<WorkShiftResponse>builder()
                .pageNo(page.getNumber() + 1)
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .content(content)
                .build();
    }

    @Override
    public PageResponse<WorkShiftResponse> searchWorkShifts(String keyword, Pageable pageable) {
        String kw = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;
        Page<WorkShift> page = workShiftRepo.searchWorkShifts(kw, pageable);
        List<WorkShiftResponse> content = page.getContent().stream()
                .map(workShiftConverter::toWorkShiftResponse)
                .collect(Collectors.toList());

        return PageResponse.<WorkShiftResponse>builder()
                .pageNo(page.getNumber() + 1)
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .content(content)
                .build();
    }

    @Override
    @Transactional
    public WorkShiftResponse createWorkShift(WorkShiftRequest workShiftRequest) {
        validateWorkShift(workShiftRequest, null);
        WorkShift workShift = workShiftConverter.toWorkShiftEntity(workShiftRequest);
        if (workShift.getActive() == null) {
            workShift.setActive(true);
        }
        WorkShift savedWorkShift = workShiftRepo.save(workShift);
        return workShiftConverter.toWorkShiftResponse(savedWorkShift);
    }

    @Override
    @Transactional
    public WorkShiftResponse updateWorkShift(Long id, WorkShiftRequest workShiftRequest) {
        WorkShift existingWorkShift = workShiftRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.WORK_SHIFT_NOT_FOUND));
        validateWorkShift(workShiftRequest, id);
        existingWorkShift.setShiftName(workShiftRequest.getName());
        existingWorkShift.setStartTime(workShiftRequest.getStartTime());
        existingWorkShift.setEndTime(workShiftRequest.getEndTime());

        WorkShift workShift = workShiftRepo.save(existingWorkShift);
        return workShiftConverter.toWorkShiftResponse(workShift);
    }

    @Override
    @Transactional
    public void deleteWorkShiftById(Long id) {
        WorkShift workShift = workShiftRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.WORK_SHIFT_NOT_FOUND));
        workShift.setActive(false);
        workShiftRepo.save(workShift);
    }

    public void checkWorkShift(WorkShiftRequest workShiftRequest) {
        validateWorkShift(workShiftRequest, null);
    }

    private void validateWorkShift(WorkShiftRequest workShiftRequest, Long excludeId) {
        if (workShiftRequest.getStartTime() == null || workShiftRequest.getEndTime() == null
                || workShiftRequest.getStartTime().equals(workShiftRequest.getEndTime())) {
            throw new CustomException(ErrorCode.INVALID_WORK_SHIFT_TIME,
                    "Giờ kết thúc phải khác giờ bắt đầu (hỗ trợ cả ca qua đêm như 22:00 – 06:00)");
        }

        String normalizedName = workShiftRequest.getName() != null ? workShiftRequest.getName().trim() : "";
        boolean nameExists = excludeId == null
                ? workShiftRepo.existsByShiftNameIgnoreCaseAndActiveTrue(normalizedName)
                : workShiftRepo.existsByShiftNameIgnoreCaseAndActiveTrueAndIdNot(normalizedName, excludeId);
        if (nameExists) {
            throw new CustomException(ErrorCode.WORK_SHIFT_EXISTED);
        }

        boolean timeExists = excludeId == null
                ? workShiftRepo.existsByStartTimeAndEndTimeAndActiveTrue(
                        workShiftRequest.getStartTime(), workShiftRequest.getEndTime())
                : workShiftRepo.existsByStartTimeAndEndTimeAndActiveTrueAndIdNot(
                        workShiftRequest.getStartTime(), workShiftRequest.getEndTime(), excludeId);
        if (timeExists) {
            throw new CustomException(ErrorCode.WORK_SHIFT_TIME_OVERLAPPED);
        }
    }
}
