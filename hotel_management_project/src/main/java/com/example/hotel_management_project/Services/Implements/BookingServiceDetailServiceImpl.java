package com.example.hotel_management_project.Services.Implements;

import com.example.hotel_management_project.Converter.BookingServiceDetailConverter;
import com.example.hotel_management_project.DTO.CustomException;
import com.example.hotel_management_project.DTO.Request.BookingServiceDetailBatchRequest;
import com.example.hotel_management_project.DTO.Request.BookingServiceDetailRequest;
import com.example.hotel_management_project.DTO.Response.BookingServiceDetailResponse;
import com.example.hotel_management_project.DTO.Response.PageResponse;
import com.example.hotel_management_project.Models.Entity.Booking;
import com.example.hotel_management_project.Models.Entity.BookingServiceDetail;
import com.example.hotel_management_project.Models.Entity.Service;
import com.example.hotel_management_project.Models.Enums.BookingStatus;
import com.example.hotel_management_project.Models.Enums.ErrorCode;
import com.example.hotel_management_project.Repository.BookingRepo;
import com.example.hotel_management_project.Repository.BookingServiceDetailRepo;
import com.example.hotel_management_project.Repository.ServiceRepo;
import com.example.hotel_management_project.Services.BookingServiceDetailService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@org.springframework.stereotype.Service
public class BookingServiceDetailServiceImpl implements BookingServiceDetailService {

    private final BookingServiceDetailRepo bookingServiceDetailRepo;
    private final BookingRepo bookingRepo;
    private final ServiceRepo serviceRepo;
    private final BookingServiceDetailConverter bookingServiceDetailConverter;

    public BookingServiceDetailServiceImpl(BookingServiceDetailRepo bookingServiceDetailRepo,
                                          BookingRepo bookingRepo,
                                          ServiceRepo serviceRepo,
                                          BookingServiceDetailConverter bookingServiceDetailConverter) {
        this.bookingServiceDetailRepo = bookingServiceDetailRepo;
        this.bookingRepo = bookingRepo;
        this.serviceRepo = serviceRepo;
        this.bookingServiceDetailConverter = bookingServiceDetailConverter;
    }

    @Override
    @Transactional
    public BookingServiceDetailResponse createDetail(BookingServiceDetailRequest request) {
        Booking booking = bookingRepo.findById(request.getBookingId())
                .orElseThrow(() -> new CustomException(ErrorCode.BOOKING_NOT_FOUND));
        validateBookingStaying(booking);

        Service service = serviceRepo.findById(request.getServiceId())
                .orElseThrow(() -> new CustomException(ErrorCode.SERVICE_NOT_FOUND));
        validateServiceActive(service);

        // Chuẩn PMS: Đơn giá áp dụng theo bảng giá niêm yết của dịch vụ
        request.setUnitPrice(service.getPrice());

        BookingServiceDetail detail = bookingServiceDetailConverter.toEntity(request, booking, service);
        detail = bookingServiceDetailRepo.save(detail);

        return bookingServiceDetailConverter.toResponse(detail);
    }

    @Override
    @Transactional
    public List<BookingServiceDetailResponse> createBatchDetails(BookingServiceDetailBatchRequest request) {
        Booking booking = bookingRepo.findById(request.getBookingId())
                .orElseThrow(() -> new CustomException(ErrorCode.BOOKING_NOT_FOUND));
        validateBookingStaying(booking);

        // Gộp các dịch vụ trùng nhau trong cùng 1 lần thêm (cộng dồn số lượng)
        Map<Long, Integer> mergedQtyByService = new LinkedHashMap<>();
        Map<Long, LocalDateTime> usedAtByService = new LinkedHashMap<>();
        for (BookingServiceDetailBatchRequest.Item item : request.getItems()) {
            mergedQtyByService.merge(item.getServiceId(), item.getQuantity(), Integer::sum);
            if (item.getUsedAt() != null) {
                usedAtByService.putIfAbsent(item.getServiceId(), item.getUsedAt());
            }
        }

        List<BookingServiceDetail> entities = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (Map.Entry<Long, Integer> entry : mergedQtyByService.entrySet()) {
            Long serviceId = entry.getKey();
            Service service = serviceRepo.findById(serviceId)
                    .orElseThrow(() -> new CustomException(ErrorCode.SERVICE_NOT_FOUND));
            validateServiceActive(service);

            entities.add(BookingServiceDetail.builder()
                    .booking(booking)
                    .service(service)
                    .quantity(entry.getValue())
                    .unitPrice(service.getPrice())
                    .usedAt(usedAtByService.getOrDefault(serviceId, now))
                    .build());
        }

        return bookingServiceDetailRepo.saveAll(entities).stream()
                .map(bookingServiceDetailConverter::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public BookingServiceDetailResponse updateDetail(Long id, BookingServiceDetailRequest request) {
        BookingServiceDetail existing = bookingServiceDetailRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.BOOKING_SERVICE_DETAIL_NOT_FOUND));

        Booking booking = existing.getBooking();
        if (request.getBookingId() != null && !existing.getBooking().getId().equals(request.getBookingId())) {
            booking = bookingRepo.findById(request.getBookingId())
                    .orElseThrow(() -> new CustomException(ErrorCode.BOOKING_NOT_FOUND));
        }
        validateBookingStaying(booking);

        Service service = existing.getService();
        if (request.getServiceId() != null && !existing.getService().getId().equals(request.getServiceId())) {
            service = serviceRepo.findById(request.getServiceId())
                    .orElseThrow(() -> new CustomException(ErrorCode.SERVICE_NOT_FOUND));
            validateServiceActive(service);
        }

        // Giữ đơn giá niêm yết của dịch vụ
        if (service != null && service.getPrice() != null) {
            request.setUnitPrice(service.getPrice());
        }

        bookingServiceDetailConverter.updateEntity(request, existing, booking, service);
        existing = bookingServiceDetailRepo.save(existing);

        return bookingServiceDetailConverter.toResponse(existing);
    }

    private void validateBookingStaying(Booking booking) {
        if (booking == null) {
            throw new CustomException(ErrorCode.BOOKING_NOT_FOUND);
        }
        if (booking.getStatus() != BookingStatus.DANG_O) {
            String reason = switch (booking.getStatus()) {
                case DAT_TRUOC -> "đang ở trạng thái Đặt trước (chưa nhận phòng). Vui lòng Nhận phòng trước khi thêm dịch vụ.";
                case DA_TRA -> "đã trả phòng.";
                case DA_HUY -> "đã bị hủy.";
                default -> "không ở trạng thái Đang lưu trú.";
            };
            throw new IllegalArgumentException("Không thể ghi nhận dịch vụ cho đơn #" + booking.getId() + " vì đơn " + reason);
        }
    }

    private void validateServiceActive(Service service) {
        if (Boolean.FALSE.equals(service.getActive())) {
            throw new IllegalArgumentException("Dịch vụ '" + service.getName() + "' hiện đang tạm ngưng phục vụ.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public BookingServiceDetailResponse getDetailById(Long id) {
        BookingServiceDetail existing = bookingServiceDetailRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.BOOKING_SERVICE_DETAIL_NOT_FOUND));
        return bookingServiceDetailConverter.toResponse(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingServiceDetailResponse> getDetailsByBookingId(Long bookingId) {
        return bookingServiceDetailRepo.findByBookingId(bookingId).stream()
                .map(bookingServiceDetailConverter::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BookingServiceDetailResponse> getAllDetails(Long bookingId, Pageable pageable) {
        Page<BookingServiceDetail> page = (bookingId != null)
                ? bookingServiceDetailRepo.findByBookingId(bookingId, pageable)
                : bookingServiceDetailRepo.findAll(pageable);
        List<BookingServiceDetailResponse> content = page.getContent().stream()
                .map(bookingServiceDetailConverter::toResponse)
                .collect(Collectors.toList());

        return PageResponse.<BookingServiceDetailResponse>builder()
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
    public PageResponse<BookingServiceDetailResponse> searchDetails(
            String keyword, Long bookingId, Long roomId, Long serviceId,
            BigDecimal minTotal, BigDecimal maxTotal, Pageable pageable) {
        Page<BookingServiceDetail> page = bookingServiceDetailRepo.searchBookingServiceDetails(
                keyword != null && !keyword.isBlank() ? keyword.trim() : null,
                bookingId,
                roomId,
                serviceId,
                minTotal,
                maxTotal,
                pageable
        );
        List<BookingServiceDetailResponse> content = page.getContent().stream()
                .map(bookingServiceDetailConverter::toResponse)
                .collect(Collectors.toList());

        return PageResponse.<BookingServiceDetailResponse>builder()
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
    public void deleteDetail(Long id) {
        BookingServiceDetail existing = bookingServiceDetailRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.BOOKING_SERVICE_DETAIL_NOT_FOUND));
        bookingServiceDetailRepo.delete(existing);
    }
}
