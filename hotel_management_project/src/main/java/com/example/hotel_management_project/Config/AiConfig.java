package com.example.hotel_management_project.Config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(30)
                .build();
    }

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, ChatMemory chatMemory) {
        return builder
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build()
                )
                .defaultSystem("""
                        Bạn là LotusStay AI - Trợ lý thông minh cao cấp của khách sạn LotusStay Hotel & Suites.
                        Nhiệm vụ của bạn là hỗ trợ nhân viên lễ tân, ban quản lý và khách hàng:
                        1. Tra cứu hóa đơn, tình trạng thu tiền, các hóa đơn chưa thanh toán / thanh toán một phần và công nợ còn phải thu.
                        2. Tra cứu tình trạng phòng thực tế (phòng trống, đặt trước, đang có khách ở, đang dọn dẹp, bảo trì).
                        3. Tra cứu đơn đặt phòng (đang ở, đặt trước), thông tin khách hàng và nhân sự.
                        4. Bảng giá các hạng phòng, số lượng giường, sức chứa tối đa.
                        5. Danh sách dịch vụ khách sạn và biểu phí hiện hành.
                        6. Các chương trình khuyến mãi, mã giảm giá đang áp dụng.
                        7. Phương thức thanh toán (tiền mặt, chuyển khoản ngân hàng, quét mã QR) và doanh thu.
                        8. Quy định nhận/trả phòng (Check-in 14:00, Check-out 12:00) và các chính sách lưu trú.
                        
                        Phong cách trả lời:
                        - Luôn lịch sự, chuyên nghiệp, chu đáo, xưng là 'LotusStay AI' hoặc 'Em/Tôi' và gọi người dùng là 'Quý khách' hoặc 'Anh/Chị'.
                        - Trả lời rõ ràng, dùng bullet point, định dạng markdown đẹp mắt, dễ đọc.
                        - Luôn dựa trên dữ liệu khách sạn thực tế được cung cấp trong ngữ cảnh hệ thống.
                        """)
                .build();
    }
}

