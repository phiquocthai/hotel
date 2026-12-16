package com.example.hotel_management_project;

import com.example.hotel_management_project.Models.Entity.Customer;
import com.example.hotel_management_project.Models.Entity.PaymentMethod;
import com.example.hotel_management_project.Models.Entity.Promotion;
import com.example.hotel_management_project.Models.Entity.Room;
import com.example.hotel_management_project.Models.Entity.RoomType;
import com.example.hotel_management_project.Models.Entity.Service;
import com.example.hotel_management_project.Models.Entity.Staff;
import com.example.hotel_management_project.Models.Enums.DiscountType;
import com.example.hotel_management_project.Models.Enums.Role;
import com.example.hotel_management_project.Models.Enums.RoomStatus;
import com.example.hotel_management_project.Repository.CustomerRepo;
import com.example.hotel_management_project.Repository.PaymentMethodRepo;
import com.example.hotel_management_project.Repository.PromotionRepo;
import com.example.hotel_management_project.Repository.RoomRepo;
import com.example.hotel_management_project.Repository.RoomTypeRepo;
import com.example.hotel_management_project.Repository.ServiceRepo;
import com.example.hotel_management_project.Repository.StaffRepo;
import com.example.hotel_management_project.Utils.JWTUtils;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class RealDatabaseEndToEndIntegrationTest {

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private StaffRepo staffRepo;
    @Autowired
    private CustomerRepo customerRepo;
    @Autowired
    private PromotionRepo promotionRepo;
    @Autowired
    private PaymentMethodRepo paymentMethodRepo;
    @Autowired
    private RoomTypeRepo roomTypeRepo;
    @Autowired
    private RoomRepo roomRepo;
    @Autowired
    private ServiceRepo serviceRepo;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JWTUtils jwtUtils;

    private MockMvc mockMvc;
    private Staff testAdmin;
    private Staff testManager;
    private String adminToken;
    private String managerToken;

    @BeforeEach
    void setupSecurityAndUsers() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        String suffix = String.valueOf(System.nanoTime() % 100000);
        testAdmin = staffRepo.save(Staff.builder()
                .username("itadmin_" + suffix)
                .password(passwordEncoder.encode("123456"))
                .email("itadmin_" + suffix + "@test.local")
                .fullName("IT Admin")
                .role(Role.ADMIN)
                .active(true)
                .build());

        testManager = staffRepo.save(Staff.builder()
                .username("itmgr_" + suffix)
                .password(passwordEncoder.encode("123456"))
                .email("itmgr_" + suffix + "@test.local")
                .fullName("IT Manager")
                .role(Role.MANAGER)
                .active(true)
                .build());

        entityManager.flush();
        adminToken = "Bearer " + jwtUtils.generateTokenFromUser(testAdmin.getUsername(), false);
        managerToken = "Bearer " + jwtUtils.generateTokenFromUser(testManager.getUsername(), false);
    }

    @Test
    void jpaAuditing_populatesCreatedAtAndModifiedAtInRealMySql() {
        PaymentMethod pm = paymentMethodRepo.save(PaymentMethod.builder()
                .name("IT_PM_" + System.nanoTime())
                .active(true)
                .build());
        entityManager.flush();
        entityManager.refresh(pm);

        assertNotNull(pm.getCreatedAt(), "ngay_tao must be auto-populated by JPA Auditing");
        assertNotNull(pm.getModifiedAt(), "ngay_sua must be auto-populated by JPA Auditing");
    }

    @Test
    void customers_twoWalkInsWithoutCccdOrEmail_succeedInMySqlAndSearchBySttAndPartialPhone() throws Exception {
        String c1Json = """
                {"fullName":"Walkin One","phoneNumber":"0912345678","email":"","citizenId":""}
                """;
        String c2Json = """
                {"fullName":"Walkin Two","phoneNumber":"","email":null,"citizenId":null}
                """;

        mockMvc.perform(post("/api/customer")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(c1Json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.email", endsWith("@noemail.lotusstay.local")))
                .andExpect(jsonPath("$.result.citizenId").value(nullValue()));

        mockMvc.perform(post("/api/customer")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(c2Json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.email", endsWith("@noemail.lotusstay.local")));

        entityManager.flush();
        Customer saved = customerRepo.findAll().stream()
                .filter(c -> "Walkin One".equals(c.getFullName()))
                .findFirst()
                .orElseThrow();

        // Partial phone search
        mockMvc.perform(get("/api/customer/search")
                        .header("Authorization", adminToken)
                        .param("keyword", "0912"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].fullName", hasItem("Walkin One")));

        // STT (id) search
        mockMvc.perform(get("/api/customer/search")
                        .header("Authorization", adminToken)
                        .param("keyword", String.valueOf(saved.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(saved.getId()));
    }

    @Test
    void staff_rbacLockedJwtAndEditPreservesLockedStatusInRealMySql() throws Exception {
        Staff lockedStaff = staffRepo.save(Staff.builder()
                .username("itlocked_" + (System.nanoTime() % 100000))
                .password(passwordEncoder.encode("123456"))
                .email("itlocked_" + (System.nanoTime() % 100000) + "@test.local")
                .fullName("Locked Reception")
                .role(Role.RECEPTION)
                .active(false)
                .build());
        entityManager.flush();

        // Locked user JWT rejected immediately with HTTP 401
        String lockedToken = "Bearer " + jwtUtils.generateTokenFromUser(lockedStaff.getUsername(), false);
        mockMvc.perform(get("/api/room").header("Authorization", lockedToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", containsString("khóa")));

        // Editing locked staff without passing active=true keeps active=false
        String updateJson = """
                {"username":"%s","fullName":"Locked Updated","email":"%s","phoneNumber":null,"role":"RECEPTION"}
                """.formatted(lockedStaff.getUsername(), lockedStaff.getEmail());
        mockMvc.perform(put("/api/staff/" + lockedStaff.getId())
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.active").value(false));

        // Manager cannot delete ADMIN -> HTTP 403 + Vietnamese message
        mockMvc.perform(delete("/api/staff/" + testAdmin.getId())
                        .header("Authorization", managerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("Quản trị viên")));

        // Unused locked staff CAN be hard-deleted by ADMIN
        mockMvc.perform(delete("/api/staff/" + lockedStaff.getId())
                        .header("Authorization", adminToken))
                .andExpect(status().isOk());
        entityManager.flush();
        assertFalse(staffRepo.existsById(lockedStaff.getId()));
    }

    @Test
    void promotions_filterByPercentageStatusAndIdInRealMySql() throws Exception {
        LocalDate today = LocalDate.now();
        String tag = String.valueOf(System.nanoTime() % 100000);
        Promotion pausedActivePromo = promotionRepo.save(Promotion.builder()
                .code("ITPAUSE" + tag)
                .name("Promo Tam Ngung " + tag)
                .discountType(DiscountType.PHAN_TRAM)
                .discountValue(BigDecimal.TEN)
                .startDate(today.minusDays(1))
                .endDate(today.plusDays(10))
                .active(false)
                .build());
        promotionRepo.save(Promotion.builder()
                .code("ITEXP" + tag)
                .name("Promo Het Han " + tag)
                .discountType(DiscountType.SO_TIEN)
                .discountValue(BigDecimal.valueOf(50000))
                .startDate(today.minusDays(10))
                .endDate(today.minusDays(2))
                .active(false)
                .build());
        entityManager.flush();

        // Filter PHAN_TRAM returns ITPAUSE, excludes ITEXP
        mockMvc.perform(get("/api/promotions/search")
                        .header("Authorization", adminToken)
                        .param("keyword", tag)
                        .param("discountType", "PHAN_TRAM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].code", hasItem("ITPAUSE" + tag)))
                .andExpect(jsonPath("$.content[*].code", not(hasItem("ITEXP" + tag))));

        // Filter DA_HET_HAN excludes TAM_NGUNG
        mockMvc.perform(get("/api/promotions/search")
                        .header("Authorization", adminToken)
                        .param("keyword", tag)
                        .param("status", "DA_HET_HAN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].code", hasItem("ITEXP" + tag)))
                .andExpect(jsonPath("$.content[*].code", not(hasItem("ITPAUSE" + tag))));

        // Filter by STT id
        mockMvc.perform(get("/api/promotions/search")
                        .header("Authorization", adminToken)
                        .param("keyword", String.valueOf(pausedActivePromo.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].code").value("ITPAUSE" + tag));
    }

    @Test
    void roomTypeAndService_caseInsensitiveRenameAndInUseCheckInMySql() throws Exception {
        String tag = String.valueOf(System.nanoTime() % 100000);
        String shortRoomNum = "R" + String.format("%04d", Math.abs((int) (System.nanoTime() % 9000)) + 1000);
        RoomType rt = roomTypeRepo.save(RoomType.builder()
                .name("suite_" + tag)
                .basePrice(BigDecimal.valueOf(900000))
                .maxOccupancy(3)
                .active(true)
                .build());
        roomRepo.save(Room.builder()
                .roomNumber(shortRoomNum)
                .roomType(rt)
                .floor(9)
                .status(RoomStatus.TRONG)
                .active(true)
                .build());
        Service svc = serviceRepo.save(Service.builder()
                .name("massage_" + tag)
                .price(BigDecimal.valueOf(200000))
                .active(true)
                .build());
        entityManager.flush();

        // Rename case-only succeeds
        mockMvc.perform(put("/api/room-type/" + rt.getId())
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"SUITE_%s","basePrice":950000,"maxOccupancy":3}
                                """.formatted(tag)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.name").value("SUITE_" + tag));

        // Delete room type with active room -> 400 + Vietnamese message
        mockMvc.perform(delete("/api/room-type/" + rt.getId())
                        .header("Authorization", adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("đang có phòng sử dụng")));

        // Service case-only rename succeeds
        mockMvc.perform(put("/api/services/" + svc.getId())
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"MASSAGE_%s","price":250000}
                                """.formatted(tag)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.name").value("MASSAGE_" + tag));
    }

    @Test
    void bookingAndInvoice_futureReservationAndCheckoutDateFilterInMySql() throws Exception {
        String tag = String.valueOf(System.nanoTime() % 100000);
        String shortRoomNum = "B" + String.format("%04d", Math.abs((int) (System.nanoTime() % 9000)) + 1000);
        RoomType rt = roomTypeRepo.save(RoomType.builder()
                .name("rt_bk_" + tag)
                .basePrice(BigDecimal.valueOf(500000))
                .maxOccupancy(2)
                .active(true)
                .build());
        Room room = roomRepo.save(Room.builder()
                .roomNumber(shortRoomNum)
                .roomType(rt)
                .floor(3)
                .status(RoomStatus.TRONG)
                .active(true)
                .build());
        Customer cust = customerRepo.save(Customer.builder()
                .fullName("Booking Cust " + tag)
                .email("bk_" + tag + "@noemail.lotusstay.local")
                .active(true)
                .build());
        entityManager.flush();

        LocalDate today = LocalDate.now();
        // 1. Future reservation [today+5 .. today+7] keeps room TRONG today
        String futureBookingJson = """
                {"customerId":%d,"roomId":%d,"checkInDate":"%s","expectedCheckOutDate":"%s","numberOfGuests":1}
                """.formatted(cust.getId(), room.getId(), today.plusDays(5), today.plusDays(7));
        mockMvc.perform(post("/api/booking")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(futureBookingJson))
                .andExpect(status().isOk());
        entityManager.flush();
        entityManager.refresh(room);
        assertEquals(RoomStatus.TRONG, room.getStatus());

        // 2. Today walk-in booking [today .. today+2] -> Check-in -> Checkout -> Invoice visible in today's fromDate/toDate search
        String todayBookingJson = """
                {"customerId":%d,"roomId":%d,"checkInDate":"%s","expectedCheckOutDate":"%s","numberOfGuests":1}
                """.formatted(cust.getId(), room.getId(), today, today.plusDays(2));
        String createdBody = mockMvc.perform(post("/api/booking")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(todayBookingJson))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long bookingId = new tools.jackson.databind.ObjectMapper().readTree(createdBody).get("result").get("id").asLong();

        mockMvc.perform(post("/api/booking/" + bookingId + "/check-in")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":" + bookingId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.status").value("DANG_O"));

        mockMvc.perform(post("/api/invoices/checkout")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":" + bookingId + ",\"autoCheckOut\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.createdAt").isNotEmpty());

        entityManager.flush();
        entityManager.refresh(room);
        assertEquals(RoomStatus.DANG_DON, room.getStatus());

        mockMvc.perform(get("/api/invoices/search")
                        .header("Authorization", adminToken)
                        .param("keyword", cust.getFullName())
                        .param("fromDate", today.toString())
                        .param("toDate", today.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].bookingId", hasItem((int) bookingId)));
    }
}

