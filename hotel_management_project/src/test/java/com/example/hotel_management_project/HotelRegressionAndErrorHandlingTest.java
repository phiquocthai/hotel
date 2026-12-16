package com.example.hotel_management_project;

import com.example.hotel_management_project.Annotation.Impl.CCCDValidator;
import com.example.hotel_management_project.Annotation.Impl.SDTValidator;
import com.example.hotel_management_project.Converter.BookingConverter;
import com.example.hotel_management_project.Converter.CustomerConverter;
import com.example.hotel_management_project.Converter.RoomTypeConverter;
import com.example.hotel_management_project.Converter.ServicesMapper;
import com.example.hotel_management_project.Converter.StaffConverter;
import com.example.hotel_management_project.DTO.CustomException;
import com.example.hotel_management_project.DTO.Request.BookingRequest;
import com.example.hotel_management_project.DTO.Request.CustomerRequest;
import com.example.hotel_management_project.DTO.Request.RoomTypeRequest;
import com.example.hotel_management_project.DTO.Request.ServiceRequest;
import com.example.hotel_management_project.DTO.Request.StaffRequest;
import com.example.hotel_management_project.Exceptions.GlobalHandlerException;
import com.example.hotel_management_project.Models.Entity.Booking;
import com.example.hotel_management_project.Models.Entity.Customer;
import com.example.hotel_management_project.Models.Entity.Room;
import com.example.hotel_management_project.Models.Entity.RoomType;
import com.example.hotel_management_project.Models.Entity.Service;
import com.example.hotel_management_project.Models.Entity.Staff;
import com.example.hotel_management_project.Models.Enums.BookingStatus;
import com.example.hotel_management_project.Models.Enums.ErrorCode;
import com.example.hotel_management_project.Models.Enums.Role;
import com.example.hotel_management_project.Models.Enums.RoomStatus;
import com.example.hotel_management_project.Repository.BookingRepo;
import com.example.hotel_management_project.Repository.CustomerRepo;
import com.example.hotel_management_project.Repository.InvoiceRepo;
import com.example.hotel_management_project.Repository.PromotionRepo;
import com.example.hotel_management_project.Repository.RoomRepo;
import com.example.hotel_management_project.Repository.RoomTypeRepo;
import com.example.hotel_management_project.Repository.ServiceRepo;
import com.example.hotel_management_project.Repository.ShiftAssignmentRepo;
import com.example.hotel_management_project.Repository.StaffRepo;
import com.example.hotel_management_project.Security.AuthTokenFilter;
import com.example.hotel_management_project.Services.HotelAutomationService;
import com.example.hotel_management_project.Services.Implements.BookingServiceImpl;
import com.example.hotel_management_project.Services.Implements.CustomerServiceImpl;
import com.example.hotel_management_project.Services.Implements.HotelAutomationServiceImpl;
import com.example.hotel_management_project.Services.Implements.RoomTypeServiceImpl;
import com.example.hotel_management_project.Services.Implements.ServicesServiceImpl;
import com.example.hotel_management_project.Services.Implements.StaffServiceImpl;
import com.example.hotel_management_project.Utils.JWTUtils;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HotelRegressionAndErrorHandlingTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @RestController
    static class DummyErrorController {
        @GetMapping("/test/custom-forbidden")
        public void customForbidden() {
            throw new CustomException(ErrorCode.STAFF_FORBIDDEN_ACTION);
        }

        @GetMapping("/test/room-type-in-use")
        public void roomTypeInUse() {
            throw new CustomException(ErrorCode.ROOM_TYPE_IN_USE);
        }

        @GetMapping("/test/access-denied")
        public void accessDenied() {
            throw new AccessDeniedException("Denied");
        }

        @GetMapping("/test/max-upload")
        public void maxUpload() {
            throw new MaxUploadSizeExceededException(10L * 1024 * 1024);
        }

        @GetMapping("/test/missing-param")
        public String missingParam(@RequestParam("keyword") String keyword) {
            return keyword;
        }

        @PostMapping("/test/validate-customer")
        public String validateCustomer(@RequestBody @jakarta.validation.Valid CustomerRequest req) {
            return "ok";
        }
    }

    @Test
    void globalExceptionHandler_returnsVietnameseErrorMessagesForAllStatusCodes() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new DummyErrorController())
                .setControllerAdvice(new GlobalHandlerException())
                .build();

        mockMvc.perform(get("/test/custom-forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.STAFF_FORBIDDEN_ACTION.getMessage()));

        mockMvc.perform(get("/test/room-type-in-use"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.ROOM_TYPE_IN_USE.getMessage()));

        mockMvc.perform(get("/test/access-denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Bạn không có quyền thực hiện thao tác này."));

        mockMvc.perform(post("/test/custom-forbidden"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("Phương thức HTTP 'POST' không được hỗ trợ cho đường dẫn này."));

        mockMvc.perform(get("/test/max-upload"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dung lượng tệp tải lên vượt quá giới hạn cho phép (tối đa 10 MB)."));

        mockMvc.perform(get("/test/missing-param"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Thiếu tham số bắt buộc: 'keyword'."));

        mockMvc.perform(post("/test/validate-customer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"\",\"phoneNumber\":\"123\",\"citizenId\":\"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void validators_handleNullAndBlankSafelyWithoutNpe() {
        SDTValidator sdt = new SDTValidator();
        assertTrue(sdt.isValid(null, null));
        assertTrue(sdt.isValid("", null));
        assertTrue(sdt.isValid("   ", null));
        assertTrue(sdt.isValid("0901234567", null));
        assertFalse(sdt.isValid("09012", null));

        CCCDValidator cccd = new CCCDValidator();
        assertTrue(cccd.isValid(null, null));
        assertTrue(cccd.isValid("", null));
        assertTrue(cccd.isValid("   ", null));
        assertTrue(cccd.isValid("079200012345", null));
        assertFalse(cccd.isValid("12345", null));
    }

    @Test
    void authTokenFilter_blocksLockedAccountJwtImmediately() throws Exception {
        AuthTokenFilter filter = new AuthTokenFilter();
        JWTUtils jwtUtils = mock(JWTUtils.class);
        UserDetailsService uds = mock(UserDetailsService.class);
        ReflectionTestUtils.setField(filter, "jwtUtils", jwtUtils);
        ReflectionTestUtils.setField(filter, "userDetailsService", uds);

        when(jwtUtils.getJwtSecretFromHeader(any())).thenReturn("fake.jwt.token");
        when(jwtUtils.validateJwtToken("fake.jwt.token")).thenReturn(true);
        when(jwtUtils.getUserNameFromJwtToken("fake.jwt.token")).thenReturn("lockeduser");
        when(uds.loadUserByUsername("lockeduser"))
                .thenReturn(User.withUsername("lockeduser")
                        .password("x")
                        .disabled(true)
                        .authorities("ROLE_RECEPTION")
                        .build());

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/room");
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(req, res, chain);

        assertEquals(401, res.getStatus());
        assertTrue(res.getContentAsString().contains("Tài khoản đã bị khóa"));
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void hotelAutomation_doesNotCheckoutAtMidnightOrLockRoomForFutureBookings() {
        BookingRepo bookingRepo = mock(BookingRepo.class);
        RoomRepo roomRepo = mock(RoomRepo.class);
        PromotionRepo promotionRepo = mock(PromotionRepo.class);
        HotelAutomationServiceImpl automation = new HotelAutomationServiceImpl(bookingRepo, roomRepo, promotionRepo);

        LocalDate today = LocalDate.now();
        Room stayingRoom = Room.builder().id(10L).roomNumber("101").status(RoomStatus.DANG_O).build();
        Booking stayingDueTodayNoActualCheckout = Booking.builder()
                .id(1L)
                .room(stayingRoom)
                .status(BookingStatus.DANG_O)
                .checkInDate(today.minusDays(1))
                .expectedCheckOutDate(today)
                .actualCheckOutTime(null)
                .build();

        Room emptyRoom = Room.builder().id(11L).roomNumber("102").status(RoomStatus.TRONG).build();
        Booking futureBooking = Booking.builder()
                .id(2L)
                .room(emptyRoom)
                .status(BookingStatus.DAT_TRUOC)
                .checkInDate(today.plusDays(3))
                .expectedCheckOutDate(today.plusDays(5))
                .build();

        when(bookingRepo.findByStatusWithDetails(BookingStatus.DANG_O))
                .thenReturn(List.of(stayingDueTodayNoActualCheckout));
        when(bookingRepo.findByStatusWithDetails(BookingStatus.DA_TRA)).thenReturn(List.of());
        when(bookingRepo.findByStatusWithDetails(BookingStatus.DAT_TRUOC)).thenReturn(List.of(futureBooking));

        int count = automation.autoCheckoutAndCleanRooms();

        assertEquals(0, count);
        assertEquals(BookingStatus.DANG_O, stayingDueTodayNoActualCheckout.getStatus());
        assertEquals(RoomStatus.DANG_O, stayingRoom.getStatus());
        assertEquals(RoomStatus.TRONG, emptyRoom.getStatus());

        // When actualCheckOutTime IS set in the past, finalize DA_TRA + DANG_DON
        stayingDueTodayNoActualCheckout.setActualCheckOutTime(LocalDateTime.now().minusMinutes(5));
        when(bookingRepo.findByRoomIdAndStatusIn(10L, List.of(BookingStatus.DANG_O)))
                .thenReturn(List.of(stayingDueTodayNoActualCheckout));
        int finalized = automation.autoCheckoutAndCleanRooms();
        assertEquals(1, finalized);
        assertEquals(BookingStatus.DA_TRA, stayingDueTodayNoActualCheckout.getStatus());
        assertEquals(RoomStatus.DANG_DON, stayingRoom.getStatus());
    }

    @Test
    void bookingService_allowsFutureBookingWithoutBlockingTodayAndRejectsOverlap() {
        BookingRepo bookingRepo = mock(BookingRepo.class);
        CustomerRepo customerRepo = mock(CustomerRepo.class);
        RoomRepo roomRepo = mock(RoomRepo.class);
        InvoiceRepo invoiceRepo = mock(InvoiceRepo.class);
        BookingConverter converter = new BookingConverter();
        HotelAutomationService automation = mock(HotelAutomationService.class);
        BookingServiceImpl service = new BookingServiceImpl(
                bookingRepo, customerRepo, roomRepo, invoiceRepo, converter, automation);

        LocalDate today = LocalDate.now();
        Customer cust = Customer.builder().id(1L).fullName("Khach A").email("a@mail.com").build();
        Room room = Room.builder().id(5L).roomNumber("201").status(RoomStatus.TRONG)
                .roomType(RoomType.builder().id(1L).name("VIP").maxOccupancy(4).basePrice(BigDecimal.TEN).build())
                .build();

        when(customerRepo.findById(1L)).thenReturn(Optional.of(cust));
        when(roomRepo.findById(5L)).thenReturn(Optional.of(room));
        when(bookingRepo.findByRoomIdAndStatusIn(eq(5L), any())).thenReturn(List.of());
        when(bookingRepo.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingRequest futureReq = new BookingRequest();
        futureReq.setCustomerId(1L);
        futureReq.setRoomId(5L);
        futureReq.setCheckInDate(today.plusDays(4));
        futureReq.setExpectedCheckOutDate(today.plusDays(6));
        futureReq.setNumberOfGuests(2);

        service.createBooking(futureReq);
        assertEquals(RoomStatus.TRONG, room.getStatus());

        // Overlapping booking on [today+5 .. today+7] should fail with clear Vietnamese message
        Booking existingFuture = Booking.builder()
                .id(99L)
                .room(room)
                .status(BookingStatus.DAT_TRUOC)
                .checkInDate(today.plusDays(4))
                .expectedCheckOutDate(today.plusDays(6))
                .build();
        when(bookingRepo.findByRoomIdAndStatusIn(eq(5L), any())).thenReturn(List.of(existingFuture));

        BookingRequest overlapReq = new BookingRequest();
        overlapReq.setCustomerId(1L);
        overlapReq.setRoomId(5L);
        overlapReq.setCheckInDate(today.plusDays(5));
        overlapReq.setExpectedCheckOutDate(today.plusDays(7));
        overlapReq.setNumberOfGuests(1);

        CustomException ex = assertThrows(CustomException.class, () -> service.createBooking(overlapReq));
        assertEquals(ErrorCode.ROOM_ALREADY_RESERVED, ex.getErrorCode());
        assertTrue(ex.getMessage().contains("trùng khoảng ngày"));

        // Same-day booking directly on check-in day [today+4 .. today+4] must also be rejected
        BookingRequest sameDayConflict = new BookingRequest();
        sameDayConflict.setCustomerId(1L);
        sameDayConflict.setRoomId(5L);
        sameDayConflict.setCheckInDate(today.plusDays(4));
        sameDayConflict.setExpectedCheckOutDate(today.plusDays(4));
        sameDayConflict.setNumberOfGuests(1);
        assertEquals(ErrorCode.ROOM_ALREADY_RESERVED,
                assertThrows(CustomException.class, () -> service.createBooking(sameDayConflict)).getErrorCode());

        // Back-to-back reservation starting on checkout day [today+6 .. today+8] succeeds
        BookingRequest backToBackReq = new BookingRequest();
        backToBackReq.setCustomerId(1L);
        backToBackReq.setRoomId(5L);
        backToBackReq.setCheckInDate(today.plusDays(6));
        backToBackReq.setExpectedCheckOutDate(today.plusDays(8));
        backToBackReq.setNumberOfGuests(1);
        assertEquals(BookingStatus.DAT_TRUOC, service.createBooking(backToBackReq).getStatus());
    }

    @Test
    void customerService_generatesUniqueWalkInEmailAndNullsEmptyCccd() {
        CustomerRepo repo = mock(CustomerRepo.class);
        CustomerServiceImpl service = new CustomerServiceImpl(repo, new CustomerConverter(new ModelMapper()));
        when(repo.save(any(Customer.class))).thenAnswer(inv -> {
            Customer c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        CustomerRequest req = new CustomerRequest();
        req.setFullName("Khach Vang Lai");
        req.setCitizenId("   ");
        req.setPhoneNumber("");
        req.setEmail("");

        var resp = service.createCustomer(req);
        assertNotNull(resp.getEmail());
        assertTrue(resp.getEmail().endsWith("@noemail.lotusstay.local"));
        assertNull(resp.getCitizenId());
        assertNull(resp.getPhoneNumber());

        // Regression: 12-digit CCCD must NOT be mapped onto Customer.id
        CustomerRequest cccdReq = new CustomerRequest();
        cccdReq.setFullName("Lebron James");
        cccdReq.setCitizenId("123456789111");
        cccdReq.setPhoneNumber("0772160687");
        ModelMapper strictMapper = new com.example.hotel_management_project.Config.ModelMapperConfig().modelMapper();
        CustomerConverter strictConv = new CustomerConverter(strictMapper);
        Customer mapped = strictConv.toCustomerEntity(cccdReq);
        assertNull(mapped.getId(), "citizenId must never populate Customer.id");
        assertEquals("123456789111", mapped.getCitizenId());
    }

    @Test
    void staffService_enforcesManagerRbacSelfProtectionAndSafeDelete() {
        StaffRepo staffRepo = mock(StaffRepo.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        ShiftAssignmentRepo shiftRepo = mock(ShiftAssignmentRepo.class);
        InvoiceRepo invoiceRepo = mock(InvoiceRepo.class);
        StaffServiceImpl service = new StaffServiceImpl(
                staffRepo, new StaffConverter(new ModelMapper()), encoder, shiftRepo, invoiceRepo);

        Staff managerCaller = Staff.builder().id(10L).username("manager01").role(Role.MANAGER).active(true).build();
        Staff adminTarget = Staff.builder().id(1L).username("admin").email("admin@hotel.vn").role(Role.ADMIN).active(true).build();
        Staff unusedStaff = Staff.builder().id(20L).username("temp01").email("t@hotel.vn").role(Role.RECEPTION).active(true).build();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("manager01", "x",
                        List.of(new SimpleGrantedAuthority("ROLE_MANAGER"))));
        when(staffRepo.findByUsername("manager01")).thenReturn(Optional.of(managerCaller));
        when(staffRepo.findById(1L)).thenReturn(Optional.of(adminTarget));
        when(staffRepo.findById(10L)).thenReturn(Optional.of(managerCaller));
        when(staffRepo.findById(20L)).thenReturn(Optional.of(unusedStaff));

        // Manager cannot delete ADMIN
        CustomException adminDelEx = assertThrows(CustomException.class, () -> service.deleteStaff(1L));
        assertEquals(ErrorCode.STAFF_FORBIDDEN_ACTION, adminDelEx.getErrorCode());

        // Cannot self-delete
        CustomException selfDelEx = assertThrows(CustomException.class, () -> service.deleteStaff(10L));
        assertEquals(ErrorCode.STAFF_FORBIDDEN_ACTION, selfDelEx.getErrorCode());

        // Staff with history cannot be hard deleted -> STAFF_HAS_HISTORY
        when(shiftRepo.existsByStaffId(20L)).thenReturn(true);
        CustomException histEx = assertThrows(CustomException.class, () -> service.deleteStaff(20L));
        assertEquals(ErrorCode.STAFF_HAS_HISTORY, histEx.getErrorCode());

        // Unused staff IS hard deleted cleanly
        when(shiftRepo.existsByStaffId(20L)).thenReturn(false);
        when(invoiceRepo.existsByStaffId(20L)).thenReturn(false);
        service.deleteStaff(20L);
        verify(staffRepo).delete(unusedStaff);

        // Manager cannot reset another staff member's password
        StaffRequest mgrPassReset = new StaffRequest();
        mgrPassReset.setUsername("temp01");
        mgrPassReset.setEmail("t@hotel.vn");
        mgrPassReset.setFullName("Temp Staff");
        mgrPassReset.setRole(Role.RECEPTION);
        mgrPassReset.setPassword("newpass123");
        CustomException mgrPassEx = assertThrows(CustomException.class, () -> service.updateStaff(20L, mgrPassReset));
        assertEquals(ErrorCode.STAFF_FORBIDDEN_ACTION, mgrPassEx.getErrorCode());

        // Admin CAN reset password when staff forgets it; blank password keeps existing hash
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin", "x",
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        when(staffRepo.findByUsername("admin")).thenReturn(Optional.of(adminTarget));
        when(encoder.encode("newpass123")).thenReturn("HASHED_NEW");
        when(staffRepo.save(any(Staff.class))).thenAnswer(inv -> inv.getArgument(0));

        service.updateStaff(20L, mgrPassReset);
        assertEquals("HASHED_NEW", unusedStaff.getPassword());
    }

    @Test
    void roomTypeAndService_caseInsensitiveRenameAndInUseCheck() {
        RoomTypeRepo rtRepo = mock(RoomTypeRepo.class);
        RoomRepo roomRepo = mock(RoomRepo.class);
        RoomTypeServiceImpl rtService = new RoomTypeServiceImpl(rtRepo, new RoomTypeConverter(new ModelMapper()), roomRepo);

        RoomType existingRt = RoomType.builder().id(2L).name("vip").basePrice(BigDecimal.valueOf(500000)).maxOccupancy(2).active(true).build();
        when(rtRepo.findById(2L)).thenReturn(Optional.of(existingRt));
        when(rtRepo.existsByNameIgnoreCaseAndIdNot("VIP", 2L)).thenReturn(false);
        when(rtRepo.save(any(RoomType.class))).thenAnswer(inv -> inv.getArgument(0));

        RoomTypeRequest rtReq = new RoomTypeRequest();
        rtReq.setName("VIP");
        rtReq.setBasePrice(BigDecimal.valueOf(500000));
        rtReq.setMaxOccupancy(2);
        assertEquals("VIP", rtService.updateRoomType(2L, rtReq).getName());

        when(roomRepo.existsByRoomTypeIdAndActiveTrue(2L)).thenReturn(true);
        CustomException rtInUse = assertThrows(CustomException.class, () -> rtService.deleteRoomType(2L));
        assertEquals(ErrorCode.ROOM_TYPE_IN_USE, rtInUse.getErrorCode());

        ServiceRepo svcRepo = mock(ServiceRepo.class);
        ServicesServiceImpl svcService = new ServicesServiceImpl(svcRepo, new ServicesMapper(new ModelMapper()));
        Service existingSvc = Service.builder().id(3L).name("giat ui").price(BigDecimal.valueOf(30000)).active(true).build();
        when(svcRepo.findById(3L)).thenReturn(Optional.of(existingSvc));
        when(svcRepo.existsByNameIgnoreCaseAndActiveTrueAndIdNot("Giặt ủi", 3L)).thenReturn(false);
        when(svcRepo.save(any(Service.class))).thenAnswer(inv -> inv.getArgument(0));

        ServiceRequest svcReq = new ServiceRequest();
        svcReq.setName("Giặt ủi");
        svcReq.setPrice(BigDecimal.valueOf(30000));
        assertEquals("Giặt ủi", svcService.updateService(3L, svcReq).getName());
    }

    @Test
    void checkIn_setsTodayAndNoonCheckoutAndNoShowAutoCancelIsDisabled() {
        BookingRepo bookingRepo = mock(BookingRepo.class);
        CustomerRepo customerRepo = mock(CustomerRepo.class);
        RoomRepo roomRepo = mock(RoomRepo.class);
        InvoiceRepo invoiceRepo = mock(InvoiceRepo.class);
        PromotionRepo promoRepo = mock(PromotionRepo.class);
        HotelAutomationServiceImpl automation = new HotelAutomationServiceImpl(bookingRepo, roomRepo, promoRepo);
        BookingServiceImpl service = new BookingServiceImpl(
                bookingRepo, customerRepo, roomRepo, invoiceRepo, new BookingConverter(), automation);

        LocalDate today = LocalDate.now();
        RoomType rt = RoomType.builder().id(1L).name("VIP").maxOccupancy(4).basePrice(BigDecimal.valueOf(1800000)).build();
        Room room = Room.builder().id(10L).roomNumber("403").roomType(rt).status(RoomStatus.DAT_TRUOC).active(true).build();
        Customer cust = Customer.builder().id(1L).fullName("Bui Quoc Huy").active(true).build();
        Booking reserved = Booking.builder()
                .id(30L)
                .customer(cust)
                .room(room)
                .status(BookingStatus.DAT_TRUOC)
                .checkInDate(today.minusDays(1))
                .expectedCheckOutDate(today.plusDays(2))
                .numberOfGuests(2)
                .build();

        assertEquals(0, automation.autoCancelNoShowBookings());
        assertEquals(BookingStatus.DAT_TRUOC, reserved.getStatus());

        when(bookingRepo.findById(30L)).thenReturn(Optional.of(reserved));
        when(bookingRepo.findByRoomIdAndStatusIn(eq(10L), any())).thenReturn(List.of(reserved));
        when(bookingRepo.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roomRepo.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));

        var resp = service.checkIn(30L);
        assertEquals(BookingStatus.DANG_O, resp.getStatus());
        assertEquals(today, resp.getCheckInDate());
        assertNotNull(resp.getActualCheckInTime());
        assertEquals(today.plusDays(2).atTime(12, 0), resp.getActualCheckOutTime());
    }
}

