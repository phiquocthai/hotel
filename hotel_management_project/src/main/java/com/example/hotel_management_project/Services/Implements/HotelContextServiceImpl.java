package com.example.hotel_management_project.Services.Implements;

import com.example.hotel_management_project.Models.Entity.*;
import com.example.hotel_management_project.Models.Enums.RoomStatus;
import com.example.hotel_management_project.Repository.*;
import com.example.hotel_management_project.Services.HotelContextService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class HotelContextServiceImpl implements HotelContextService {

    private final RoomRepo roomRepo;
    private final RoomTypeRepo roomTypeRepo;
    private final ServiceRepo serviceRepo;
    private final PromotionRepo promotionRepo;
    private final PaymentMethodRepo paymentMethodRepo;

    private final DecimalFormat currencyFormatter = new DecimalFormat("#,### đ");
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public HotelContextServiceImpl(RoomRepo roomRepo,
                                  RoomTypeRepo roomTypeRepo,
                                  ServiceRepo serviceRepo,
                                  PromotionRepo promotionRepo,
                                  PaymentMethodRepo paymentMethodRepo) {
        this.roomRepo = roomRepo;
        this.roomTypeRepo = roomTypeRepo;
        this.serviceRepo = serviceRepo;
        this.promotionRepo = promotionRepo;
        this.paymentMethodRepo = paymentMethodRepo;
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
        long countDangO = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.DANG_O).count();
        long countDangDon = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.DANG_DON).count();
        long countBaoTri = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.DANG_BAO_TRI).count();

        sb.append("1. THỐNG KÊ PHÒNG HIỆN TẠI (Tổng số: ").append(allRooms.size()).append(" phòng):\n");
        sb.append("   - Phòng TRỐNG (sẵn sàng đón khách): ").append(countTrong).append(" phòng");
        List<String> listTrong = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.TRONG).map(Room::getRoomNumber).limit(15).toList();
        if (!listTrong.isEmpty()) sb.append(" [VD: ").append(String.join(", ", listTrong)).append("]");
        sb.append("\n");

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
                        .append(p.getDiscountType() != null && p.getDiscountType().name().contains("PERCENT") ? "%" : " đ")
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

        return sb.toString();
    }

    @Override
    public String generateDirectAnswer(String userMessage) {
        if (userMessage == null) userMessage = "";
        String msgLower = userMessage.toLowerCase(Locale.ROOT).trim();

        // Check if asking about room status
        if (msgLower.contains("tình trạng phòng") || msgLower.contains("phòng trống") || msgLower.contains("còn phòng") || msgLower.contains("hôm nay còn phòng")) {
            List<Room> allRooms = roomRepo.findByActiveTrue();
            long countTrong = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.TRONG).count();
            long countDangO = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.DANG_O).count();
            long countDangDon = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.DANG_DON).count();
            long countBaoTri = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.DANG_BAO_TRI).count();

            List<String> listTrong = allRooms.stream().filter(r -> r.getStatus() == RoomStatus.TRONG).map(Room::getRoomNumber).limit(10).toList();

            return String.format("""
                    🏨 **TÌNH TRẠNG PHÒNG HIỆN TẠI TẠI LOTUSSTAY HOTEL:**
                    
                    - 🟢 **Phòng trống (sẵn sàng đón khách):** **%d** phòng %s
                    - 🔴 **Phòng đang có khách lưu trú:** **%d** phòng
                    - 🟡 **Phòng đang dọn dẹp:** **%d** phòng
                    - 🔧 **Phòng đang bảo trì:** **%d** phòng
                    
                    📌 *Tổng quy mô:* **%d** phòng vật lý đang hoạt động.
                    Quý khách có thể chọn đặt phòng ngay tại màn hình **Sơ đồ phòng** hoặc gọi hotline **1900 6868** để được phục vụ nhanh nhất!
                    """,
                    countTrong,
                    listTrong.isEmpty() ? "" : "(Số phòng: " + String.join(", ", listTrong) + (!allRooms.isEmpty() && countTrong > 10 ? ",..." : "") + ")",
                    countDangO, countDangDon, countBaoTri, allRooms.size());
        }

        // Check if asking about room types / pricing
        if (msgLower.contains("giá phòng") || msgLower.contains("bảng giá") || msgLower.contains("loại phòng") || msgLower.contains("hạng phòng")) {
            List<RoomType> roomTypes = roomTypeRepo.findByActiveTrue();
            StringBuilder sb = new StringBuilder("💎 **BẢNG GIÁ & CÁC HẠNG PHÒNG LOTUSSTAY HOTEL & SUITES:**\n\n");
            for (RoomType rt : roomTypes) {
                sb.append("• **").append(rt.getName()).append(":**\n")
                        .append("   - Giá qua đêm: `").append(formatMoney(rt.getBasePrice())).append("`\n")
                        .append("   - Sức chứa tối đa: ").append(rt.getMaxOccupancy() != null ? rt.getMaxOccupancy() : 2).append(" người\n\n");
            }
            sb.append("💡 *Lưu ý: Giá đã bao gồm thuế VAT và các tiện ích phòng tiêu chuẩn.*");
            return sb.toString();
        }

        // Check if asking about services
        if (msgLower.contains("dịch vụ") || msgLower.contains("service") || msgLower.contains("ăn uống") || msgLower.contains("giặt")) {
            List<com.example.hotel_management_project.Models.Entity.Service> services = serviceRepo.findByActiveTrue();
            StringBuilder sb = new StringBuilder("🛎️ **DANH SÁCH DỊCH VỤ TIỆN ÍCH TẠI LOTUSSTAY:**\n\n");
            for (var s : services) {
                sb.append("• **").append(s.getName()).append("**: `").append(formatMoney(s.getPrice())).append("`\n");
            }
            sb.append("\n👉 Quý khách có thể yêu cầu thêm dịch vụ bất cứ lúc nào qua Lễ tân hoặc số điện thoại nội bộ.");
            return sb.toString();
        }

        // Check if asking about promotions
        if (msgLower.contains("khuyến mãi") || msgLower.contains("giảm giá") || msgLower.contains("voucher") || msgLower.contains("ưu đãi")) {
            List<Promotion> promotions = promotionRepo.findByActiveTrue();
            LocalDate now = LocalDate.now();
            List<Promotion> activePromos = promotions.stream()
                    .filter(p -> p.getStartDate() != null && p.getEndDate() != null && !p.getStartDate().isAfter(now) && !p.getEndDate().isBefore(now))
                    .toList();

            if (activePromos.isEmpty()) {
                return "🎁 Hiện tại LotusStay chưa có chương trình khuyến mãi nào đang áp dụng. Quý khách vui lòng theo dõi thông báo mới nhất từ khách sạn để nhận ưu đãi hấp dẫn!";
            }
            StringBuilder sb = new StringBuilder("🎁 **CHƯƠNG TRÌNH KHUYẾN MÃI ĐANG ÁP DỤNG:**\n\n");
            for (Promotion p : activePromos) {
                sb.append("• Mã **").append(p.getCode()).append("** — *").append(p.getName()).append("*\n")
                        .append("   - Mức giảm: **").append(p.getDiscountValue())
                        .append(p.getDiscountType() != null && p.getDiscountType().name().contains("PERCENT") ? "%" : " đ").append("**\n")
                        .append("   - Thời hạn: Từ ").append(p.getStartDate().format(dateFormatter))
                        .append(" đến ").append(p.getEndDate().format(dateFormatter)).append("\n\n");
            }
            sb.append("Nhập mã khi đặt phòng hoặc thanh toán hóa đơn để được hưởng ưu đãi trực tiếp!");
            return sb.toString();
        }

        // Check if asking about payment
        if (msgLower.contains("thanh toán") || msgLower.contains("chuyển khoản") || msgLower.contains("tiền mặt") || msgLower.contains("qr") || msgLower.contains("ngân hàng")) {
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
            sb.append("Quý khách có thể quét mã QR hiển thị trên hóa đơn hoặc thanh toán trực tiếp tại quầy Lễ tân.");
            return sb.toString();
        }

        // Check if asking about policy / check-in / check-out
        if (msgLower.contains("nhận phòng") || msgLower.contains("trả phòng") || msgLower.contains("check in") || msgLower.contains("check out") || msgLower.contains("quy định")) {
            return """
                    🕒 **QUY ĐỊNH NHẬN VÀ TRẢ PHÒNG TẠI LOTUSSTAY HOTEL:**
                    
                    • **Giờ nhận phòng (Check-in):** từ **14:00** trở đi.
                    • **Giờ trả phòng (Check-out):** trước **12:00** trưa.
                    • **Nhận phòng sớm / Trả phòng trễ:**
                      - Khách nhận phòng trước 14:00 hoặc trả phòng sau 12:00 sẽ được tính phụ thu theo số giờ quy định hoặc có thể liên hệ Lễ tân để được sắp xếp linh hoạt nếu phòng trống.
                    • **Giấy tờ cần xuất trình:** CMND / Thẻ CCCD hoặc Hộ chiếu (Passport) còn hiệu lực của tất cả khách lưu trú.
                    
                    📞 Mọi thắc mắc vui lòng liên hệ quầy Lễ tân hoặc hotline: **1900 6868**.
                    """;
        }

        // General greeting or fallback
        if (msgLower.contains("chào") || msgLower.contains("hello") || msgLower.contains("hi") || msgLower.contains("bạn là ai")) {
            return """
                    Xin chào Anh/Chị! 👋 Em là **LotusStay AI** - Trợ lý thông minh của khách sạn LotusStay Hotel & Suites.
                    
                    Em có thể hỗ trợ Anh/Chị các thông tin sau:
                    1. 🏨 **Tình trạng phòng thực tế:** Kiểm tra số phòng trống, phòng có khách, dọn dẹp...
                    2. 💎 **Bảng giá & Hạng phòng:** Xem danh sách phòng Standard, Deluxe, VIP, Suite...
                    3. 🛎️ **Dịch vụ khách sạn:** Bảng giá giặt là, ăn uống, spa, đưa đón...
                    4. 🎁 **Khuyến mãi hiện có:** Tra cứu mã ưu đãi và giảm giá.
                    5. 💳 **Thanh toán & STK:** Thông tin chuyển khoản và quét QR.
                    6. 🕒 **Chính sách nhận / trả phòng:** Giờ check-in 14:00 và check-out 12:00.
                    
                    Anh/Chị cần em giải đáp câu hỏi nào ạ?
                    """;
        }

        // Default answer showing available options
        return String.format("""
                Dạ, LotusStay AI đã tiếp nhận câu hỏi của Quý khách: *"%s"*.
                
                Dưới đây là một số thông tin Quý khách có thể tra cứu nhanh:
                • Gõ **"Tình trạng phòng"** để xem số lượng phòng trống thời gian thực.
                • Gõ **"Bảng giá"** hoặc **"Loại phòng"** để xem biểu phí các hạng phòng.
                • Gõ **"Dịch vụ"** để xem menu đồ ăn, đồ uống, giặt ủi và biểu phí.
                • Gõ **"Khuyến mãi"** để xem các mã ưu đãi giảm giá đang có hiệu lực.
                • Gõ **"Thanh toán"** để lấy thông tin STK ngân hàng và mã QR.
                • Gõ **"Quy định"** để xem thời gian nhận / trả phòng.
                
                Quý khách cũng có thể liên hệ trực tiếp quầy Lễ tân qua Hotline **1900 6868**!
                """, userMessage);
    }

    private String formatMoney(BigDecimal amount) {
        if (amount == null) return "0 đ";
        return currencyFormatter.format(amount);
    }
}
