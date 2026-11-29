package com.example.hotel_management_project.Services.Implements;

import com.example.hotel_management_project.Models.Entity.*;
import com.example.hotel_management_project.Models.Enums.BookingStatus;
import com.example.hotel_management_project.Models.Enums.PaymentStatus;
import com.example.hotel_management_project.Models.Enums.RoomStatus;
import com.example.hotel_management_project.Repository.*;
import com.example.hotel_management_project.Services.HotelContextService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
public class HotelContextServiceImpl implements HotelContextService {

    private final RoomRepo roomRepo;
    private final RoomTypeRepo roomTypeRepo;
    private final ServiceRepo serviceRepo;
    private final PromotionRepo promotionRepo;
    private final PaymentMethodRepo paymentMethodRepo;
    private final InvoiceRepo invoiceRepo;
    private final BookingRepo bookingRepo;
    private final PaymentRepo paymentRepo;
    private final CustomerRepo customerRepo;
    private final StaffRepo staffRepo;

    private final DecimalFormat currencyFormatter = new DecimalFormat("#,### đ");
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Pattern ROOM_NUMBER_PATTERN = Pattern.compile("(?:phòng|phong|\\bp)\\s*0*([1-9]\\d{1,3})\\b", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    public HotelContextServiceImpl(RoomRepo roomRepo,
                                  RoomTypeRepo roomTypeRepo,
                                  ServiceRepo serviceRepo,
                                  PromotionRepo promotionRepo,
                                  PaymentMethodRepo paymentMethodRepo,
                                  InvoiceRepo invoiceRepo,
                                  BookingRepo bookingRepo,
                                  PaymentRepo paymentRepo,
                                  CustomerRepo customerRepo,
                                  StaffRepo staffRepo) {
        this.roomRepo = roomRepo;
        this.roomTypeRepo = roomTypeRepo;
        this.serviceRepo = serviceRepo;
        this.promotionRepo = promotionRepo;
        this.paymentMethodRepo = paymentMethodRepo;
        this.invoiceRepo = invoiceRepo;
        this.bookingRepo = bookingRepo;
        this.paymentRepo = paymentRepo;
        this.customerRepo = customerRepo;
        this.staffRepo = staffRepo;
    }

    @Override
    public String buildRealtimeHotelContext() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== DỮ LIỆU THỰC TẾ KHÁCH SẠN LOTUSSTAY HOTEL & SUITES ===\n");
        sb.append("Địa chỉ: 123 Luxury Boulevard, TP. Hồ Chí Minh | Hotline: 1900 6868 | Email: contact@lotusstay.com\n");
        sb.append("Chính sách chung:\n");
        sb.append("- Giờ nhận phòng (Check-in): từ 14:00.\n");
        sb.append("- Giờ trả phòng (Check-out): trước 12:00.\n");
        sb.append("- Nhận phòng sớm / Trả phòng muộn tính phụ thu theo giờ lưu trú.\n\n");

        // 1. Tình trạng phòng thực tế
        List<Room> allRooms = roomRepo.findByActiveTrue();
        long countTrong = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.TRONG).count();
        long countDatTruoc = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.DAT_TRUOC).count();
        long countDangO = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.DANG_O).count();
        long countDangDon = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.DANG_DON).count();
        long countBaoTri = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.DANG_BAO_TRI).count();

        sb.append("1. THỐNG KÊ PHÒNG HIỆN TẠI (Tổng số: ").append(allRooms.size()).append(" phòng):\n");
        sb.append("   - Phòng TRỐNG (sẵn sàng đón khách): ").append(countTrong).append(" phòng");
        List<String> listTrong = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.TRONG).map(Room::getRoomNumber).limit(15).toList();
        if (!listTrong.isEmpty()) sb.append(" [").append(String.join(", ", listTrong)).append("]");
        sb.append("\n");
        sb.append("   - Phòng ĐẶT TRƯỚC: ").append(countDatTruoc).append(" phòng\n");
        sb.append("   - Phòng ĐANG CÓ KHÁCH Ở: ").append(countDangO).append(" phòng\n");
        sb.append("   - Phòng ĐANG DỌN DẸP: ").append(countDangDon).append(" phòng\n");
        sb.append("   - Phòng BẢO TRÌ: ").append(countBaoTri).append(" phòng\n\n");

        // 2. Danh mục loại phòng & bảng giá
        List<RoomType> roomTypes = roomTypeRepo.findByActiveTrue();
        sb.append("2. DANH MỤC HẠNG PHÒNG & BẢNG GIÁ:\n");
        for (RoomType rt : roomTypes) {
            sb.append("   * ").append(rt.getName())
                    .append(" (Tối đa: ").append(rt.getMaxOccupancy() != null ? rt.getMaxOccupancy() : 2).append(" người)")
                    .append(" - Giá cơ bản / đêm: ").append(formatMoney(rt.getBasePrice()))
                    .append("\n");
        }
        sb.append("\n");

        // 3. Dịch vụ khách sạn
        List<com.example.hotel_management_project.Models.Entity.Service> services = serviceRepo.findByActiveTrue();
        sb.append("3. CÁC DỊCH VỤ KHÁCH SẠN ĐANG PHỤC VỤ:\n");
        for (var s : services) {
            sb.append("   * ").append(s.getName())
                    .append(" - Đơn giá: ").append(formatMoney(s.getPrice()))
                    .append("\n");
        }
        sb.append("\n");

        // 4. Khuyến mãi đang áp dụng
        List<Promotion> promotions = promotionRepo.findByActiveTrue();
        LocalDate now = LocalDate.now();
        List<Promotion> activePromos = promotions.stream()
                .filter(p -> p.getStartDate() != null && p.getEndDate() != null && !p.getStartDate().isAfter(now) && !p.getEndDate().isBefore(now))
                .toList();

        sb.append("4. CHƯƠNG TRÌNH KHUYẾN MÃI ĐANG HIỆU LỰC:\n");
        if (activePromos.isEmpty()) {
            sb.append("   (Hiện chưa có mã khuyến mãi nào đang trong thời gian diễn ra)\n");
        } else {
            for (Promotion p : activePromos) {
                sb.append("   * Mã: ").append(p.getCode()).append(" - ").append(p.getName())
                        .append(": Giảm ").append(p.getDiscountValue())
                        .append(p.getDiscountType() != null && p.getDiscountType().name().contains("PHAN_TRAM") ? "%" : " đ")
                        .append(" (Đến ngày ").append(p.getEndDate().format(dateFormatter)).append(")\n");
            }
        }
        sb.append("\n");

        // 5. Phương thức thanh toán
        List<PaymentMethod> pms = paymentMethodRepo.findByActiveTrue();
        sb.append("5. PHƯƠNG THỨC THANH TOÁN CHẤP NHẬN:\n");
        for (PaymentMethod pm : pms) {
            sb.append("   * ").append(pm.getName());
            if (pm.getBankName() != null && !pm.getBankName().isBlank()) {
                sb.append(" - ").append(pm.getBankName())
                        .append(", STK: ").append(pm.getAccountNumber())
                        .append(", Chủ TK: ").append(pm.getAccountHolderName());
            }
            if (pm.getNote() != null && !pm.getNote().isBlank()) {
                sb.append(" (Ghi chú: ").append(pm.getNote()).append(")");
            }
            sb.append("\n");
        }
        sb.append("\n");

        // 6. Hóa đơn & Công nợ thực tế
        List<Invoice> invoices = invoiceRepo.findAllWithDetailsList();
        Map<Long, BigDecimal> paidMap = loadPaidAmountMap();
        BigDecimal totalBilled = BigDecimal.ZERO;
        BigDecimal totalCollected = BigDecimal.ZERO;
        BigDecimal totalOutstanding = BigDecimal.ZERO;
        List<Invoice> unpaidList = new ArrayList<>();
        long paidCount = 0;

        for (Invoice inv : invoices) {
            if (inv.getPaymentStatus() == PaymentStatus.DA_HUY) continue;
            BigDecimal total = safeAmount(inv.getTotalAmount());
            BigDecimal paid = safeAmount(paidMap.get(inv.getId())).min(total);
            BigDecimal rem = total.subtract(paid).max(BigDecimal.ZERO);
            totalBilled = totalBilled.add(total);
            totalCollected = totalCollected.add(paid);
            totalOutstanding = totalOutstanding.add(rem);
            if (inv.getPaymentStatus() == PaymentStatus.DA_THANH_TOAN || rem.compareTo(BigDecimal.ZERO) == 0) {
                paidCount++;
            } else {
                unpaidList.add(inv);
            }
        }

        sb.append("6. HÓA ĐƠN & CÔNG NỢ THỰC TẾ (Tổng: ").append(invoices.size()).append(" hóa đơn):\n");
        sb.append("   - Tổng giá trị hóa đơn (không tính đã hủy): ").append(formatMoney(totalBilled)).append("\n");
        sb.append("   - Tổng tiền đã thu: ").append(formatMoney(totalCollected)).append(" (").append(paidCount).append(" hóa đơn đã thanh toán đủ)\n");
        sb.append("   - Tổng công nợ chưa thu: ").append(formatMoney(totalOutstanding)).append(" (").append(unpaidList.size()).append(" hóa đơn chưa thu đủ)\n");
        for (Invoice inv : unpaidList) {
            BigDecimal total = safeAmount(inv.getTotalAmount());
            BigDecimal paid = safeAmount(paidMap.get(inv.getId())).min(total);
            BigDecimal rem = total.subtract(paid).max(BigDecimal.ZERO);
            sb.append("     * ").append(formatInvoiceLine(inv, total, paid, rem)).append("\n");
        }
        sb.append("\n");

        // 7. Đơn đặt phòng hiện hành (Đang ở & Đặt trước)
        List<Booking> bookings = bookingRepo.findAllWithDetails();
        List<Booking> staying = bookings.stream().filter(b -> b.getStatus() == BookingStatus.DANG_O).toList();
        List<Booking> reserved = bookings.stream().filter(b -> b.getStatus() == BookingStatus.DAT_TRUOC).toList();
        sb.append("7. ĐƠN ĐẶT PHÒNG ĐANG HOẠT ĐỘNG (Tổng: ").append(bookings.size()).append(" đơn):\n");
        sb.append("   - Đang lưu trú (DANG_O): ").append(staying.size()).append(" đơn\n");
        for (Booking b : staying) {
            sb.append("     * ").append(formatBookingLine(b)).append("\n");
        }
        sb.append("   - Đặt trước (DAT_TRUOC): ").append(reserved.size()).append(" đơn\n");
        for (Booking b : reserved) {
            sb.append("     * ").append(formatBookingLine(b)).append("\n");
        }
        sb.append("\n");

        // 8. Khách hàng & Nhân sự
        long customerCount = customerRepo.findByActiveTrue().size();
        List<Staff> activeStaff = staffRepo.findByActiveTrue();
        sb.append("8. KHÁCH HÀNG & NHÂN SỰ:\n");
        sb.append("   - Tổng khách hàng đang hoạt động: ").append(customerCount).append("\n");
        sb.append("   - Nhân sự đang hoạt động: ").append(activeStaff.size()).append(" nhân viên\n");

        return sb.toString();
    }

    @Override
    public String generateDirectAnswer(String userMessage) {
        if (userMessage == null) userMessage = "";
        String msgLower = userMessage.toLowerCase(Locale.ROOT).trim();

        // 0. Tra cứu theo số phòng cụ thể (VD: "phòng 404", "p404")
        Matcher roomMatcher = ROOM_NUMBER_PATTERN.matcher(userMessage);
        if (roomMatcher.find() && !msgLower.contains("bảng giá") && !msgLower.contains("tình trạng phòng")) {
            String targetRoomNum = roomMatcher.group(1);
            String roomLookup = answerSpecificRoom(targetRoomNum);
            if (roomLookup != null) {
                return roomLookup;
            }
        }

        // 1. Hóa đơn / Chưa thu tiền / Công nợ / Đã thanh toán
        if (containsAny(msgLower, "hóa đơn", "hoa don", "chưa thu", "chua thu", "chưa thanh toán", "chua thanh toan",
                "còn nợ", "con no", "công nợ", "cong no", "nợ tiền", "một phần", "mot phan", "invoice", "bill")) {
            return answerInvoicesQuery(msgLower);
        }

        // 2. Doanh thu / Báo cáo tài chính
        if (containsAny(msgLower, "doanh thu", "thu nhập", "tổng thu", "tong thu", "tài chính", "tai chinh", "thống kê", "thong ke")) {
            return answerRevenueStats();
        }

        // 3. Đơn đặt phòng / Đang ở / Đặt trước
        if (containsAny(msgLower, "đặt phòng", "dat phong", "booking", "đang ở", "dang o", "đặt trước", "dat truoc",
                "khách đang ở", "đơn đặt", "lịch đặt", "lưu trú")) {
            return answerBookingsQuery(msgLower);
        }

        // 4. Khách hàng
        if (containsAny(msgLower, "khách hàng", "khach hang", "tìm khách", "tim khach")) {
            return answerCustomersQuery(msgLower);
        }

        // 5. Nhân viên
        if (containsAny(msgLower, "nhân viên", "nhan vien", "nhân sự", "nhan su", "lễ tân", "le tan")) {
            return answerStaffQuery();
        }

        // 6. Tình trạng phòng trống
        if (containsAny(msgLower, "tình trạng phòng", "tinh trang phong", "phòng trống", "phong trong", "còn phòng", "con phong", "sơ đồ phòng")) {
            List<Room> allRooms = roomRepo.findByActiveTrue();
            long countTrong = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.TRONG).count();
            long countDatTruoc = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.DAT_TRUOC).count();
            long countDangO = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.DANG_O).count();
            long countDangDon = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.DANG_DON).count();
            long countBaoTri = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.DANG_BAO_TRI).count();

            List<String> listTrong = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.TRONG).map(Room::getRoomNumber).limit(12).toList();

            return String.format("""
                    🏨 **TÌNH TRẠNG PHÒNG HIỆN TẠI TẠI LOTUSSTAY HOTEL:**
                    
                    - 🟢 **Phòng trống (sẵn sàng đón khách):** **%d** phòng %s
                    - 🔵 **Phòng đã đặt trước:** **%d** phòng
                    - 🟣 **Phòng đang có khách lưu trú:** **%d** phòng
                    - 🟡 **Phòng đang dọn dẹp:** **%d** phòng
                    - 🔧 **Phòng đang bảo trì:** **%d** phòng
                    
                    📌 *Tổng quy mô:* **%d** phòng đang hoạt động.
                    """,
                    countTrong,
                    listTrong.isEmpty() ? "" : "(Phòng: " + String.join(", ", listTrong) + (countTrong > 12 ? ",..." : "") + ")",
                    countDatTruoc, countDangO, countDangDon, countBaoTri, allRooms.size());
        }

        // 7. Bảng giá & Loại phòng
        if (containsAny(msgLower, "giá phòng", "gia phong", "bảng giá", "bang gia", "loại phòng", "loai phong", "hạng phòng")) {
            List<RoomType> roomTypes = roomTypeRepo.findByActiveTrue();
            StringBuilder sb = new StringBuilder("💎 **BẢNG GIÁ & CÁC HẠNG PHÒNG LOTUSSTAY HOTEL & SUITES:**\n\n");
            for (RoomType rt : roomTypes) {
                sb.append("• **").append(rt.getName()).append(":**\n")
                        .append("   - Giá qua đêm: `").append(formatMoney(rt.getBasePrice())).append("`\n")
                        .append("   - Sức chứa tối đa: ").append(rt.getMaxOccupancy() != null ? rt.getMaxOccupancy() : 2).append(" người\n\n");
            }
            sb.append("💡 *Lưu ý: Giá chưa bao gồm dịch vụ phát sinh ngoài gói lưu trú.*");
            return sb.toString();
        }

        // 8. Dịch vụ
        if (containsAny(msgLower, "dịch vụ", "dich vu", "service", "ăn uống", "giặt")) {
            List<com.example.hotel_management_project.Models.Entity.Service> services = serviceRepo.findByActiveTrue();
            StringBuilder sb = new StringBuilder("🛎️ **DANH SÁCH DỊCH VỤ TIỆN ÍCH TẠI LOTUSSTAY:**\n\n");
            for (var s : services) {
                sb.append("• **").append(s.getName()).append("**: `").append(formatMoney(s.getPrice())).append("`\n");
            }
            return sb.toString();
        }

        // 9. Khuyến mãi
        if (containsAny(msgLower, "khuyến mãi", "khuyen mai", "giảm giá", "giam gia", "voucher", "ưu đãi")) {
            List<Promotion> promotions = promotionRepo.findByActiveTrue();
            LocalDate now = LocalDate.now();
            List<Promotion> activePromos = promotions.stream()
                    .filter(p -> p.getStartDate() != null && p.getEndDate() != null && !p.getStartDate().isAfter(now) && !p.getEndDate().isBefore(now))
                    .toList();

            if (activePromos.isEmpty()) {
                return "🎁 Hiện tại LotusStay chưa có chương trình khuyến mãi nào đang trong thời gian hiệu lực.";
            }
            StringBuilder sb = new StringBuilder("🎁 **CHƯƠNG TRÌNH KHUYẾN MÃI ĐANG ÁP DỤNG:**\n\n");
            for (Promotion p : activePromos) {
                sb.append("• Mã **").append(p.getCode()).append("** — *").append(p.getName()).append("*\n")
                        .append("   - Mức giảm: **").append(p.getDiscountValue())
                        .append(p.getDiscountType() != null && p.getDiscountType().name().contains("PHAN_TRAM") ? "%" : " đ").append("**\n")
                        .append("   - Thời hạn: Từ ").append(p.getStartDate().format(dateFormatter))
                        .append(" đến ").append(p.getEndDate().format(dateFormatter)).append("\n\n");
            }
            return sb.toString();
        }

        // 10. Phương thức thanh toán
        if (containsAny(msgLower, "thanh toán", "thanh toan", "chuyển khoản", "chuyen khoan", "tiền mặt", "qr", "ngân hàng", "stk")) {
            List<PaymentMethod> pms = paymentMethodRepo.findByActiveTrue();
            StringBuilder sb = new StringBuilder("💳 **PHƯƠNG THỨC THANH TOÁN TẠI KHÁCH SẠN LOTUSSTAY:**\n\n");
            for (PaymentMethod pm : pms) {
                sb.append("• **").append(pm.getName()).append("**:\n");
                if (pm.getBankName() != null && !pm.getBankName().isBlank()) {
                    sb.append("   - Ngân hàng: ").append(pm.getBankName()).append("\n")
                            .append("   - Số tài khoản: `").append(pm.getAccountNumber()).append("`\n")
                            .append("   - Chủ tài khoản: **").append(pm.getAccountHolderName()).append("**\n");
                }
                if (pm.getNote() != null && !pm.getNote().isBlank()) {
                    sb.append("   - Ghi chú: ").append(pm.getNote()).append("\n");
                }
                sb.append("\n");
            }
            return sb.toString();
        }

        // 11. Quy định check-in / check-out
        if (containsAny(msgLower, "nhận phòng", "trả phòng", "check in", "check out", "quy định", "quy dinh")) {
            return """
                    🕒 **QUY ĐỊNH NHẬN VÀ TRẢ PHÒNG TẠI LOTUSSTAY HOTEL:**
                    
                    • **Giờ nhận phòng (Check-in):** từ **14:00** trở đi.
                    • **Giờ trả phòng (Check-out):** trước **12:00** trưa.
                    • **Nhận phòng sớm / Trả phòng trễ:** Tính phụ thu theo quy định hoặc liên hệ quầy Lễ tân để sắp xếp nếu phòng trống.
                    • **Giấy tờ cần xuất trình:** CCCD / Hộ chiếu còn hiệu lực của khách lưu trú.
                    """;
        }

        // 12. Chào hỏi
        if (containsAny(msgLower, "chào", "hello", "hi", "bạn là ai")) {
            return """
                    Xin chào Anh/Chị! 👋 Em là **LotusStay AI** — Trợ lý vận hành & tra cứu dữ liệu thời gian thực của LotusStay Hotel.
                    
                    Em có thể truy xuất trực tiếp dữ liệu từ hệ thống cho Anh/Chị:
                    • 🧾 **Hóa đơn & Công nợ:** *"Hóa đơn nào chưa thu tiền?"*, *"Hóa đơn đã thanh toán?"*
                    • 📅 **Đơn đặt phòng:** *"Danh sách đơn đang ở và đặt trước?"*
                    • 📊 **Doanh thu:** *"Thống kê doanh thu và công nợ?"*
                    • 🏨 **Phòng & Bảng giá:** *"Tình trạng phòng hôm nay?"*, *"Chi tiết phòng 404"*
                    • 🛎️ **Dịch vụ, Khuyến mãi, STK thanh toán, Quy định**
                    
                    Anh/Chị muốn kiểm tra thông tin nào ạ?
                    """;
        }

        // Default fallback
        return String.format("""
                Dạ, LotusStay AI đã tiếp nhận câu hỏi: *"%s"* nhưng chưa nhận diện rõ từ khóa tra cứu.
                
                Anh/Chị có thể hỏi trực tiếp theo dữ liệu thực tế trong hệ thống, ví dụ:
                • **"Hóa đơn nào chưa thu tiền?"** hoặc **"Hóa đơn đã thanh toán"**
                • **"Đơn đặt phòng đang ở & đặt trước"** hoặc **"Chi tiết phòng 404"**
                • **"Thống kê doanh thu & công nợ"**
                • **"Tình trạng phòng"** / **"Bảng giá"** / **"Dịch vụ"** / **"Khuyến mãi"** / **"Thanh toán"**
                • **"Danh sách khách hàng"** / **"Danh sách nhân viên"**
                """, userMessage);
    }

    private String answerInvoicesQuery(String msgLower) {
        List<Invoice> invoices = invoiceRepo.findAllWithDetailsList();
        if (invoices.isEmpty()) {
            return "🧾 Hiện chưa có hóa đơn nào trong hệ thống.";
        }
        Map<Long, BigDecimal> paidMap = loadPaidAmountMap();

        boolean askUnpaid = containsAny(msgLower, "chưa thu", "chua thu", "chưa thanh toán", "chua thanh toan",
                "chưa trả", "còn nợ", "con no", "công nợ", "cong no", "nợ", "một phần", "mot phan");
        boolean askPaid = !askUnpaid && containsAny(msgLower, "đã thanh toán", "da thanh toan", "đã thu", "hoàn tất");

        List<Invoice> chuaThanhToan = new ArrayList<>();
        List<Invoice> motPhan = new ArrayList<>();
        List<Invoice> daThanhToan = new ArrayList<>();

        BigDecimal totalDebt = BigDecimal.ZERO;
        BigDecimal totalCollected = BigDecimal.ZERO;

        for (Invoice inv : invoices) {
            if (inv.getPaymentStatus() == PaymentStatus.DA_HUY) continue;
            BigDecimal total = safeAmount(inv.getTotalAmount());
            BigDecimal paid = safeAmount(paidMap.get(inv.getId())).min(total);
            BigDecimal rem = total.subtract(paid).max(BigDecimal.ZERO);
            totalCollected = totalCollected.add(paid);

            if (inv.getPaymentStatus() == PaymentStatus.DA_THANH_TOAN || rem.compareTo(BigDecimal.ZERO) == 0) {
                daThanhToan.add(inv);
            } else if (paid.compareTo(BigDecimal.ZERO) > 0 || inv.getPaymentStatus() == PaymentStatus.THANH_TOAN_MOT_PHAN) {
                motPhan.add(inv);
                totalDebt = totalDebt.add(rem);
            } else {
                chuaThanhToan.add(inv);
                totalDebt = totalDebt.add(rem);
            }
        }

        StringBuilder sb = new StringBuilder();
        if (askUnpaid) {
            int totalUnpaidCount = chuaThanhToan.size() + motPhan.size();
            if (totalUnpaidCount == 0) {
                return "✅ Tuyệt vời! Hiện tại **tất cả hóa đơn đều đã được thu đủ tiền** (không còn công nợ chưa thu).";
            }
            sb.append("🧾 **DANH SÁCH HÓA ĐƠN CHƯA THU ĐỦ TIỀN (Tổng: ").append(totalUnpaidCount)
                    .append(" hóa đơn | Công nợ còn thu: `").append(formatMoney(totalDebt)).append("`):**\n\n");

            if (!chuaThanhToan.isEmpty()) {
                sb.append("🔴 **Chưa thanh toán (").append(chuaThanhToan.size()).append(" hóa đơn):**\n");
                for (Invoice inv : chuaThanhToan) {
                    BigDecimal total = safeAmount(inv.getTotalAmount());
                    BigDecimal paid = safeAmount(paidMap.get(inv.getId())).min(total);
                    BigDecimal rem = total.subtract(paid).max(BigDecimal.ZERO);
                    sb.append("• ").append(formatInvoiceLine(inv, total, paid, rem)).append("\n");
                }
                sb.append("\n");
            }
            if (!motPhan.isEmpty()) {
                sb.append("🟣 **Thanh toán một phần — còn nợ (").append(motPhan.size()).append(" hóa đơn):**\n");
                for (Invoice inv : motPhan) {
                    BigDecimal total = safeAmount(inv.getTotalAmount());
                    BigDecimal paid = safeAmount(paidMap.get(inv.getId())).min(total);
                    BigDecimal rem = total.subtract(paid).max(BigDecimal.ZERO);
                    sb.append("• ").append(formatInvoiceLine(inv, total, paid, rem)).append("\n");
                }
            }
            return sb.toString();
        }

        if (askPaid) {
            sb.append("✅ **DANH SÁCH HÓA ĐƠN ĐÃ THANH TOÁN ĐỦ (").append(daThanhToan.size())
                    .append(" hóa đơn):**\n\n");
            for (Invoice inv : daThanhToan.stream().limit(15).toList()) {
                BigDecimal total = safeAmount(inv.getTotalAmount());
                sb.append("• ").append(formatInvoiceLine(inv, total, total, BigDecimal.ZERO)).append("\n");
            }
            if (daThanhToan.size() > 15) {
                sb.append("\n... và ").append(daThanhToan.size() - 15).append(" hóa đơn khác.");
            }
            return sb.toString();
        }

        sb.append("🧾 **TỔNG QUAN HÓA ĐƠN HỆ THỐNG:**\n\n")
                .append("• ✅ Đã thanh toán đủ: **").append(daThanhToan.size()).append("** hóa đơn (Tổng đã thu: `")
                .append(formatMoney(totalCollected)).append("`)\n")
                .append("• 🟣 Thanh toán một phần: **").append(motPhan.size()).append("** hóa đơn\n")
                .append("• 🔴 Chưa thanh toán: **").append(chuaThanhToan.size()).append("** hóa đơn\n")
                .append("• 💰 Tổng công nợ còn phải thu: `").append(formatMoney(totalDebt)).append("`\n\n");

        if (!chuaThanhToan.isEmpty() || !motPhan.isEmpty()) {
            sb.append("**Các hóa đơn đang cần thu tiền:**\n");
            List<Invoice> combined = new ArrayList<>();
            combined.addAll(chuaThanhToan);
            combined.addAll(motPhan);
            for (Invoice inv : combined.stream().limit(10).toList()) {
                BigDecimal total = safeAmount(inv.getTotalAmount());
                BigDecimal paid = safeAmount(paidMap.get(inv.getId())).min(total);
                BigDecimal rem = total.subtract(paid).max(BigDecimal.ZERO);
                sb.append("• ").append(formatInvoiceLine(inv, total, paid, rem)).append("\n");
            }
        }
        return sb.toString();
    }

    private String answerBookingsQuery(String msgLower) {
        List<Booking> all = bookingRepo.findAllWithDetails();
        List<Booking> staying = all.stream().filter(b -> b.getStatus() == BookingStatus.DANG_O).toList();
        List<Booking> reserved = all.stream().filter(b -> b.getStatus() == BookingStatus.DAT_TRUOC).toList();
        long checkedOut = all.stream().filter(b -> b.getStatus() == BookingStatus.DA_TRA).count();
        long cancelled = all.stream().filter(b -> b.getStatus() == BookingStatus.DA_HUY).count();

        StringBuilder sb = new StringBuilder("📅 **TÌNH HÌNH ĐẶT PHÒNG & LƯU TRÚ HIỆN TẠI:**\n\n");
        sb.append("• 🟣 Đang ở (`DANG_O`): **").append(staying.size()).append("** đơn\n");
        sb.append("• 🔵 Đặt trước (`DAT_TRUOC`): **").append(reserved.size()).append("** đơn\n");
        sb.append("• 🟢 Đã trả (`DA_TRA`): **").append(checkedOut).append("** đơn  |  🔴 Đã hủy: **").append(cancelled).append("** đơn\n\n");

        boolean askReservedOnly = msgLower.contains("đặt trước") && !msgLower.contains("đang ở");
        boolean askStayingOnly = msgLower.contains("đang ở") && !msgLower.contains("đặt trước");

        if (!askReservedOnly && !staying.isEmpty()) {
            sb.append("🟣 **Danh sách khách đang lưu trú:**\n");
            for (Booking b : staying) {
                sb.append("• ").append(formatBookingLine(b)).append("\n");
            }
            sb.append("\n");
        }
        if (!askStayingOnly && !reserved.isEmpty()) {
            sb.append("🔵 **Danh sách đơn đặt trước:**\n");
            for (Booking b : reserved) {
                sb.append("• ").append(formatBookingLine(b)).append("\n");
            }
        }
        if (staying.isEmpty() && reserved.isEmpty()) {
            sb.append("Hiện chưa có đơn nào ở trạng thái Đang ở hoặc Đặt trước.");
        }
        return sb.toString();
    }

    private String answerRevenueStats() {
        List<Invoice> invoices = invoiceRepo.findAllWithDetailsList();
        Map<Long, BigDecimal> paidMap = loadPaidAmountMap();

        BigDecimal totalBilled = BigDecimal.ZERO;
        BigDecimal totalCollected = BigDecimal.ZERO;
        BigDecimal totalDebt = BigDecimal.ZERO;
        int validCount = 0;

        for (Invoice inv : invoices) {
            if (inv.getPaymentStatus() == PaymentStatus.DA_HUY) continue;
            validCount++;
            BigDecimal total = safeAmount(inv.getTotalAmount());
            BigDecimal paid = safeAmount(paidMap.get(inv.getId())).min(total);
            BigDecimal rem = total.subtract(paid).max(BigDecimal.ZERO);
            totalBilled = totalBilled.add(total);
            totalCollected = totalCollected.add(paid);
            totalDebt = totalDebt.add(rem);
        }

        List<Room> rooms = roomRepo.findByActiveTrue();
        long occupied = rooms.stream().filter(r -> r.getStatus() == RoomStatus.DANG_O).count();

        return String.format("""
                📊 **THỐNG KÊ TÀI CHÍNH & VẬN HÀNH LOTUSSTAY:**
                
                • 🧾 Tổng số hóa đơn hiệu lực: **%d** hóa đơn
                • 💵 Tổng giá trị hóa đơn: `%s`
                • ✅ **Tổng tiền đã thực thu:** `%s`
                • ⏳ **Tổng công nợ chưa thu:** `%s`
                • 🏨 Công suất phòng đang ở hiện tại: **%d / %d** phòng
                """,
                validCount,
                formatMoney(totalBilled),
                formatMoney(totalCollected),
                formatMoney(totalDebt),
                occupied, rooms.size());
    }

    private String answerCustomersQuery(String msgLower) {
        List<Customer> customers = customerRepo.findByActiveTrue();
        StringBuilder sb = new StringBuilder("👥 **THÔNG TIN KHÁCH HÀNG (Tổng: " + customers.size() + " khách hàng):**\n\n");
        for (Customer c : customers.stream().limit(15).toList()) {
            sb.append("• **").append(c.getFullName()).append("** — SĐT: `")
                    .append(c.getPhoneNumber() != null ? c.getPhoneNumber() : "—").append("`");
            if (c.getCitizenId() != null && !c.getCitizenId().isBlank()) {
                sb.append(" | CCCD: ").append(c.getCitizenId());
            }
            sb.append("\n");
        }
        if (customers.size() > 15) {
            sb.append("\n... và ").append(customers.size() - 15).append(" khách hàng khác.");
        }
        return sb.toString();
    }

    private String answerStaffQuery() {
        List<Staff> staffList = staffRepo.findByActiveTrue();
        StringBuilder sb = new StringBuilder("🪪 **DANH SÁCH NHÂN SỰ ĐANG HOẠT ĐỘNG (" + staffList.size() + " người):**\n\n");
        for (Staff s : staffList) {
            String roleStr = s.getRole() != null ? s.getRole().name() : "NHÂN VIÊN";
            sb.append("• **").append(s.getFullName()).append("** (`").append(roleStr).append("`) — SĐT: ")
                    .append(s.getPhoneNumber() != null ? s.getPhoneNumber() : "—").append("\n");
        }
        return sb.toString();
    }

    private String answerSpecificRoom(String roomNumber) {
        Optional<Room> roomOpt = roomRepo.findByActiveTrue().stream()
                .filter(r -> r.getRoomNumber() != null && r.getRoomNumber().equalsIgnoreCase(roomNumber))
                .findFirst();
        if (roomOpt.isEmpty()) return null;

        Room r = roomOpt.get();
        String typeName = r.getRoomType() != null ? r.getRoomType().getName() : "—";
        String price = r.getRoomType() != null ? formatMoney(r.getRoomType().getBasePrice()) : "—";
        String statusLabel = r.getStatus() != null ? r.getStatus().getLabel() : "—";

        StringBuilder sb = new StringBuilder();
        sb.append("🏨 **CHI TIẾT PHÒNG ").append(r.getRoomNumber()).append(":**\n\n")
                .append("• Hạng phòng: **").append(typeName).append("** (`").append(price).append("/đêm`)\n")
                .append("• Tầng: ").append(r.getFloor() != null ? r.getFloor() : "—")
                .append("  |  Trạng thái hiện tại: **").append(statusLabel).append("**\n");

        List<Booking> activeBookings = bookingRepo.findAllWithDetails().stream()
                .filter(b -> b.getRoom() != null && r.getId().equals(b.getRoom().getId())
                        && (b.getStatus() == BookingStatus.DANG_O || b.getStatus() == BookingStatus.DAT_TRUOC))
                .toList();
        if (!activeBookings.isEmpty()) {
            sb.append("\n📅 **Đơn đặt phòng đang gắn với phòng này:**\n");
            for (Booking b : activeBookings) {
                sb.append("• ").append(formatBookingLine(b)).append("\n");
            }
        }

        Map<Long, BigDecimal> paidMap = loadPaidAmountMap();
        List<Invoice> roomInvoices = invoiceRepo.findAllWithDetailsList().stream()
                .filter(i -> i.getBooking() != null && i.getBooking().getRoom() != null
                        && r.getId().equals(i.getBooking().getRoom().getId())
                        && i.getPaymentStatus() != PaymentStatus.DA_HUY)
                .limit(3)
                .toList();
        if (!roomInvoices.isEmpty()) {
            sb.append("\n🧾 **Hóa đơn gần nhất của phòng ").append(r.getRoomNumber()).append(":**\n");
            for (Invoice inv : roomInvoices) {
                BigDecimal total = safeAmount(inv.getTotalAmount());
                BigDecimal paid = safeAmount(paidMap.get(inv.getId())).min(total);
                BigDecimal rem = total.subtract(paid).max(BigDecimal.ZERO);
                sb.append("• ").append(formatInvoiceLine(inv, total, paid, rem)).append("\n");
            }
        }
        return sb.toString();
    }

    private Map<Long, BigDecimal> loadPaidAmountMap() {
        Map<Long, BigDecimal> map = new HashMap<>();
        for (Payment p : paymentRepo.findAllSuccessfulWithMethod()) {
            if (p.getInvoice() != null && p.getInvoice().getId() != null) {
                map.merge(p.getInvoice().getId(), safeAmount(p.getAmount()), BigDecimal::add);
            }
        }
        return map;
    }

    private String formatInvoiceLine(Invoice inv, BigDecimal total, BigDecimal paid, BigDecimal rem) {
        String code = String.format("HD%03d", inv.getId());
        String guest = (inv.getBooking() != null && inv.getBooking().getCustomer() != null)
                ? inv.getBooking().getCustomer().getFullName() : "Khách lẻ";
        String phone = (inv.getBooking() != null && inv.getBooking().getCustomer() != null
                && inv.getBooking().getCustomer().getPhoneNumber() != null)
                ? " (" + inv.getBooking().getCustomer().getPhoneNumber() + ")" : "";
        String room = (inv.getBooking() != null && inv.getBooking().getRoom() != null)
                ? "Phòng " + inv.getBooking().getRoom().getRoomNumber() : "—";
        String status = inv.getPaymentStatus() != null ? inv.getPaymentStatus().getLabel() : "—";

        return String.format("**%s** | %s — Khách: **%s**%s | Tổng: `%s` | Đã thu: `%s` | Còn nợ: **`%s`** (*%s*)",
                code, room, guest, phone, formatMoney(total), formatMoney(paid), formatMoney(rem), status);
    }

    private String formatBookingLine(Booking b) {
        String room = b.getRoom() != null ? "Phòng " + b.getRoom().getRoomNumber() : "—";
        String guest = b.getCustomer() != null ? b.getCustomer().getFullName() : "—";
        String phone = (b.getCustomer() != null && b.getCustomer().getPhoneNumber() != null)
                ? " (" + b.getCustomer().getPhoneNumber() + ")" : "";
        String inStr = b.getCheckInDate() != null ? b.getCheckInDate().format(dateFormatter) : "—";
        String outStr = b.getExpectedCheckOutDate() != null ? b.getExpectedCheckOutDate().format(dateFormatter) : "—";
        String st = b.getStatus() != null ? b.getStatus().getLabel() : "—";
        return String.format("**Đơn #%d** | %s — Khách: **%s**%s | %s → %s (*%s*)",
                b.getId(), room, guest, phone, inStr, outStr, st);
    }

    private boolean containsAny(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    private BigDecimal safeAmount(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    private String formatMoney(BigDecimal amount) {
        if (amount == null) return "0 đ";
        return currencyFormatter.format(amount);
    }
}
