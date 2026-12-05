package com.example.hotel_management_project.Services.Implements;

import com.example.hotel_management_project.Converter.ShiftAssignmentConverter;
import com.example.hotel_management_project.DTO.CustomException;
import com.example.hotel_management_project.DTO.Request.ShiftAssignmentBatchRequest;
import com.example.hotel_management_project.DTO.Request.ShiftAssignmentRequest;
import com.example.hotel_management_project.DTO.Response.PageResponse;
import com.example.hotel_management_project.DTO.Response.ShiftAssignmentResponse;
import com.example.hotel_management_project.Models.Entity.ShiftAssignment;
import com.example.hotel_management_project.Models.Entity.Staff;
import com.example.hotel_management_project.Models.Entity.WorkShift;
import com.example.hotel_management_project.Models.Enums.ErrorCode;
import com.example.hotel_management_project.Repository.AttendanceRepo;
import com.example.hotel_management_project.Repository.ShiftAssignmentRepo;
import com.example.hotel_management_project.Repository.StaffRepo;
import com.example.hotel_management_project.Repository.WorkShiftRepo;
import com.example.hotel_management_project.Services.ShiftAssignmentService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ShiftAssignmentServiceImpl implements ShiftAssignmentService {

    private static final DateTimeFormatter VN_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final long MAX_BATCH_DAYS = 90;

    private final ShiftAssignmentRepo shiftAssignmentRepo;
    private final StaffRepo staffRepo;
    private final WorkShiftRepo workShiftRepo;
    private final AttendanceRepo attendanceRepo;
    private final ShiftAssignmentConverter shiftAssignmentConverter;

    public ShiftAssignmentServiceImpl(ShiftAssignmentRepo shiftAssignmentRepo,
                                     StaffRepo staffRepo,
                                     WorkShiftRepo workShiftRepo,
                                     AttendanceRepo attendanceRepo,
                                     ShiftAssignmentConverter shiftAssignmentConverter) {
        this.shiftAssignmentRepo = shiftAssignmentRepo;
        this.staffRepo = staffRepo;
        this.workShiftRepo = workShiftRepo;
        this.attendanceRepo = attendanceRepo;
        this.shiftAssignmentConverter = shiftAssignmentConverter;
    }

    @Override
    @Transactional
    public ShiftAssignmentResponse createShiftAssignment(ShiftAssignmentRequest request) {
        Staff staff = requireActiveStaff(request.getStaffId());
        WorkShift workShift = requireActiveShift(request.getWorkShiftId());

        List<ShiftAssignment> nearby = shiftAssignmentRepo.findByStaffIdAndWorkDateBetweenWithShift(
                staff.getId(), request.getWorkDate().minusDays(1), request.getWorkDate().plusDays(1));
        String conflictMsg = findConflictMessage(staff, workShift, request.getWorkDate(), nearby, null);
        if (conflictMsg != null) {
            boolean exactSame = nearby.stream().anyMatch(sa ->
                    sa.getWorkDate().equals(request.getWorkDate())
                            && sa.getWorkShift().getId().equals(workShift.getId()));
            throw new CustomException(
                    exactSame ? ErrorCode.SHIFT_ASSIGNMENT_EXISTED : ErrorCode.SHIFT_ASSIGNMENT_TIME_OVERLAP,
                    conflictMsg);
        }

        ShiftAssignment shiftAssignment = shiftAssignmentConverter.toShiftAssignmentEntity(request, staff, workShift);
        shiftAssignment = shiftAssignmentRepo.save(shiftAssignment);
        return shiftAssignmentConverter.toShiftAssignmentResponse(shiftAssignment);
    }

    @Override
    @Transactional
    public Map<String, Object> createBatchShiftAssignments(ShiftAssignmentBatchRequest request) {
        if (request.getFromDate().isAfter(request.getToDate())) {
            throw new CustomException(ErrorCode.SHIFT_ASSIGNMENT_INVALID_RANGE,
                    "Ngày kết thúc phải bằng hoặc sau ngày bắt đầu.");
        }
        long spanDays = ChronoUnit.DAYS.between(request.getFromDate(), request.getToDate()) + 1;
        if (spanDays > MAX_BATCH_DAYS) {
            throw new CustomException(ErrorCode.SHIFT_ASSIGNMENT_INVALID_RANGE,
                    "Chỉ hỗ trợ phân ca tối đa " + MAX_BATCH_DAYS + " ngày trong một lần.");
        }

        Staff staff = requireActiveStaff(request.getStaffId());
        WorkShift workShift = requireActiveShift(request.getWorkShiftId());

        Set<Integer> allowedDays = (request.getDaysOfWeek() != null && !request.getDaysOfWeek().isEmpty())
                ? request.getDaysOfWeek()
                : null;
        boolean skipExisting = request.getSkipExisting() == null || Boolean.TRUE.equals(request.getSkipExisting());

        List<LocalDate> targetDates = new ArrayList<>();
        for (LocalDate d = request.getFromDate(); !d.isAfter(request.getToDate()); d = d.plusDays(1)) {
            if (allowedDays == null || allowedDays.contains(d.getDayOfWeek().getValue())) {
                targetDates.add(d);
            }
        }
        if (targetDates.isEmpty()) {
            throw new CustomException(ErrorCode.SHIFT_ASSIGNMENT_INVALID_RANGE,
                    "Không có ngày nào trong khoảng đã chọn khớp với các thứ làm việc.");
        }

        List<ShiftAssignment> existingAndCreated = new ArrayList<>(
                shiftAssignmentRepo.findByStaffIdAndWorkDateBetweenWithShift(
                        staff.getId(), request.getFromDate().minusDays(1), request.getToDate().plusDays(1)));

        List<ShiftAssignment> toSave = new ArrayList<>();
        List<String> skippedDates = new ArrayList<>();

        for (LocalDate d : targetDates) {
            String conflictMsg = findConflictMessage(staff, workShift, d, existingAndCreated, null);
            if (conflictMsg != null) {
                if (skipExisting) {
                    skippedDates.add(d.format(VN_DATE_FMT));
                    continue;
                }
                boolean exactSame = existingAndCreated.stream().anyMatch(sa ->
                        sa.getWorkDate().equals(d) && sa.getWorkShift().getId().equals(workShift.getId()));
                throw new CustomException(
                        exactSame ? ErrorCode.SHIFT_ASSIGNMENT_EXISTED : ErrorCode.SHIFT_ASSIGNMENT_TIME_OVERLAP,
                        conflictMsg);
            }
            ShiftAssignment entity = ShiftAssignment.builder()
                    .staff(staff)
                    .workShift(workShift)
                    .workDate(d)
                    .build();
            toSave.add(entity);
            existingAndCreated.add(entity);
        }

        if (toSave.isEmpty()) {
            throw new CustomException(ErrorCode.SHIFT_ASSIGNMENT_EXISTED,
                    "Không có phân ca mới nào được tạo vì toàn bộ ngày đã chọn đều đã có ca hoặc trùng giờ.");
        }

        List<ShiftAssignment> saved = shiftAssignmentRepo.saveAll(toSave);
        List<ShiftAssignmentResponse> responses = saved.stream()
                .map(shiftAssignmentConverter::toShiftAssignmentResponse)
                .collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("createdCount", responses.size());
        result.put("skippedCount", skippedDates.size());
        result.put("skippedDates", skippedDates);
        result.put("assignments", responses);
        return result;
    }

    @Override
    @Transactional
    public ShiftAssignmentResponse updateShiftAssignment(Long id, ShiftAssignmentRequest request) {
        ShiftAssignment existing = shiftAssignmentRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.SHIFT_ASSIGNMENT_NOT_FOUND));

        Staff staff = existing.getStaff();
        if (!existing.getStaff().getId().equals(request.getStaffId())) {
            staff = requireActiveStaff(request.getStaffId());
        } else if (!Boolean.TRUE.equals(staff.getActive())) {
            throw new CustomException(ErrorCode.STAFF_INACTIVE);
        }

        WorkShift workShift = existing.getWorkShift();
        if (!existing.getWorkShift().getId().equals(request.getWorkShiftId())) {
            workShift = requireActiveShift(request.getWorkShiftId());
        }

        List<ShiftAssignment> nearby = shiftAssignmentRepo.findByStaffIdAndWorkDateBetweenWithShift(
                staff.getId(), request.getWorkDate().minusDays(1), request.getWorkDate().plusDays(1));
        String conflictMsg = findConflictMessage(staff, workShift, request.getWorkDate(), nearby, id);
        if (conflictMsg != null) {
            final Long targetShiftId = workShift.getId();
            boolean exactSame = nearby.stream().anyMatch(sa ->
                    !id.equals(sa.getId())
                            && sa.getWorkDate().equals(request.getWorkDate())
                            && sa.getWorkShift().getId().equals(targetShiftId));
            throw new CustomException(
                    exactSame ? ErrorCode.SHIFT_ASSIGNMENT_EXISTED : ErrorCode.SHIFT_ASSIGNMENT_TIME_OVERLAP,
                    conflictMsg);
        }

        shiftAssignmentConverter.updateEntity(request, existing, staff, workShift);
        existing = shiftAssignmentRepo.save(existing);
        return shiftAssignmentConverter.toShiftAssignmentResponse(existing);
    }

    private Staff requireActiveStaff(Long staffId) {
        Staff staff = staffRepo.findById(staffId)
                .orElseThrow(() -> new CustomException(ErrorCode.STAFF_NOT_FOUND));
        if (!Boolean.TRUE.equals(staff.getActive())) {
            throw new CustomException(ErrorCode.STAFF_INACTIVE);
        }
        return staff;
    }

    private WorkShift requireActiveShift(Long workShiftId) {
        WorkShift workShift = workShiftRepo.findById(workShiftId)
                .orElseThrow(() -> new CustomException(ErrorCode.WORK_SHIFT_NOT_FOUND));
        if (!Boolean.TRUE.equals(workShift.getActive())) {
            throw new CustomException(ErrorCode.WORK_SHIFT_INACTIVE);
        }
        return workShift;
    }

    private String findConflictMessage(
            Staff staff, WorkShift targetShift, LocalDate targetDate,
            List<ShiftAssignment> candidates, Long excludeId) {
        LocalDateTime[] targetInterval = toInterval(targetDate, targetShift);
        for (ShiftAssignment sa : candidates) {
            if (excludeId != null && excludeId.equals(sa.getId())) {
                continue;
            }
            WorkShift otherShift = sa.getWorkShift();
            if (otherShift == null) {
                continue;
            }
            if (sa.getWorkDate().equals(targetDate) && otherShift.getId().equals(targetShift.getId())) {
                return "Nhân viên " + staff.getFullName() + " đã được phân vào "
                        + targetShift.getShiftName() + " ngày " + targetDate.format(VN_DATE_FMT) + ".";
            }
            LocalDateTime[] otherInterval = toInterval(sa.getWorkDate(), otherShift);
            if (targetInterval[0].isBefore(otherInterval[1]) && otherInterval[0].isBefore(targetInterval[1])) {
                return "Nhân viên " + staff.getFullName() + " bị chồng lấn giờ trực: "
                        + targetShift.getShiftName() + " (" + formatShiftRange(targetShift)
                        + " ngày " + targetDate.format(VN_DATE_FMT) + ") trùng giờ với "
                        + otherShift.getShiftName() + " (" + formatShiftRange(otherShift)
                        + " ngày " + sa.getWorkDate().format(VN_DATE_FMT) + ").";
            }
        }
        return null;
    }

    private LocalDateTime[] toInterval(LocalDate workDate, WorkShift ws) {
        LocalTime start = ws.getStartTime() != null ? ws.getStartTime() : LocalTime.MIDNIGHT;
        LocalTime end = ws.getEndTime() != null ? ws.getEndTime() : LocalTime.MIDNIGHT;
        LocalDateTime startDt = LocalDateTime.of(workDate, start);
        LocalDate endDate = !end.isAfter(start) ? workDate.plusDays(1) : workDate;
        LocalDateTime endDt = LocalDateTime.of(endDate, end);
        return new LocalDateTime[] { startDt, endDt };
    }

    private String formatShiftRange(WorkShift ws) {
        String s = ws.getStartTime() != null ? ws.getStartTime().format(TIME_FMT) : "--:--";
        String e = ws.getEndTime() != null ? ws.getEndTime().format(TIME_FMT) : "--:--";
        return s + "–" + e;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ShiftAssignmentResponse> getAllShiftAssignments(Pageable pageable) {
        // ShiftAssignment không có trường active nên lấy toàn bộ danh sách phân trang (findAll)
        Page<ShiftAssignment> page = shiftAssignmentRepo.findAll(pageable);
        List<ShiftAssignmentResponse> content = page.getContent().stream()
                .map(shiftAssignmentConverter::toShiftAssignmentResponse)
                .collect(Collectors.toList());

        return PageResponse.<ShiftAssignmentResponse>builder()
                .pageNo(page.getNumber() + 1)
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .content(content)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ShiftAssignmentResponse> searchShiftAssignments(
            String staffName, Long workShiftId, LocalDate workDate, Pageable pageable) {
        // Bước 1: Chuẩn hóa từ khóa tìm kiếm tên nhân viên (cắt khoảng trắng thừa, nếu để trống thì gán null)
        String trimmedStaff = (staffName != null && !staffName.trim().isEmpty()) ? staffName.trim() : null;

        // Bước 2: Thực hiện truy vấn tìm kiếm phân trang theo các điều kiện lọc (tên nhân viên, ca làm, ngày làm việc)
        Page<ShiftAssignment> page = shiftAssignmentRepo.searchShiftAssignments(
                trimmedStaff, workShiftId, workDate, pageable);

        // Bước 3: Chuyển đổi danh sách Entity sang Response DTO
        List<ShiftAssignmentResponse> content = page.getContent().stream()
                .map(shiftAssignmentConverter::toShiftAssignmentResponse)
                .collect(Collectors.toList());

        // Bước 4: Đóng gói kết quả tìm kiếm vào PageResponse kèm thông tin phân trang (trang hiện tại, tổng trang, tổng số bản ghi)
        return PageResponse.<ShiftAssignmentResponse>builder()
                .pageNo(page.getNumber() + 1)
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .content(content)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShiftAssignmentResponse> getAllShiftAssignments() {
        return shiftAssignmentRepo.findAll().stream()
                .map(shiftAssignmentConverter::toShiftAssignmentResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteShiftAssignment(Long id) {
        // Bước 1: Kiểm tra bản ghi phân ca có tồn tại theo ID hay không
        ShiftAssignment existing = shiftAssignmentRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.SHIFT_ASSIGNMENT_NOT_FOUND));

        // Bước 2: Dọn dẹp bản ghi chấm công đính kèm (nếu có) trước để tránh lỗi ràng buộc khóa ngoại
        attendanceRepo.findByShiftAssignmentId(id).ifPresent(attendanceRepo::delete);

        // Bước 3: ShiftAssignment không có trường active nên thực hiện xóa cứng
        shiftAssignmentRepo.delete(existing);
    }
}
