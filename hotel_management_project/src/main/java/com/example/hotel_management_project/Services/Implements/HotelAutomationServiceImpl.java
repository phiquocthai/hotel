package com.example.hotel_management_project.Services.Implements;

import com.example.hotel_management_project.Models.Entity.Booking;
import com.example.hotel_management_project.Models.Entity.Promotion;
import com.example.hotel_management_project.Models.Entity.Room;
import com.example.hotel_management_project.Models.Enums.BookingStatus;
import com.example.hotel_management_project.Models.Enums.RoomStatus;
import com.example.hotel_management_project.Repository.BookingRepo;
import com.example.hotel_management_project.Repository.PromotionRepo;
import com.example.hotel_management_project.Repository.RoomRepo;
import com.example.hotel_management_project.Services.HotelAutomationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class HotelAutomationServiceImpl implements HotelAutomationService {

    private final BookingRepo bookingRepo;
    private final RoomRepo roomRepo;
    private final PromotionRepo promotionRepo;

    public HotelAutomationServiceImpl(BookingRepo bookingRepo, RoomRepo roomRepo, PromotionRepo promotionRepo) {
        this.bookingRepo = bookingRepo;
        this.roomRepo = roomRepo;
        this.promotionRepo = promotionRepo;
    }

    /**
     * Tác vụ chạy ngầm định kỳ mỗi 60 giây (1 phút)
     */
    @Scheduled(fixedRate = 60000)
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void runAutomations() {
        try {
            autoCheckoutAndCleanRooms();
            autoExpirePromotions();
        } catch (Exception e) {
            log.error("Lỗi trong quá trình chạy tác vụ tự động hóa khách sạn: {}", e.getMessage(), e);
        }
    }

    /**
     * 1. Đã tắt cơ chế tự động hủy đơn đặt phòng (No-show):
     * Nhân viên lễ tân sẽ trực tiếp gọi điện cho khách; nếu khách hẹn thời gian đến,
     * đơn vẫn được giữ ở trạng thái Đặt trước để nhân viên bấm nút Nhận phòng (hoặc Hủy thủ công).
     */
    @Override
    public int autoCancelNoShowBookings() {
        return 0;
    }

    /**
     * 2. Đồng bộ trạng thái trả phòng & dọn phòng khi ĐÃ CÓ thời gian trả thực tế:
     * - Không tự ý trả phòng theo expectedCheckOutDate lúc 00:01 sáng khi khách chưa làm thủ tục trả phòng.
     * - Chỉ hoàn tất đơn sang DA_TRA và chuyển phòng sang DANG_DON khi actualCheckOutTime <= hiện tại.
     * - Đồng bộ phòng cho đơn Đang ở (DANG_O) và đơn Đặt trước có ngày nhận <= hôm nay.
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int autoCheckoutAndCleanRooms() {
        int count = 0;
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        // Bước 1: Chỉ hoàn tất các đơn DANG_O đã ghi nhận actualCheckOutTime đến hạn
        List<Booking> stayingList = bookingRepo.findByStatusWithDetails(BookingStatus.DANG_O);
        for (Booking booking : stayingList) {
            LocalDateTime actualCheckOutTime = booking.getActualCheckOutTime();

            if (actualCheckOutTime != null && !now.isBefore(actualCheckOutTime)) {
                booking.setStatus(BookingStatus.DA_TRA);

                String checkoutNote = "[Hệ thống] Đã đến giờ trả phòng thực tế ("
                        + actualCheckOutTime.toLocalDate()
                        + "), hoàn tất đơn đặt phòng và chuyển phòng sang Đang dọn.";
                if (booking.getNote() != null && !booking.getNote().isBlank()) {
                    if (!booking.getNote().contains("[Hệ thống]")) {
                        booking.setNote(booking.getNote() + " | " + checkoutNote);
                    }
                } else {
                    booking.setNote(checkoutNote);
                }

                Room room = booking.getRoom();
                if (room != null && room.getStatus() != RoomStatus.DANG_BAO_TRI) {
                    List<Booking> otherStaying = bookingRepo.findByRoomIdAndStatusIn(
                            room.getId(), List.of(BookingStatus.DANG_O)).stream()
                            .filter(b -> !b.getId().equals(booking.getId()))
                            .toList();
                    if (otherStaying.isEmpty()) {
                        room.setStatus(RoomStatus.DANG_DON);
                        roomRepo.save(room);
                    }
                }

                bookingRepo.save(booking);
                count++;
                log.info("Hoàn tất trả phòng đơn đặt ID #{} và chuyển phòng {} sang trạng thái Đang dọn.",
                        booking.getId(), room != null ? room.getRoomNumber() : "N/A");
            }
        }

        // Bước 2: Đồng bộ phòng cho các đơn đặt phòng đã trả (DA_TRA):
        // Nếu đặt phòng là Đã trả phòng mà phòng vẫn đang ở trạng thái 'Đang ở', chuyển ngay sang 'Đang dọn'
        List<Booking> checkedOutList = bookingRepo.findByStatusWithDetails(BookingStatus.DA_TRA);
        for (Booking b : checkedOutList) {
            Room r = b.getRoom();
            if (r != null && r.getStatus() == RoomStatus.DANG_O) {
                List<Booking> activeList = bookingRepo.findByRoomIdAndStatusIn(
                        r.getId(), List.of(BookingStatus.DANG_O));
                if (activeList.isEmpty()) {
                    r.setStatus(RoomStatus.DANG_DON);
                    roomRepo.save(r);
                    log.info("Đồng bộ phòng {}: đơn đặt phòng đã trả -> chuyển trạng thái phòng sang Đang dọn.",
                            r.getRoomNumber());
                }
            }
        }

        // Bước 3: Đảm bảo phòng đang có khách ở (DANG_O) -> DANG_O,
        // và phòng chỉ chuyển TRONG -> DAT_TRUOC với các đơn có ngày nhận <= hôm nay (không khóa phòng cho đơn tương lai)
        for (Booking b : stayingList) {
            if (b.getStatus() != BookingStatus.DANG_O) {
                continue;
            }
            Room r = b.getRoom();
            if (r != null && r.getStatus() != RoomStatus.DANG_O && r.getStatus() != RoomStatus.DANG_BAO_TRI) {
                r.setStatus(RoomStatus.DANG_O);
                roomRepo.save(r);
                log.info("Đồng bộ phòng {}: đơn đặt phòng đang lưu trú -> chuyển trạng thái phòng sang Đang ở.",
                        r.getRoomNumber());
            }
        }

        List<Booking> currentReserved = bookingRepo.findByStatusWithDetails(BookingStatus.DAT_TRUOC);
        for (Booking b : currentReserved) {
            Room r = b.getRoom();
            if (r != null && r.getStatus() == RoomStatus.TRONG
                    && b.getCheckInDate() != null && !b.getCheckInDate().isAfter(today)) {
                r.setStatus(RoomStatus.DAT_TRUOC);
                roomRepo.save(r);
                log.info("Đồng bộ phòng {}: đơn đặt phòng đến ngày nhận ({}) -> chuyển trạng thái phòng sang Đặt trước.",
                        r.getRoomNumber(), b.getCheckInDate());
            }
        }

        return count;
    }

    /**
     * 3. Khuyến mãi quá hạn:
     * Tự động chuyển trạng thái sang Đã hết hạn (active = false) trong CSDL khi
     * endDate < ngày hiện tại.
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int autoExpirePromotions() {
        List<Promotion> promotions = promotionRepo.findAll();
        if (promotions.isEmpty()) {
            return 0;
        }

        LocalDate today = LocalDate.now();
        int count = 0;

        for (Promotion p : promotions) {
            if (p.getEndDate() != null && p.getEndDate().isBefore(today)) {
                if (Boolean.TRUE.equals(p.getActive())) {
                    p.setActive(false);
                    promotionRepo.save(p);
                    count++;
                    log.info("Tự động chuyển khuyến mãi '{}' ({}) sang Đã hết hạn (ngày kết thúc: {}).",
                            p.getName(), p.getCode(), p.getEndDate());
                }
            }
        }
        return count;
    }
}
