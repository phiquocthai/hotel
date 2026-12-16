package com.example.hotel_management_project.Services.Implements;

import com.example.hotel_management_project.Converter.RoomConverter;
import com.example.hotel_management_project.DTO.CustomException;
import com.example.hotel_management_project.DTO.Request.RoomRequest;
import com.example.hotel_management_project.DTO.Response.PageResponse;
import com.example.hotel_management_project.DTO.Response.RoomResponse;
import com.example.hotel_management_project.Models.Entity.Booking;
import com.example.hotel_management_project.Models.Entity.Room;
import com.example.hotel_management_project.Models.Entity.RoomType;
import com.example.hotel_management_project.Models.Enums.BookingStatus;
import com.example.hotel_management_project.Models.Enums.ErrorCode;
import com.example.hotel_management_project.Models.Enums.RoomStatus;
import com.example.hotel_management_project.Repository.BookingRepo;
import com.example.hotel_management_project.Repository.RoomRepo;
import com.example.hotel_management_project.Repository.RoomTypeRepo;
import com.example.hotel_management_project.Services.HotelAutomationService;
import com.example.hotel_management_project.Services.RoomService;
import com.example.hotel_management_project.Utils.BookingScheduleUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoomServiceImpl implements RoomService {

    private final RoomRepo roomRepo;
    private final RoomTypeRepo roomTypeRepo;
    private final BookingRepo bookingRepo;
    private final RoomConverter roomConverter;
    private final HotelAutomationService hotelAutomationService;

    /**
     * Thêm mới phòng
     * 1. Kiểm tra xem số phòng đã tồn tại trong hệ thống chưa.
     * 2. Tìm loại phòng theo roomTypeId.
     * 3. Chuyển đổi DTO sang Entity và lưu vào database.
     * 4. Trả về RoomResponse.
     */
    @Override
    public RoomResponse createRoom(RoomRequest request) {
        String roomNumber = request.getRoomNumber() != null ? request.getRoomNumber().trim() : "";
        if (roomRepo.existsByRoomNumberIgnoreCase(roomNumber)) {
            throw new CustomException(ErrorCode.ROOM_EXISTED);
        }

        RoomType roomType = roomTypeRepo.findById(request.getRoomTypeId())
                .orElseThrow(() -> new CustomException(ErrorCode.ROOM_TYPE_NOT_FOUND));

        request.setRoomNumber(roomNumber);
        Room room = roomConverter.toRoomEntity(request, roomType);
        Room savedRoom = roomRepo.save(room);
        return roomConverter.toRoomResponse(savedRoom);
    }

    /**
     * Cập nhật thông tin phòng
     * 1. Kiểm tra sự tồn tại của phòng cần sửa.
     * 2. Nếu đổi số phòng, kiểm tra số phòng mới có bị trùng không.
     * 3. Tìm loại phòng mới theo roomTypeId.
     * 4. Cập nhật dữ liệu Entity và lưu vào database.
     */
    @Override
    public RoomResponse updateRoom(Long id, RoomRequest request) {
        Room room = roomRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.ROOM_NOT_FOUND));

        String roomNumber = request.getRoomNumber() != null ? request.getRoomNumber().trim() : "";
        if (roomRepo.existsByRoomNumberIgnoreCaseAndIdNot(roomNumber, id)) {
            throw new CustomException(ErrorCode.ROOM_EXISTED);
        }

        RoomType roomType = roomTypeRepo.findById(request.getRoomTypeId())
                .orElseThrow(() -> new CustomException(ErrorCode.ROOM_TYPE_NOT_FOUND));

        request.setRoomNumber(roomNumber);
        roomConverter.updateEntity(request, room, roomType);
        Room updatedRoom = roomRepo.save(room);
        return roomConverter.toRoomResponse(updatedRoom);
    }

    /**
     * Lấy thông tin chi tiết một phòng theo ID
     */
    @Override
    public RoomResponse getRoomById(Long id) {
        hotelAutomationService.autoCheckoutAndCleanRooms();
        Room room = roomRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.ROOM_NOT_FOUND));
        RoomResponse response = roomConverter.toRoomResponse(room);
        List<Booking> activeBookings = bookingRepo.findByRoomIdAndStatusIn(
                room.getId(), List.of(BookingStatus.DANG_O, BookingStatus.DAT_TRUOC));
        BookingScheduleUtil.applyUpcomingSchedule(response, activeBookings, LocalDate.now());
        return response;
    }

    /**
     * Lấy danh sách phòng đang hoạt động (active = true) có phân trang
     */
    @Override
    public PageResponse<RoomResponse> getAllRooms(Pageable pageable) {
        hotelAutomationService.autoCheckoutAndCleanRooms();

        Page<Room> page = roomRepo.findByActiveTrue(pageable);
        List<RoomResponse> content = mapRoomsWithSchedule(page.getContent());

        return PageResponse.<RoomResponse>builder()
                .pageNo(page.getNumber() + 1)
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .content(content)
                .build();
    }

    @Override
    public PageResponse<RoomResponse> searchRooms(String keyword, Long roomTypeId, RoomStatus status, Pageable pageable) {
        hotelAutomationService.autoCheckoutAndCleanRooms();

        String kw = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;
        Page<Room> page = roomRepo.searchRooms(kw, roomTypeId, status, pageable);
        List<RoomResponse> content = mapRoomsWithSchedule(page.getContent());

        return PageResponse.<RoomResponse>builder()
                .pageNo(page.getNumber() + 1)
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .content(content)
                .build();
    }

    private List<RoomResponse> mapRoomsWithSchedule(List<Room> rooms) {
        if (rooms == null || rooms.isEmpty()) {
            return List.of();
        }
        List<Long> roomIds = rooms.stream().map(Room::getId).toList();
        Map<Long, List<Booking>> bookingsByRoom = bookingRepo
                .findByRoomIdInAndStatusIn(roomIds, List.of(BookingStatus.DANG_O, BookingStatus.DAT_TRUOC))
                .stream()
                .filter(b -> b.getRoom() != null && b.getRoom().getId() != null)
                .collect(Collectors.groupingBy(b -> b.getRoom().getId()));
        LocalDate today = LocalDate.now();
        return rooms.stream()
                .map(room -> {
                    RoomResponse resp = roomConverter.toRoomResponse(room);
                    BookingScheduleUtil.applyUpcomingSchedule(
                            resp, bookingsByRoom.getOrDefault(room.getId(), Collections.emptyList()), today);
                    return resp;
                })
                .collect(Collectors.toList());
    }

    /**
     * Xóa mềm phòng (active = false)
     */
    @Override
    public void deleteRoom(Long id) {
        Room room = roomRepo.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.ROOM_NOT_FOUND));
        if (room.getStatus() == RoomStatus.DANG_O) {
            throw new CustomException(ErrorCode.ROOM_ALREADY_OCCUPIED,
                    "Phòng đang có khách lưu trú, không thể xóa.");
        }
        boolean hasActiveBooking = !bookingRepo.findByRoomIdAndStatusIn(
                id, List.of(BookingStatus.DANG_O, BookingStatus.DAT_TRUOC)).isEmpty();
        if (hasActiveBooking) {
            throw new CustomException(ErrorCode.ROOM_ALREADY_RESERVED,
                    "Phòng đang có đơn đặt trước hoặc đang lưu trú, vui lòng hủy/trả phòng trước khi xóa.");
        }
        room.setActive(false);
        roomRepo.save(room);
    }
}
