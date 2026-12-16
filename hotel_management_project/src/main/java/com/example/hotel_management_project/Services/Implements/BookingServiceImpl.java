package com.example.hotel_management_project.Services.Implements;

import com.example.hotel_management_project.Converter.BookingConverter;
import com.example.hotel_management_project.DTO.CustomException;
import com.example.hotel_management_project.DTO.Request.BookingRequest;
import com.example.hotel_management_project.DTO.Request.CheckInRequest;
import com.example.hotel_management_project.DTO.Response.BookingResponse;
import com.example.hotel_management_project.DTO.Response.PageResponse;
import com.example.hotel_management_project.Models.Entity.Booking;
import com.example.hotel_management_project.Models.Entity.Customer;
import com.example.hotel_management_project.Models.Entity.Room;
import com.example.hotel_management_project.Models.Enums.BookingStatus;
import com.example.hotel_management_project.Models.Enums.ErrorCode;
import com.example.hotel_management_project.Models.Enums.RoomStatus;
import com.example.hotel_management_project.Repository.BookingRepo;
import com.example.hotel_management_project.Repository.CustomerRepo;
import com.example.hotel_management_project.Repository.InvoiceRepo;
import com.example.hotel_management_project.Repository.RoomRepo;
import com.example.hotel_management_project.Services.BookingService;
import com.example.hotel_management_project.Services.HotelAutomationService;
import com.example.hotel_management_project.Utils.BookingScheduleUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private final BookingRepo bookingRepo;
    private final CustomerRepo customerRepo;
    private final RoomRepo roomRepo;
    private final InvoiceRepo invoiceRepo;
    private final BookingConverter bookingConverter;
    private final HotelAutomationService hotelAutomationService;

    @Override
    @Transactional
    public BookingResponse createBooking(BookingRequest request) {
        Customer customer = customerRepo.findById(request.getCustomerId())
                .orElseThrow(() -> new CustomException(ErrorCode.CUSTOMER_NOT_FOUND));

        Room room = roomRepo.findById(request.getRoomId())
                .orElseThrow(() -> new CustomException(ErrorCode.ROOM_NOT_FOUND));

        if (request.getCheckInDate() != null && request.getCheckInDate().isBefore(LocalDate.now())) {
            throw new CustomException(ErrorCode.INVALID_BOOKING_DATE);
        }

        if (request.getCheckInDate() != null && request.getExpectedCheckOutDate() != null
                && request.getExpectedCheckOutDate().isBefore(request.getCheckInDate())) {
            throw new CustomException(ErrorCode.INVALID_BOOKING_DATE);
        }

        // Kiểm tra số lượng người ở không vượt quá số người tối đa của loại phòng
        Integer numGuests = request.getNumberOfGuests() != null ? request.getNumberOfGuests() : 1;
        if (room.getRoomType() != null && room.getRoomType().getMaxOccupancy() != null) {
            if (numGuests > room.getRoomType().getMaxOccupancy()) {
                throw new CustomException(ErrorCode.EXCEED_MAX_GUESTS);
            }
        }

        // Chuẩn nghiệp vụ PMS: Đặt phòng mới luôn ở trạng thái ĐẶT TRƯỚC (DAT_TRUOC),
        // KHÔNG có Ngày nhận thực tế (chỉ ghi nhận khi nhân viên thực hiện thao tác
        // Nhận phòng / Check-in).
        LocalDate checkInDate = request.getCheckInDate() != null ? request.getCheckInDate() : LocalDate.now();
        LocalDate expectedOutDate = request.getExpectedCheckOutDate();
        validateRoomAvailableForBooking(room, null, checkInDate, expectedOutDate);

        request.setStatus(BookingStatus.DAT_TRUOC);
        request.setActualCheckInTime(null);
        request.setActualCheckOutTime(null);

        // Chỉ chuyển phòng sang ĐẶT TRƯỚC ngay nếu ngày nhận <= hôm nay;
        // đơn đặt trước cho ngày tương lai vẫn giữ trạng thái hiện tại của phòng (VD:
        // TRONG) để khách hôm nay thuê được.
        if (room.getStatus() == RoomStatus.TRONG && !checkInDate.isAfter(LocalDate.now())) {
            room.setStatus(RoomStatus.DAT_TRUOC);
            roomRepo.save(room);
        }

        Booking booking = bookingConverter.toBookingEntity(request, customer, room);
        booking.setStatus(BookingStatus.DAT_TRUOC);
        booking.setActualCheckInTime(null);
        booking.setActualCheckOutTime(null);
        Booking saved = bookingRepo.save(booking);
        return bookingConverter.toBookingResponse(saved);
    }

    @Override
    @Transactional
    public BookingResponse updateBooking(Long id, BookingRequest request) {
        Booking booking = bookingRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.BOOKING_NOT_FOUND));

        Customer customer = null;
        if (request.getCustomerId() != null) {
            customer = customerRepo.findById(request.getCustomerId())
                    .orElseThrow(() -> new CustomException(ErrorCode.CUSTOMER_NOT_FOUND));
        }

        Room oldRoom = booking.getRoom();
        Room newRoom = null;
        if (request.getRoomId() != null) {
            newRoom = roomRepo.findById(request.getRoomId())
                    .orElseThrow(() -> new CustomException(ErrorCode.ROOM_NOT_FOUND));
            if (newRoom.getStatus() == RoomStatus.DANG_BAO_TRI) {
                throw new CustomException(ErrorCode.ROOM_UNDER_MAINTENANCE);
            }
        }

        LocalDate effectiveIn = request.getCheckInDate() != null ? request.getCheckInDate() : booking.getCheckInDate();
        LocalDate effectiveOut = request.getExpectedCheckOutDate() != null ? request.getExpectedCheckOutDate()
                : booking.getExpectedCheckOutDate();
        if (effectiveIn != null && effectiveOut != null && effectiveOut.isBefore(effectiveIn)) {
            throw new CustomException(ErrorCode.INVALID_BOOKING_DATE);
        }

        BookingStatus oldStatus = booking.getStatus();
        BookingStatus newStatus = request.getStatus();
        BookingStatus effectiveStatus = newStatus != null ? newStatus : oldStatus;

        if (effectiveStatus == BookingStatus.DAT_TRUOC
                && request.getCheckInDate() != null
                && !request.getCheckInDate().equals(booking.getCheckInDate())
                && request.getCheckInDate().isBefore(LocalDate.now())) {
            throw new CustomException(ErrorCode.INVALID_BOOKING_DATE,
                    "Ngày nhận phòng dự kiến không được nhỏ hơn ngày hôm nay.");
        }

        // Kiểm tra số lượng người ở không vượt quá số người tối đa của loại phòng
        Room checkRoom = newRoom != null ? newRoom : oldRoom;
        Integer numGuests = request.getNumberOfGuests() != null ? request.getNumberOfGuests()
                : booking.getNumberOfGuests();
        if (checkRoom != null && checkRoom.getRoomType() != null && checkRoom.getRoomType().getMaxOccupancy() != null) {
            if (numGuests != null && numGuests > checkRoom.getRoomType().getMaxOccupancy()) {
                throw new CustomException(ErrorCode.EXCEED_MAX_GUESTS);
            }
        }

        boolean isRoomChanged = newRoom != null && (oldRoom == null || !newRoom.getId().equals(oldRoom.getId()));
        boolean isReactivating = (oldStatus == BookingStatus.DA_HUY || oldStatus == BookingStatus.DA_TRA)
                && (effectiveStatus == BookingStatus.DAT_TRUOC || effectiveStatus == BookingStatus.DANG_O);

        if (checkRoom != null
                && (effectiveStatus == BookingStatus.DAT_TRUOC || effectiveStatus == BookingStatus.DANG_O)) {
            if (isRoomChanged || isReactivating) {
                validateRoomAvailableForBooking(checkRoom, booking.getId(), effectiveIn, effectiveOut);
            } else if (effectiveStatus == BookingStatus.DANG_O && oldStatus != BookingStatus.DANG_O) {
                if (checkRoom.getStatus() == RoomStatus.DANG_BAO_TRI) {
                    throw new CustomException(ErrorCode.ROOM_UNDER_MAINTENANCE);
                }
                if (checkRoom.getStatus() == RoomStatus.DANG_DON) {
                    throw new CustomException(ErrorCode.ROOM_NOT_READY);
                }
                if (checkRoom.getStatus() == RoomStatus.DANG_O) {
                    throw new CustomException(ErrorCode.ROOM_ALREADY_OCCUPIED);
                }
                ensureNoOtherActiveBooking(checkRoom.getId(), booking.getId(), effectiveIn, effectiveOut);
            } else {
                if (effectiveStatus == BookingStatus.DAT_TRUOC
                        && effectiveIn != null && !effectiveIn.isAfter(LocalDate.now())) {
                    if (checkRoom.getStatus() == RoomStatus.DANG_DON) {
                        throw new CustomException(ErrorCode.ROOM_NOT_READY);
                    }
                    if (checkRoom.getStatus() == RoomStatus.DANG_O) {
                        throw new CustomException(ErrorCode.ROOM_ALREADY_OCCUPIED);
                    }
                }
                ensureNoOtherActiveBooking(checkRoom.getId(), booking.getId(), effectiveIn, effectiveOut);
            }
        }

        bookingConverter.updateEntity(request, booking, customer, newRoom);
        Booking saved = bookingRepo.save(booking);

        // Giải phóng phòng cũ nếu đổi sang phòng mới
        if (isRoomChanged && oldRoom != null) {
            releaseRoomIfNoActiveBooking(oldRoom, saved.getId());
        }

        // Đồng bộ trạng thái phòng theo trạng thái đặt phòng
        Room targetRoom = saved.getRoom();
        if (targetRoom != null) {
            if (saved.getStatus() == BookingStatus.DANG_O) {
                targetRoom.setStatus(RoomStatus.DANG_O);
                boolean changed = false;
                if (saved.getActualCheckInTime() == null) {
                    LocalDateTime nowIn = LocalDateTime.now();
                    saved.setActualCheckInTime(nowIn);
                    saved.setCheckInDate(nowIn.toLocalDate());
                    changed = true;
                }
                if (request.getActualCheckOutTime() == null && saved.getExpectedCheckOutDate() != null) {
                    boolean isDefaultNoon = saved.getActualCheckOutTime() == null
                            || (request.getExpectedCheckOutDate() != null
                                    && saved.getActualCheckOutTime().toLocalTime().equals(LocalTime.of(12, 0)));
                    if (isDefaultNoon) {
                        LocalDateTime refIn = saved.getActualCheckInTime();
                        LocalDateTime checkoutAtNoon = saved.getExpectedCheckOutDate().atTime(12, 0);
                        LocalDateTime nextActualOut = !checkoutAtNoon.isBefore(refIn) ? checkoutAtNoon : null;
                        if (!java.util.Objects.equals(saved.getActualCheckOutTime(), nextActualOut)) {
                            saved.setActualCheckOutTime(nextActualOut);
                            changed = true;
                        }
                    }
                }
                if (changed) {
                    saved = bookingRepo.save(saved);
                }
                roomRepo.save(targetRoom);
            } else if (saved.getStatus() == BookingStatus.DAT_TRUOC) {
                if (saved.getActualCheckInTime() != null || saved.getActualCheckOutTime() != null) {
                    saved.setActualCheckInTime(null);
                    saved.setActualCheckOutTime(null);
                    saved = bookingRepo.save(saved);
                }
                releaseRoomIfNoActiveBooking(targetRoom, null);
            } else if (saved.getStatus() == BookingStatus.DA_TRA) {
                if (saved.getActualCheckOutTime() == null) {
                    saved.setActualCheckOutTime(LocalDateTime.now());
                    saved = bookingRepo.save(saved);
                }
                final Long currentSavedId = saved.getId();
                List<Booking> otherActive = bookingRepo.findByRoomIdAndStatusIn(
                        targetRoom.getId(), List.of(BookingStatus.DANG_O)).stream()
                        .filter(b -> !b.getId().equals(currentSavedId))
                        .toList();
                if (otherActive.isEmpty() && targetRoom.getStatus() != RoomStatus.DANG_BAO_TRI) {
                    targetRoom.setStatus(RoomStatus.DANG_DON);
                    roomRepo.save(targetRoom);
                }
            } else if (saved.getStatus() == BookingStatus.DA_HUY) {
                releaseRoomIfNoActiveBooking(targetRoom, saved.getId());
            }
        }

        return bookingConverter.toBookingResponse(saved);
    }

    @Override
    public PageResponse<BookingResponse> getAllBookings(Pageable pageable) {
        hotelAutomationService.autoCheckoutAndCleanRooms();

        Page<Booking> page = bookingRepo.findAllWithDetails(pageable);
        List<BookingResponse> content = page.getContent().stream()
                .map(bookingConverter::toBookingResponse)
                .collect(Collectors.toList());

        return PageResponse.<BookingResponse>builder()
                .pageNo(page.getNumber() + 1)
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .content(content)
                .build();
    }

    @Override
    public PageResponse<BookingResponse> searchBookings(String keyword, String statusStr, Pageable pageable) {
        return searchBookings(keyword, statusStr, null, null, pageable);
    }

    @Override
    public PageResponse<BookingResponse> searchBookings(String keyword, String statusStr, Long roomTypeId, Long roomId,
            Pageable pageable) {
        hotelAutomationService.autoCheckoutAndCleanRooms();

        BookingStatus status = null;
        if (statusStr != null && !statusStr.isBlank() && !"Tất cả trạng thái".equalsIgnoreCase(statusStr.trim())) {
            try {
                status = BookingStatus.valueOf(statusStr.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                try {
                    status = BookingStatus.fromLabel(statusStr.trim());
                } catch (IllegalArgumentException ignored) {
                }
            }
        }

        String kw = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;

        Page<Booking> page = bookingRepo.searchBookings(kw, status, roomTypeId, roomId, pageable);
        List<BookingResponse> content = page.getContent().stream()
                .map(bookingConverter::toBookingResponse)
                .collect(Collectors.toList());

        return PageResponse.<BookingResponse>builder()
                .pageNo(page.getNumber() + 1)
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .content(content)
                .build();
    }

    @Override
    public BookingResponse getBookingById(Long id) {
        hotelAutomationService.autoCheckoutAndCleanRooms();

        Booking booking = bookingRepo.findByIdWithDetails(id)
                .orElseThrow(() -> new CustomException(ErrorCode.BOOKING_NOT_FOUND));
        return bookingConverter.toBookingResponse(booking);
    }

    @Override
    @Transactional
    public BookingResponse checkIn(CheckInRequest request) {
        if (request == null || request.getBookingId() == null) {
            throw new CustomException(ErrorCode.BOOKING_NOT_FOUND);
        }
        Booking booking = bookingRepo.findById(request.getBookingId())
                .orElseThrow(() -> new CustomException(ErrorCode.BOOKING_NOT_FOUND));

        if (booking.getStatus() == BookingStatus.DA_HUY || booking.getStatus() == BookingStatus.DA_TRA) {
            throw new CustomException(ErrorCode.BOOKING_CANNOT_CANCEL_OR_CHECKIN);
        }

        LocalDateTime effectiveActualIn = request.getActualCheckInTime() != null
                ? request.getActualCheckInTime()
                : LocalDateTime.now();
        LocalDate checkInToday = effectiveActualIn.toLocalDate();

        LocalDate newOutDate = request.getActualCheckOutDate() != null
                ? request.getActualCheckOutDate()
                : request.getExpectedCheckOutDate();
        if (newOutDate != null && newOutDate.isBefore(checkInToday)) {
            throw new CustomException(ErrorCode.INVALID_BOOKING_DATE);
        }
        LocalDate targetOutDate = newOutDate;
        if (targetOutDate == null) {
            LocalDate plannedOut = booking.getExpectedCheckOutDate();
            targetOutDate = (plannedOut != null && !plannedOut.isBefore(checkInToday))
                    ? plannedOut
                    : checkInToday.plusDays(1);
        }

        Room room = booking.getRoom();
        if (room != null) {
            if (room.getStatus() == RoomStatus.DANG_BAO_TRI) {
                throw new CustomException(ErrorCode.ROOM_UNDER_MAINTENANCE);
            }
            if (room.getStatus() == RoomStatus.DANG_DON) {
                throw new CustomException(ErrorCode.ROOM_NOT_READY);
            }
            if (booking.getStatus() != BookingStatus.DANG_O && room.getStatus() == RoomStatus.DANG_O) {
                throw new CustomException(ErrorCode.ROOM_ALREADY_OCCUPIED);
            }
            ensureNoOtherActiveBooking(room.getId(), booking.getId(), checkInToday, targetOutDate);

            room.setStatus(RoomStatus.DANG_O);
            roomRepo.save(room);
        }

        // Quy định nhận phòng: lấy ngày hiện tại làm ngày nhận phòng,
        // ngày trả thực tế theo ngày dự kiến trả lúc 12:00 trưa.
        booking.setStatus(BookingStatus.DANG_O);
        booking.setCheckInDate(checkInToday);
        booking.setActualCheckInTime(effectiveActualIn);
        booking.setExpectedCheckOutDate(targetOutDate);
        LocalDateTime checkoutAtNoon = targetOutDate.atTime(12, 0);
        booking.setActualCheckOutTime(!checkoutAtNoon.isBefore(effectiveActualIn) ? checkoutAtNoon : null);

        if (request.getNote() != null && !request.getNote().isBlank()) {
            booking.setNote(request.getNote());
        }

        Booking saved = bookingRepo.save(booking);
        return bookingConverter.toBookingResponse(saved);
    }

    @Override
    @Transactional
    public BookingResponse checkIn(Long id) {
        return checkIn(CheckInRequest.builder()
                .bookingId(id)
                .actualCheckInTime(LocalDateTime.now())
                .build());
    }

    @Override
    @Transactional
    public BookingResponse checkOut(Long id) {
        Booking booking = bookingRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.BOOKING_NOT_FOUND));

        booking.setStatus(BookingStatus.DA_TRA);
        booking.setActualCheckOutTime(LocalDateTime.now());

        if (booking.getRoom() != null && booking.getRoom().getStatus() != RoomStatus.DANG_BAO_TRI) {
            booking.getRoom().setStatus(RoomStatus.DANG_DON);
            roomRepo.save(booking.getRoom());
        }

        Booking saved = bookingRepo.save(booking);
        return bookingConverter.toBookingResponse(saved);
    }

    @Override
    @Transactional
    public BookingResponse cancelBooking(Long id) {
        Booking booking = bookingRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.BOOKING_NOT_FOUND));

        if (booking.getStatus() == BookingStatus.DA_TRA) {
            throw new CustomException(ErrorCode.BOOKING_CANNOT_CANCEL_OR_CHECKIN);
        }

        booking.setStatus(BookingStatus.DA_HUY);
        Booking saved = bookingRepo.save(booking);

        // Chuyển trạng thái đặt phòng sang Đã hủy -> Tự động chuyển phòng sang Trống
        // (nếu không còn đơn giữ phòng khác)
        if (saved.getRoom() != null) {
            releaseRoomIfNoActiveBooking(saved.getRoom(), saved.getId());
        }

        return bookingConverter.toBookingResponse(saved);
    }

    @Override
    @Transactional
    public void deleteBooking(Long id) {
        Booking booking = bookingRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.BOOKING_NOT_FOUND));
        if (invoiceRepo.existsByBookingId(id)) {
            throw new CustomException(ErrorCode.BOOKING_HAS_INVOICES);
        }
        Room room = booking.getRoom();
        bookingRepo.delete(booking);
        if (room != null) {
            releaseRoomIfNoActiveBooking(room, id);
        }
    }

    /**
     * Kiểm tra phòng khả dụng cho khoảng ngày [targetStart, targetEnd):
     * - Đặt ngay hôm nay (targetStart <= today): phòng hiện tại phải ở trạng thái
     * TRONG.
     * - Đặt trước cho ngày tương lai (targetStart > today): chỉ cần không trùng
     * lịch với các đơn DANG_O / DAT_TRUOC hiện có.
     */
    private void validateRoomAvailableForBooking(Room room, Long excludeBookingId, LocalDate targetStart,
            LocalDate targetEnd) {
        if (room.getStatus() == RoomStatus.DANG_BAO_TRI) {
            throw new CustomException(ErrorCode.ROOM_UNDER_MAINTENANCE);
        }
        LocalDate effectiveStart = targetStart != null ? targetStart : LocalDate.now();
        if (!effectiveStart.isAfter(LocalDate.now()) && room.getStatus() == RoomStatus.DANG_DON) {
            throw new CustomException(ErrorCode.ROOM_NOT_READY);
        }
        ensureNoOtherActiveBooking(room.getId(), excludeBookingId, effectiveStart, targetEnd);
        if (!effectiveStart.isAfter(LocalDate.now())) {
            if (room.getStatus() == RoomStatus.DANG_O) {
                throw new CustomException(ErrorCode.ROOM_ALREADY_OCCUPIED);
            }
            if (room.getStatus() == RoomStatus.DAT_TRUOC) {
                throw new CustomException(ErrorCode.ROOM_ALREADY_RESERVED);
            }
        }
    }

    private void ensureNoOtherActiveBooking(Long roomId, Long excludeBookingId, LocalDate targetStart,
            LocalDate targetEnd) {
        LocalDate today = LocalDate.now();
        LocalDate queryStart = targetStart != null ? targetStart : today;
        LocalDate queryEnd = (targetEnd != null && !targetEnd.isBefore(queryStart)) ? targetEnd : queryStart;
        List<Booking> activeList = bookingRepo.findByRoomIdAndStatusIn(
                roomId, List.of(BookingStatus.DANG_O, BookingStatus.DAT_TRUOC));
        for (Booking b : activeList) {
            if (excludeBookingId != null && excludeBookingId.equals(b.getId())) {
                continue;
            }
            String roomLabel = (b.getRoom() != null && b.getRoom().getRoomNumber() != null)
                    ? "Phòng " + b.getRoom().getRoomNumber()
                    : "Phòng";
            String custLabel = (b.getCustomer() != null && b.getCustomer().getFullName() != null)
                    ? " của khách " + b.getCustomer().getFullName()
                    : "";

            if (b.getStatus() == BookingStatus.DANG_O) {
                LocalDate stayStart = b.getActualCheckInTime() != null
                        ? b.getActualCheckInTime().toLocalDate()
                        : (b.getCheckInDate() != null ? b.getCheckInDate() : today);
                LocalDate rawOut = b.getExpectedCheckOutDate();
                LocalDate stayEnd = (rawOut != null && !rawOut.isBefore(today)) ? rawOut : today.plusDays(1);
                if (!queryStart.isAfter(today) || datesOverlap(stayStart, stayEnd, queryStart, queryEnd)) {
                    String outStr = rawOut != null ? rawOut.format(BookingScheduleUtil.VN_FULL_DATE) : "chưa xác định";
                    throw new CustomException(ErrorCode.ROOM_ALREADY_OCCUPIED,
                            roomLabel + " hiện đang có khách lưu trú" + custLabel
                                    + " (dự kiến trả " + outStr + "), không thể đặt hoặc nhận phòng trùng ngày!");
                }
            }
            if (b.getStatus() == BookingStatus.DAT_TRUOC) {
                LocalDate bStart = b.getCheckInDate();
                LocalDate bEnd = b.getExpectedCheckOutDate();
                if (datesOverlap(bStart, bEnd, queryStart, queryEnd)) {
                    String inStr = bStart != null ? bStart.format(BookingScheduleUtil.VN_FULL_DATE) : "—";
                    String outStr = (bEnd != null ? bEnd : bStart) != null
                            ? (bEnd != null ? bEnd : bStart).format(BookingScheduleUtil.VN_FULL_DATE)
                            : "—";
                    throw new CustomException(ErrorCode.ROOM_ALREADY_RESERVED,
                            roomLabel + " đã có đơn đặt trước trùng khoảng ngày ("
                                    + inStr + " → " + outStr + custLabel
                                    + "). Vui lòng chọn phòng khác hoặc khoảng ngày không trùng!");
                }
            }
        }
    }

    private boolean datesOverlap(LocalDate s1, LocalDate e1, LocalDate s2, LocalDate e2) {
        if (s1 == null || s2 == null) {
            return true;
        }
        LocalDate effE1 = e1 != null ? e1 : s1.plusDays(1);
        LocalDate effE2 = e2 != null ? e2 : s2.plusDays(1);
        return BookingScheduleUtil.isOverlapping(s1, effE1, s2, effE2);
    }

    /**
     * Giải phóng phòng về TRONG khi hủy hoặc đổi phòng nếu không còn lượt ở hoặc
     * đặt trước đến hạn hôm nay.
     */
    private void releaseRoomIfNoActiveBooking(Room room, Long excludeBookingId) {
        if (room == null || room.getStatus() == RoomStatus.DANG_BAO_TRI) {
            return;
        }
        LocalDate today = LocalDate.now();
        List<Booking> remaining = bookingRepo.findByRoomIdAndStatusIn(
                room.getId(), List.of(BookingStatus.DANG_O, BookingStatus.DAT_TRUOC)).stream()
                .filter(b -> excludeBookingId == null || !excludeBookingId.equals(b.getId()))
                .toList();

        boolean hasStaying = remaining.stream().anyMatch(b -> b.getStatus() == BookingStatus.DANG_O);
        boolean hasReservedDueToday = remaining.stream().anyMatch(b -> b.getStatus() == BookingStatus.DAT_TRUOC
                && b.getCheckInDate() != null
                && !b.getCheckInDate().isAfter(today));

        if (hasStaying) {
            room.setStatus(RoomStatus.DANG_O);
        } else if (room.getStatus() == RoomStatus.DANG_DON) {
            // Giữ nguyên trạng thái đang dọn cho đến khi buồng phòng hoàn tất
            return;
        } else if (hasReservedDueToday) {
            room.setStatus(RoomStatus.DAT_TRUOC);
        } else {
            room.setStatus(RoomStatus.TRONG);
        }
        roomRepo.save(room);
    }
}
