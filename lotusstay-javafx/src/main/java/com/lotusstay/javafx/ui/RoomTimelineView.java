package com.lotusstay.javafx.ui;

import com.lotusstay.javafx.model.Booking;
import com.lotusstay.javafx.model.Room;
import com.lotusstay.javafx.model.RoomType;
import com.lotusstay.javafx.net.ApiService;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Lịch đặt phòng trực quan dạng Ma trận Ngày × Phòng (Room Calendar / Timeline).
 * Giúp lễ tân & quản lý nhìn ngay tình trạng từng phòng theo nhiều ngày,
 * nhận biết lịch đặt nối tiếp và tránh đặt trùng ngày.
 */
public class RoomTimelineView {

    private static final double ROOM_COL_WIDTH = 225.0;
    private static final double DAY_COL_WIDTH = 86.0;
    private static final double HEADER_HEIGHT = 54.0;
    private static final double ROW_HEIGHT = 56.0;

    private static final DateTimeFormatter DD_MM = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter DD_MM_YYYY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static BorderPane build() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(22, 24, 20, 24));
        root.setStyle("-fx-background-color: #0A0D14;");

        // ── State ──────────────────────────────────────────────────────────────
        LocalDate[] startDateRef = new LocalDate[] { LocalDate.now() };
        int[] daysCountRef = new int[] { 14 };
        List<Room> allRooms = new ArrayList<>();
        List<Booking> allBookings = new ArrayList<>();

        // ── 1. Header Banner + KPI Summary ─────────────────────────────────────
        Label title = new Label("Lịch đặt phòng (Timeline)");
        title.setStyle("-fx-font-family: 'Montserrat', sans-serif; -fx-font-size: 20px; -fx-font-weight: 800; -fx-text-fill: #FFFFFF;");
        Label subtitle = new Label("Ma trận Ngày × Phòng trực quan — bấm ô trống để đặt phòng hoặc bấm thanh để thao tác");
        subtitle.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 12.5px; -fx-text-fill: #8C9CB2;");
        VBox titleBox = new VBox(3, title, subtitle);
        titleBox.setMinWidth(0);

        Label kpiRoomsLbl = new Label("0 phòng");
        Label kpiStayingLbl = new Label("0 đang ở");
        Label kpiReservedLbl = new Label("0 đặt trước");
        HBox kpiPills = new HBox(8,
                buildMiniPill(kpiRoomsLbl, "#CBD5E1", "rgba(148, 163, 184, 0.14)", "rgba(148, 163, 184, 0.3)"),
                buildMiniPill(kpiStayingLbl, "#C4B5FD", "rgba(139, 92, 246, 0.16)", "rgba(139, 92, 246, 0.4)"),
                buildMiniPill(kpiReservedLbl, "#38BDF8", "rgba(56, 189, 248, 0.16)", "rgba(56, 189, 248, 0.4)"));
        kpiPills.setAlignment(Pos.CENTER);
        kpiPills.setMaxHeight(Region.USE_PREF_SIZE);

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        Button refreshBtn = new Button("🔄 Làm mới");
        refreshBtn.getStyleClass().add("btn-outline");
        refreshBtn.setMinWidth(Region.USE_PREF_SIZE);

        Button addBookingBtn = new Button("+ Đặt phòng mới");
        addBookingBtn.getStyleClass().add("btn-gold");
        addBookingBtn.setMinWidth(Region.USE_PREF_SIZE);

        HBox topHeader = new HBox(10, titleBox, headerSpacer, kpiPills, refreshBtn, addBookingBtn);
        topHeader.setAlignment(Pos.CENTER_LEFT);

        TextField searchField = new TextField();
        searchField.setPromptText("Tìm phòng, tên khách...");
        searchField.setMinWidth(165);
        searchField.setPrefWidth(195);
        searchField.setMaxWidth(230);

        ComboBox<String> typeFilter = new ComboBox<>();
        typeFilter.getItems().add("Tất cả loại phòng");
        typeFilter.setValue("Tất cả loại phòng");
        typeFilter.setMinWidth(175);
        typeFilter.setPrefWidth(185);

        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("Tất cả phòng", "Chỉ phòng có lịch", "Đang lưu trú", "Đã đặt trước", "Còn trống hôm nay");
        statusFilter.setValue("Tất cả phòng");
        statusFilter.setMinWidth(185);
        statusFilter.setPrefWidth(198);

        Separator divider = new Separator(javafx.geometry.Orientation.VERTICAL);
        divider.setPrefHeight(24);

        Button prevBtn = new Button("◀ 7 ngày");
        prevBtn.getStyleClass().add("btn-outline");
        prevBtn.setMinWidth(Region.USE_PREF_SIZE);

        Button todayBtn = new Button("Hôm nay");
        todayBtn.setStyle("-fx-background-color: rgba(245, 158, 11, 0.16); -fx-text-fill: #FBBF24; -fx-border-color: rgba(245, 158, 11, 0.45); -fx-border-radius: 7; -fx-background-radius: 7; -fx-font-weight: 700; -fx-padding: 7 12; -fx-cursor: hand;");
        todayBtn.setMinWidth(Region.USE_PREF_SIZE);

        Button nextBtn = new Button("7 ngày ▶");
        nextBtn.getStyleClass().add("btn-outline");
        nextBtn.setMinWidth(Region.USE_PREF_SIZE);

        DatePicker startPicker = new DatePicker(startDateRef[0]);
        Util.applyVnDateFormat(startPicker);
        startPicker.setMinWidth(140);
        startPicker.setPrefWidth(148);

        ComboBox<String> rangeBox = new ComboBox<>();
        rangeBox.getItems().addAll("7 ngày", "14 ngày", "30 ngày");
        rangeBox.setValue("14 ngày");
        rangeBox.setMinWidth(120);
        rangeBox.setPrefWidth(128);

        FlowPane toolbar = new FlowPane(8, 8);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.getChildren().addAll(searchField, typeFilter, statusFilter, divider, prevBtn, todayBtn, nextBtn, startPicker, rangeBox);
        toolbar.setPadding(new Insets(10, 14, 10, 14));
        toolbar.setStyle("-fx-background-color: #111722; -fx-border-color: #1E2532; -fx-border-radius: 10; -fx-background-radius: 10;");

        // ── 3. Legend Strip ────────────────────────────────────────────────────
        HBox legend = new HBox(18,
                buildLegendDot("#8B5CF6", "Đang lưu trú (14h nhận → 12h trả)"),
                buildLegendDot("#38BDF8", "Đã đặt trước (bấm thanh để Nhận phòng / Sửa / Hủy)"),
                buildLegendDot("#10B981", "Ô trống (+ bấm để đặt phòng)"),
                buildLegendDot("#F59E0B", "Hôm nay / Đang dọn"));
        legend.setAlignment(Pos.CENTER_LEFT);
        legend.setPadding(new Insets(4, 4, 2, 4));

        VBox topSection = new VBox(12, topHeader, toolbar, legend);
        topSection.setPadding(new Insets(0, 0, 14, 0));
        root.setTop(topSection);

        // ── 4. Timeline Matrix Container ───────────────────────────────────────
        StackPane matrixWrapper = new StackPane();
        matrixWrapper.setStyle("-fx-background-color: #111722; -fx-border-color: #1E2532; -fx-border-radius: 12; -fx-background-radius: 12;");
        root.setCenter(matrixWrapper);

        Runnable[] renderGridRef = new Runnable[1];
        Runnable[] loadDataRef = new Runnable[1];

        loadDataRef[0] = () -> {
            Util.runAsync(() -> {
                CompletableFuture<List<Room>> fRooms = CompletableFuture.supplyAsync(ApiService::rooms);
                CompletableFuture<List<Booking>> fBookings = CompletableFuture.supplyAsync(ApiService::bookings);
                CompletableFuture<List<RoomType>> fTypes = CompletableFuture.supplyAsync(ApiService::roomTypes);
                CompletableFuture.allOf(fRooms, fBookings, fTypes).join();
                return new Object[] { fRooms.join(), fBookings.join(), fTypes.join() };
            }, data -> {
                @SuppressWarnings("unchecked")
                List<Room> rooms = (List<Room>) data[0];
                @SuppressWarnings("unchecked")
                List<Booking> bookings = (List<Booking>) data[1];
                @SuppressWarnings("unchecked")
                List<RoomType> types = (List<RoomType>) data[2];

                allRooms.clear();
                allRooms.addAll(rooms.stream()
                        .sorted(Comparator.comparing(r -> r.number != null ? r.number : ""))
                        .toList());

                allBookings.clear();
                allBookings.addAll(bookings.stream()
                        .filter(b -> isActiveBookingStatus(b.status))
                        .toList());

                String selectedType = typeFilter.getValue();
                typeFilter.getItems().setAll("Tất cả loại phòng");
                for (RoomType rt : types) {
                    if (rt.name != null && !rt.name.isBlank() && !typeFilter.getItems().contains(rt.name)) {
                        typeFilter.getItems().add(rt.name);
                    }
                }
                typeFilter.setValue(typeFilter.getItems().contains(selectedType) ? selectedType : "Tất cả loại phòng");

                renderGridRef[0].run();
            });
        };

        renderGridRef[0] = () -> {
            LocalDate start = startDateRef[0];
            int days = daysCountRef[0];
            LocalDate endExclusive = start.plusDays(days);
            LocalDate today = LocalDate.now();

            String kw = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
            String selType = typeFilter.getValue();
            String selFilter = statusFilter.getValue();

            // Group active bookings by roomId
            Map<Long, List<Booking>> bookingsByRoom = new HashMap<>();
            for (Booking b : allBookings) {
                if (b.room != null && b.room.id != null) {
                    bookingsByRoom.computeIfAbsent(b.room.id, k -> new ArrayList<>()).add(b);
                }
            }

            List<Room> filteredRooms = allRooms.stream().filter(r -> {
                if (selType != null && !"Tất cả loại phòng".equals(selType)) {
                    String rtName = r.roomType != null ? r.roomType.name : "";
                    if (!selType.equalsIgnoreCase(rtName)) {
                        return false;
                    }
                }

                List<Booking> rBookings = bookingsByRoom.getOrDefault(r.id, Collections.emptyList());
                List<Booking> visibleBookings = rBookings.stream()
                        .filter(b -> intersectsWindow(b, start, endExclusive))
                        .toList();

                if ("Chỉ phòng có lịch".equals(selFilter) && visibleBookings.isEmpty()) {
                    return false;
                }
                if ("Đang lưu trú".equals(selFilter)
                        && visibleBookings.stream().noneMatch(b -> isStayingStatus(b.status))) {
                    return false;
                }
                if ("Đã đặt trước".equals(selFilter)
                        && visibleBookings.stream().noneMatch(b -> isReservedStatus(b.status))) {
                    return false;
                }
                if ("Còn trống hôm nay".equals(selFilter) && !"TRONG".equalsIgnoreCase(r.status)) {
                    return false;
                }

                if (!kw.isBlank()) {
                    boolean matchRoom = (r.number != null && r.number.toLowerCase().contains(kw))
                            || (r.code != null && r.code.toLowerCase().contains(kw))
                            || (r.roomType != null && r.roomType.name != null && r.roomType.name.toLowerCase().contains(kw));
                    boolean matchGuest = visibleBookings.stream().anyMatch(b ->
                            (b.customer != null && b.customer.fullName != null && b.customer.fullName.toLowerCase().contains(kw))
                            || (b.customer != null && b.customer.phone != null && b.customer.phone.toLowerCase().contains(kw))
                            || (b.id != null && String.valueOf(b.id).equals(kw)));
                    return matchRoom || matchGuest;
                }
                return true;
            }).toList();

            // Update KPI counts
            int stayingCount = 0;
            int reservedCount = 0;
            for (Room r : filteredRooms) {
                for (Booking b : bookingsByRoom.getOrDefault(r.id, Collections.emptyList())) {
                    if (intersectsWindow(b, start, endExclusive)) {
                        if (isStayingStatus(b.status)) stayingCount++;
                        else if (isReservedStatus(b.status)) reservedCount++;
                    }
                }
            }
            kpiRoomsLbl.setText(filteredRooms.size() + " phòng");
            kpiStayingLbl.setText(stayingCount + " đang ở");
            kpiReservedLbl.setText(reservedCount + " đặt trước");

            if (filteredRooms.isEmpty()) {
                Label empty = new Label("Không có phòng hoặc lịch đặt nào phù hợp bộ lọc hiện tại.");
                empty.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 14px; -fx-text-fill: #94A3B8; -fx-padding: 40;");
                matrixWrapper.getChildren().setAll(empty);
                return;
            }

            // ── Build Synchronized Left Column (Rooms) + Right Grid (Days) ───
            VBox leftColumn = new VBox();
            leftColumn.setMinWidth(ROOM_COL_WIDTH);
            leftColumn.setPrefWidth(ROOM_COL_WIDTH);
            leftColumn.setMaxWidth(ROOM_COL_WIDTH);
            leftColumn.setStyle("-fx-background-color: #0E131D; -fx-border-color: transparent #1E2532 transparent transparent; -fx-border-width: 0 1.5 0 0;");

            // Left Header
            StackPane leftHeader = new StackPane();
            leftHeader.setMinHeight(HEADER_HEIGHT);
            leftHeader.setPrefHeight(HEADER_HEIGHT);
            leftHeader.setMaxHeight(HEADER_HEIGHT);
            leftHeader.setAlignment(Pos.CENTER_LEFT);
            leftHeader.setPadding(new Insets(0, 14, 0, 16));
            leftHeader.setStyle("-fx-background-color: #0B101A; -fx-border-color: transparent transparent #232D3F transparent; -fx-border-width: 0 0 1.5 0;");
            Label leftHdrLbl = new Label("PHÒNG / TRẠNG THÁI");
            leftHdrLbl.setStyle("-fx-font-family: 'Montserrat', sans-serif; -fx-font-size: 11.5px; -fx-font-weight: 800; -fx-text-fill: #F59E0B;");
            leftHeader.getChildren().add(leftHdrLbl);
            leftColumn.getChildren().add(leftHeader);

            // Right Timeline Canvas
            double gridWidth = days * DAY_COL_WIDTH;
            VBox rightTimeline = new VBox();
            rightTimeline.setMinWidth(gridWidth);
            rightTimeline.setPrefWidth(gridWidth);

            // Day Header Row
            HBox dayHeaderRow = new HBox();
            dayHeaderRow.setMinHeight(HEADER_HEIGHT);
            dayHeaderRow.setPrefHeight(HEADER_HEIGHT);
            dayHeaderRow.setMaxHeight(HEADER_HEIGHT);
            dayHeaderRow.setStyle("-fx-background-color: #0B101A; -fx-border-color: transparent transparent #232D3F transparent; -fx-border-width: 0 0 1.5 0;");

            for (int d = 0; d < days; d++) {
                LocalDate colDate = start.plusDays(d);
                boolean isToday = colDate.equals(today);
                boolean isWeekend = colDate.getDayOfWeek() == DayOfWeek.SATURDAY || colDate.getDayOfWeek() == DayOfWeek.SUNDAY;

                VBox dayCell = new VBox(2);
                dayCell.setAlignment(Pos.CENTER);
                dayCell.setMinWidth(DAY_COL_WIDTH);
                dayCell.setPrefWidth(DAY_COL_WIDTH);
                dayCell.setMaxWidth(DAY_COL_WIDTH);
                dayCell.setStyle(
                        (isToday
                                ? "-fx-background-color: rgba(245, 158, 11, 0.14); -fx-border-color: transparent #F59E0B transparent #F59E0B; -fx-border-width: 0 1.2 0 1.2;"
                                : "-fx-border-color: transparent #1E2532 transparent transparent; -fx-border-width: 0 1 0 0;"));

                Label dowLbl = new Label(isToday ? "HÔM NAY" : vnDayOfWeek(colDate.getDayOfWeek()));
                dowLbl.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 10.5px; -fx-font-weight: 800; -fx-text-fill: "
                        + (isToday ? "#F59E0B" : (isWeekend ? "#38BDF8" : "#64748B")) + ";");

                Label dateLbl = new Label(colDate.format(DD_MM));
                dateLbl.setStyle("-fx-font-family: 'Montserrat', sans-serif; -fx-font-size: 13px; -fx-font-weight: 800; -fx-text-fill: "
                        + (isToday ? "#FFFFFF" : (isWeekend ? "#E2E8F0" : "#CBD5E1")) + ";");

                dayCell.getChildren().addAll(dowLbl, dateLbl);
                dayHeaderRow.getChildren().add(dayCell);
            }
            rightTimeline.getChildren().add(dayHeaderRow);

            // Rows for each room
            for (int rowIdx = 0; rowIdx < filteredRooms.size(); rowIdx++) {
                Room r = filteredRooms.get(rowIdx);
                String rowBg = (rowIdx % 2 == 0) ? "#111722" : "#131A26";

                // ── Left Room Row Cell ──
                HBox roomCell = new HBox(10);
                roomCell.setMinHeight(ROW_HEIGHT);
                roomCell.setPrefHeight(ROW_HEIGHT);
                roomCell.setMaxHeight(ROW_HEIGHT);
                roomCell.setAlignment(Pos.CENTER_LEFT);
                roomCell.setPadding(new Insets(0, 12, 0, 14));
                roomCell.setStyle("-fx-background-color: " + rowBg + "; -fx-border-color: transparent transparent #1E2532 transparent; -fx-border-width: 0 0 1 0;");

                Circle statusDot = new Circle(4.5, Color.web(roomStatusColor(r.status)));
                String roomTitleStr = r.number != null ? (r.number.startsWith("P") ? r.number : "P" + r.number) : "P—";
                String typeStr = (r.roomType != null && r.roomType.name != null) ? r.roomType.name : "Phòng";
                Label rNumLbl = new Label(roomTitleStr);
                rNumLbl.setStyle("-fx-font-family: 'Montserrat', sans-serif; -fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: #FFFFFF;");

                Label rSubLbl = new Label(typeStr + " · T" + (r.floor != null ? r.floor : 1));
                rSubLbl.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 11px; -fx-text-fill: #8C9CB2;");
                VBox rMeta = new VBox(1, rNumLbl, rSubLbl);

                Region rSpacer = new Region();
                HBox.setHgrow(rSpacer, Priority.ALWAYS);

                Label rBadge = new Label(r.statusLabel());
                rBadge.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 10px; -fx-font-weight: 800; -fx-padding: 2 7; -fx-background-radius: 6; "
                        + roomBadgeStyle(r.status));
                rBadge.setMinWidth(Region.USE_PREF_SIZE);

                roomCell.getChildren().addAll(statusDot, rMeta, rSpacer, rBadge);
                leftColumn.getChildren().add(roomCell);

                // ── Right Day Grid + Booking Bars ──
                StackPane rowTrack = new StackPane();
                rowTrack.setMinHeight(ROW_HEIGHT);
                rowTrack.setPrefHeight(ROW_HEIGHT);
                rowTrack.setMaxHeight(ROW_HEIGHT);
                rowTrack.setMinWidth(gridWidth);
                rowTrack.setPrefWidth(gridWidth);
                rowTrack.setAlignment(Pos.CENTER_LEFT);
                rowTrack.setStyle("-fx-background-color: " + rowBg + "; -fx-border-color: transparent transparent #1E2532 transparent; -fx-border-width: 0 0 1 0;");

                // Background Day Cells
                HBox bgCells = new HBox();
                bgCells.setMinHeight(ROW_HEIGHT);
                bgCells.setPrefHeight(ROW_HEIGHT);
                for (int d = 0; d < days; d++) {
                    LocalDate cellDate = start.plusDays(d);
                    boolean isToday = cellDate.equals(today);
                    boolean isWeekend = cellDate.getDayOfWeek() == DayOfWeek.SATURDAY || cellDate.getDayOfWeek() == DayOfWeek.SUNDAY;

                    StackPane cell = new StackPane();
                    cell.setMinWidth(DAY_COL_WIDTH);
                    cell.setPrefWidth(DAY_COL_WIDTH);
                    cell.setMaxWidth(DAY_COL_WIDTH);
                    cell.setMinHeight(ROW_HEIGHT - 1);
                    cell.setPrefHeight(ROW_HEIGHT - 1);

                    String baseCellStyle = isToday
                            ? "-fx-background-color: rgba(245, 158, 11, 0.05); -fx-border-color: transparent rgba(245, 158, 11, 0.35) transparent rgba(245, 158, 11, 0.35); -fx-border-width: 0 1 0 1;"
                            : (isWeekend
                                    ? "-fx-background-color: rgba(255, 255, 255, 0.015); -fx-border-color: transparent #1E2532 transparent transparent; -fx-border-width: 0 1 0 0;"
                                    : "-fx-background-color: transparent; -fx-border-color: transparent #1E2532 transparent transparent; -fx-border-width: 0 1 0 0;");
                    cell.setStyle(baseCellStyle + " -fx-cursor: hand;");

                    Label hoverPlus = new Label("+ Đặt");
                    hoverPlus.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #34D399;");
                    hoverPlus.setVisible(false);
                    cell.getChildren().add(hoverPlus);

                    boolean canBookCell = !cellDate.isBefore(today)
                            && !"BAO_TRI".equalsIgnoreCase(r.status)
                            && !"DANG_BAO_TRI".equalsIgnoreCase(r.status);
                    cell.setOnMouseEntered(ev -> {
                        if (canBookCell) {
                            cell.setStyle("-fx-background-color: rgba(16, 185, 129, 0.12); -fx-border-color: #10B981; -fx-border-width: 1; -fx-cursor: hand;");
                            hoverPlus.setVisible(true);
                        }
                    });
                    cell.setOnMouseExited(ev -> {
                        cell.setStyle(baseCellStyle + " -fx-cursor: hand;");
                        hoverPlus.setVisible(false);
                    });
                    cell.setOnMouseClicked(ev -> handleEmptyCellClick(r, cellDate, today, loadDataRef[0]));
                    bgCells.getChildren().add(cell);
                }
                rowTrack.getChildren().add(bgCells);

                // Overlay Booking Bars (sorted chronologically)
                List<Booking> rBookings = new ArrayList<>(bookingsByRoom.getOrDefault(r.id, Collections.emptyList()));
                rBookings.sort(Comparator.comparing(b -> {
                    LocalDate[] rng = resolveBookingSpan(b);
                    return rng != null ? rng[0] : LocalDate.MAX;
                }));

                for (Booking b : rBookings) {
                    LocalDate[] span = resolveBookingSpan(b);
                    if (span == null) continue;
                    LocalDate bStart = span[0];
                    LocalDate bEnd = span[1]; // ngày trả phòng (inclusive half-day khi > bStart)

                    double rawStartX;
                    double rawEndX;
                    if (bEnd.isAfter(bStart)) {
                        // Chuẩn PMS (KiotViet / ezCloud): nhận phòng từ 14:00 (nửa sau ngày nhận)
                        // và trả phòng lúc 12:00 trưa (nửa trước ngày trả), đặt nối tiếp chạm nhau giữa ngày không chồng đè.
                        rawStartX = (ChronoUnit.DAYS.between(start, bStart) + 0.5) * DAY_COL_WIDTH;
                        rawEndX = (ChronoUnit.DAYS.between(start, bEnd) + 0.5) * DAY_COL_WIDTH;
                    } else {
                        // Nghỉ trong ngày
                        rawStartX = (ChronoUnit.DAYS.between(start, bStart) + 0.12) * DAY_COL_WIDTH;
                        rawEndX = (ChronoUnit.DAYS.between(start, bStart) + 0.88) * DAY_COL_WIDTH;
                    }

                    double maxGridX = days * DAY_COL_WIDTH;
                    double visStartX = Math.max(0.0, rawStartX);
                    double visEndX = Math.min(maxGridX, rawEndX);
                    if (visEndX <= visStartX) {
                        continue;
                    }

                    double offsetX = visStartX + 2.0;
                    double barWidth = Math.max(24.0, (visEndX - visStartX) - 4.0);

                    boolean clippedLeft = rawStartX < 0.0;
                    boolean clippedRight = rawEndX > maxGridX;

                    Node bar = buildBookingBar(b, r, barWidth, clippedLeft, clippedRight, loadDataRef[0]);
                    StackPane.setAlignment(bar, Pos.CENTER_LEFT);
                    StackPane.setMargin(bar, new Insets(7, 0, 7, offsetX));
                    rowTrack.getChildren().add(bar);
                }

                rightTimeline.getChildren().add(rowTrack);
            }

            ScrollPane rightHScroll = new ScrollPane(rightTimeline);
            rightHScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            rightHScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            rightHScroll.setFitToHeight(true);
            rightHScroll.setFitToWidth(false);
            rightHScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent;");
            HBox.setHgrow(rightHScroll, Priority.ALWAYS);

            HBox splitMatrix = new HBox(leftColumn, rightHScroll);
            splitMatrix.setStyle("-fx-background-color: #111722;");

            ScrollPane verticalScroll = new ScrollPane(splitMatrix);
            verticalScroll.setFitToWidth(true);
            verticalScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            verticalScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            verticalScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent;");

            matrixWrapper.getChildren().setAll(verticalScroll);
        };

        // ── Wire Control Actions ───────────────────────────────────────────────
        prevBtn.setOnAction(e -> {
            startDateRef[0] = startDateRef[0].minusDays(7);
            startPicker.setValue(startDateRef[0]);
            renderGridRef[0].run();
        });
        todayBtn.setOnAction(e -> {
            startDateRef[0] = LocalDate.now();
            startPicker.setValue(startDateRef[0]);
            renderGridRef[0].run();
        });
        nextBtn.setOnAction(e -> {
            startDateRef[0] = startDateRef[0].plusDays(7);
            startPicker.setValue(startDateRef[0]);
            renderGridRef[0].run();
        });
        startPicker.setOnAction(e -> {
            if (startPicker.getValue() != null) {
                startDateRef[0] = startPicker.getValue();
                renderGridRef[0].run();
            }
        });
        rangeBox.setOnAction(e -> {
            String v = rangeBox.getValue();
            daysCountRef[0] = switch (v == null ? "14 ngày" : v) {
                case "7 ngày" -> 7;
                case "30 ngày" -> 30;
                default -> 14;
            };
            renderGridRef[0].run();
        });
        searchField.textProperty().addListener((obs, o, n) -> renderGridRef[0].run());
        typeFilter.setOnAction(e -> renderGridRef[0].run());
        statusFilter.setOnAction(e -> renderGridRef[0].run());
        refreshBtn.setOnAction(e -> loadDataRef[0].run());
        addBookingBtn.setOnAction(e -> BookingsView.openAddDialog(null, startDateRef[0], loadDataRef[0]));

        loadDataRef[0].run();
        return root;
    }

    private static Node buildBookingBar(Booking b, Room r, double barWidth, boolean clippedLeft,
            boolean clippedRight, Runnable reload) {
        boolean staying = isStayingStatus(b.status);
        String bgGradient = staying
                ? "linear-gradient(to right, rgba(139, 92, 246, 0.34), rgba(109, 40, 217, 0.28))"
                : "linear-gradient(to right, rgba(56, 189, 248, 0.30), rgba(2, 132, 199, 0.24))";
        String borderColor = staying ? "#8B5CF6" : "#38BDF8";
        String hoverBg = staying
                ? "linear-gradient(to right, rgba(139, 92, 246, 0.50), rgba(109, 40, 217, 0.42))"
                : "linear-gradient(to right, rgba(56, 189, 248, 0.46), rgba(2, 132, 199, 0.38))";

        String custName = (b.customer != null && b.customer.fullName != null && !b.customer.fullName.isBlank())
                ? b.customer.fullName
                : "Khách vãng lai";
        String prefix = clippedLeft ? "◀ " : "";
        String suffix = clippedRight ? " ▶" : "";

        Label nameLbl = new Label(prefix + custName + suffix);
        nameLbl.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 12px; -fx-font-weight: 800; -fx-text-fill: #FFFFFF;");
        nameLbl.setMinWidth(0);

        LocalDate[] span = resolveBookingSpan(b);
        String rangeText = "";
        if (span != null) {
            LocalDate pIn = parseVnOrIsoDate(b.checkIn);
            LocalDate pOut = parseVnOrIsoDate(b.checkOutPlanned);
            String sStr = pIn != null ? pIn.format(DD_MM) : span[0].format(DD_MM);
            String eStr = pOut != null ? pOut.format(DD_MM) : span[1].format(DD_MM);
            rangeText = (staying ? "Đang ở · " : "Đặt trước · ") + sStr + "→" + eStr;
        }
        Label subLbl = new Label(rangeText);
        subLbl.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 10.5px; -fx-font-weight: 600; -fx-text-fill: "
                + (staying ? "#DDD6FE" : "#BAE6FD") + ";");
        subLbl.setMinWidth(0);

        VBox bar = new VBox(1, nameLbl, subLbl);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(4, 9, 4, 9));
        bar.setMinWidth(barWidth);
        bar.setPrefWidth(barWidth);
        bar.setMaxWidth(barWidth);
        bar.setMinHeight(40);
        bar.setPrefHeight(40);
        bar.setMaxHeight(40);

        String normalStyle = "-fx-background-color: " + bgGradient + "; -fx-border-color: " + borderColor
                + "; -fx-border-width: 1.3; -fx-border-radius: 7; -fx-background-radius: 7; -fx-cursor: hand;";
        String hoverStyle = "-fx-background-color: " + hoverBg + "; -fx-border-color: #F59E0B; -fx-border-width: 1.5; -fx-border-radius: 7; -fx-background-radius: 7; -fx-cursor: hand;";
        bar.setStyle(normalStyle);

        bar.setOnMouseEntered(e -> bar.setStyle(hoverStyle));
        bar.setOnMouseExited(e -> bar.setStyle(normalStyle));

        String phoneStr = (b.customer != null && b.customer.phone != null && !b.customer.phone.isBlank())
                ? " (" + b.customer.phone + ")" : "";
        Tooltip tip = new Tooltip(
                "Đơn #" + b.id + " — " + b.statusLabel() + "\n"
                        + "Khách: " + custName + phoneStr + "\n"
                        + "Phòng: " + (r.number != null ? r.number : "—") + "\n"
                        + "Nhận dự kiến: " + (b.checkIn != null ? b.checkIn : "—") + "\n"
                        + "Trả dự kiến: " + (b.checkOutPlanned != null ? b.checkOutPlanned : "—")
                        + (b.actualCheckIn != null && !b.actualCheckIn.isBlank() ? "\nNhận thực tế: " + b.actualCheckIn : "")
                        + (b.actualCheckOut != null && !b.actualCheckOut.isBlank() ? "\nTrả thực tế: " + b.actualCheckOut : "")
                        + "\n\n(Bấm để thao tác nhanh)");
        Tooltip.install(bar, tip);

        bar.setOnMouseClicked(e -> openBookingActionDialog(b, r, reload));
        return bar;
    }

    private static void handleEmptyCellClick(Room r, LocalDate cellDate, LocalDate today, Runnable reload) {
        String st = r.status != null ? r.status.toUpperCase() : "TRONG";
        if ("BAO_TRI".equals(st) || "DANG_BAO_TRI".equals(st)) {
            Util.error("Phòng " + r.number + " hiện đang bảo trì, không thể đặt lịch mới.");
            return;
        }
        if (cellDate.isBefore(today)) {
            Util.error("Không thể đặt phòng cho ngày trong quá khứ (" + cellDate.format(DD_MM_YYYY) + ").");
            return;
        }
        if (cellDate.equals(today) && !"TRONG".equals(st)) {
            String msg = switch (st) {
                case "DANG_O" -> "Phòng " + r.number + " hôm nay đang có khách lưu trú, hãy chọn từ ngày trả phòng trở đi.";
                case "DAT_TRUOC" -> "Phòng " + r.number + " hôm nay đã có đơn Đặt trước, hãy chọn ngày khác không trùng.";
                case "DANG_DON" -> "Phòng " + r.number + " đang dọn dẹp, vui lòng xác nhận dọn xong hoặc chọn ngày tương lai.";
                default -> "Phòng " + r.number + " hôm nay chưa sẵn sàng.";
            };
            Util.error(msg);
            return;
        }
        BookingsView.openAddDialog(r, cellDate, reload);
    }

    private static void openBookingActionDialog(Booking b, Room r, Runnable reload) {
        Dialog<Void> dialog = new Dialog<>();
        String rNum = r.number != null ? r.number : (b.room != null ? b.room.number : "");
        String cust = (b.customer != null && b.customer.fullName != null) ? b.customer.fullName : "Khách vãng lai";
        dialog.setTitle("Chi tiết lịch đặt #" + b.id + " — Phòng " + rNum);
        dialog.setHeaderText(cust + " · " + b.statusLabel());
        dialog.getDialogPane().getStylesheets().add(
                RoomTimelineView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());

        String phone = (b.customer != null && b.customer.phone != null && !b.customer.phone.isBlank())
                ? b.customer.phone : "Chưa có SĐT";

        Label details = new Label(
                "• Mã đơn: #" + b.id + " (" + (b.code != null ? b.code : "DP") + ")\n"
                        + "• Khách hàng: " + cust + " — " + phone + "\n"
                        + "• Phòng: Phòng " + rNum + (r.roomType != null ? " (" + r.roomType.name + ")" : "") + "\n"
                        + "• Ngày nhận dự kiến: " + (b.checkIn != null ? b.checkIn : "—") + "\n"
                        + "• Ngày trả dự kiến: " + (b.checkOutPlanned != null ? b.checkOutPlanned : "—") + "\n"
                        + "• Nhận thực tế: " + (b.actualCheckIn != null ? b.actualCheckIn : "Chưa nhận") + "\n"
                        + "• Trả thực tế: " + (b.actualCheckOut != null ? b.actualCheckOut : "Chưa trả") + "\n"
                        + "• Số khách: " + (b.numberOfGuests != null ? b.numberOfGuests : 1) + " người"
                        + (b.notes != null && !b.notes.isBlank() ? "\n• Ghi chú: " + b.notes : ""));
        details.setWrapText(true);
        details.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 13px; -fx-text-fill: #E2E8F0; -fx-line-spacing: 4; -fx-background-color: #141A24; -fx-padding: 14; -fx-background-radius: 8; -fx-border-color: #232D3F; -fx-border-radius: 8;");

        VBox box = new VBox(12, details);
        box.setPadding(new Insets(18));
        box.setPrefWidth(480);
        dialog.getDialogPane().setContent(box);

        boolean staying = isStayingStatus(b.status);
        ButtonType closeType = new ButtonType("Đóng", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType editType = new ButtonType("Sửa đơn", ButtonBar.ButtonData.OTHER);

        if (staying) {
            ButtonType checkOutType = new ButtonType("Trả phòng", ButtonBar.ButtonData.OK_DONE);
            ButtonType svcType = new ButtonType("+ Dịch vụ", ButtonBar.ButtonData.LEFT);
            dialog.getDialogPane().getButtonTypes().addAll(checkOutType, svcType, editType, closeType);

            dialog.setResultConverter(bt -> {
                if (bt == checkOutType) {
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Xác nhận trả phòng");
                    confirm.setHeaderText("Xác nhận trả phòng " + rNum + "?");
                    confirm.setContentText("Trạng thái phòng sẽ được chuyển sang 'Đang dọn'.");
                    Util.applyTheme(confirm);
                    confirm.showAndWait().filter(c -> c == ButtonType.OK).ifPresent(c ->
                            Util.runAsync(() -> ApiService.checkOutBooking(b.id), res -> reload.run()));
                } else if (bt == svcType) {
                    Platform.runLater(() -> BookingServiceDetailsView.openAddDialog(b.id, reload));
                } else if (bt == editType) {
                    Platform.runLater(() -> BookingsView.openEditDialog(b, reload));
                }
                return null;
            });
        } else {
            ButtonType checkInType = new ButtonType("Nhận phòng", ButtonBar.ButtonData.OK_DONE);
            ButtonType cancelType = new ButtonType("Hủy đặt phòng", ButtonBar.ButtonData.LEFT);
            dialog.getDialogPane().getButtonTypes().addAll(checkInType, editType, cancelType, closeType);

            dialog.setResultConverter(bt -> {
                if (bt == checkInType) {
                    Platform.runLater(() -> {
                        if (b.room != null && b.room.status == null) {
                            b.room.status = r.status;
                        }
                        BookingsView.openCheckInDialog(b, reload);
                    });
                } else if (bt == editType) {
                    Platform.runLater(() -> BookingsView.openEditDialog(b, reload));
                } else if (bt == cancelType) {
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Xác nhận hủy đặt phòng");
                    confirm.setHeaderText("Hủy đơn đặt phòng #" + b.id + " (Phòng " + rNum + ")?");
                    confirm.setContentText("Bạn có chắc chắn muốn hủy đặt phòng này không?");
                    Util.applyTheme(confirm);
                    confirm.showAndWait().filter(c -> c == ButtonType.OK).ifPresent(c ->
                            Util.runAsync(() -> ApiService.cancelBooking(b.id), res -> reload.run()));
                }
                return null;
            });
        }
        dialog.showAndWait();
    }

    /**
     * Tính khoảng [startDate, checkOutDate] để vẽ thanh đặt phòng theo chuẩn half-day (14:00 nhận -> 12:00 trả).
     */
    private static LocalDate[] resolveBookingSpan(Booking b) {
        if (b == null) return null;
        LocalDate plannedIn = parseVnOrIsoDate(b.checkIn);
        LocalDate actualIn = parseVnOrIsoDate(b.actualCheckIn);
        LocalDate plannedOut = parseVnOrIsoDate(b.checkOutPlanned);

        LocalDate start = plannedIn;
        if (isStayingStatus(b.status) && actualIn != null) {
            start = (plannedIn == null || actualIn.isBefore(plannedIn)) ? actualIn : plannedIn;
        }
        if (start == null) return null;

        LocalDate end = (plannedOut != null && !plannedOut.isBefore(start)) ? plannedOut : start;
        return new LocalDate[] { start, end };
    }

    private static boolean intersectsWindow(Booking b, LocalDate windowStart, LocalDate windowEndExclusive) {
        LocalDate[] span = resolveBookingSpan(b);
        if (span == null) return false;
        // Thanh kết thúc lúc 12:00 ngày trả (nửa đầu ngày trả) nên vẫn giao với cửa sổ nếu span[1] >= windowStart
        return !span[1].isBefore(windowStart) && span[0].isBefore(windowEndExclusive);
    }

    private static LocalDate parseVnOrIsoDate(String raw) {
        if (raw == null || raw.isBlank() || "—".equals(raw)) return null;
        String s = raw.trim();
        // Dạng "HH:mm dd/MM/yyyy" hoặc "HH:mm:ss dd/MM/yyyy"
        if (s.contains(" ")) {
            String[] parts = s.split("\\s+");
            for (String p : parts) {
                LocalDate parsed = parseVnOrIsoDate(p);
                if (parsed != null) return parsed;
            }
        }
        try {
            if (s.contains("/")) {
                return LocalDate.parse(s, DD_MM_YYYY);
            }
            if (s.length() >= 10 && s.charAt(4) == '-') {
                return LocalDate.parse(s.substring(0, 10));
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static boolean isActiveBookingStatus(String status) {
        return isStayingStatus(status) || isReservedStatus(status);
    }

    private static boolean isStayingStatus(String status) {
        if (status == null) return false;
        String s = status.toUpperCase();
        return "DANG_O".equals(s) || "DANG_SU_DUNG".equals(s);
    }

    private static boolean isReservedStatus(String status) {
        if (status == null) return false;
        String s = status.toUpperCase();
        return "DAT_TRUOC".equals(s) || "CHO_XAC_NHAN".equals(s) || "DA_XAC_NHAN".equals(s);
    }

    private static String vnDayOfWeek(DayOfWeek dow) {
        return switch (dow) {
            case MONDAY -> "T2";
            case TUESDAY -> "T3";
            case WEDNESDAY -> "T4";
            case THURSDAY -> "T5";
            case FRIDAY -> "T6";
            case SATURDAY -> "T7";
            case SUNDAY -> "CN";
        };
    }

    private static String roomStatusColor(String status) {
        if (status == null) return "#10B981";
        return switch (status.toUpperCase()) {
            case "DAT_TRUOC" -> "#38BDF8";
            case "DANG_O" -> "#8B5CF6";
            case "DANG_DON" -> "#F59E0B";
            case "BAO_TRI", "DANG_BAO_TRI" -> "#EF4444";
            default -> "#10B981";
        };
    }

    private static String roomBadgeStyle(String status) {
        if (status == null) status = "TRONG";
        return switch (status.toUpperCase()) {
            case "DAT_TRUOC" -> "-fx-background-color: rgba(56, 189, 248, 0.16); -fx-text-fill: #38BDF8;";
            case "DANG_O" -> "-fx-background-color: rgba(139, 92, 246, 0.16); -fx-text-fill: #C4B5FD;";
            case "DANG_DON" -> "-fx-background-color: rgba(245, 158, 11, 0.16); -fx-text-fill: #FBBF24;";
            case "BAO_TRI", "DANG_BAO_TRI" -> "-fx-background-color: rgba(239, 68, 68, 0.16); -fx-text-fill: #F87171;";
            default -> "-fx-background-color: rgba(16, 185, 129, 0.16); -fx-text-fill: #34D399;";
        };
    }

    private static HBox buildMiniPill(Label lbl, String textColor, String bg, String border) {
        lbl.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 11.5px; -fx-font-weight: 800; -fx-text-fill: " + textColor + ";");
        lbl.setMinWidth(Region.USE_PREF_SIZE);
        HBox pill = new HBox(lbl);
        pill.setAlignment(Pos.CENTER);
        pill.setPadding(new Insets(5, 11, 5, 11));
        pill.setStyle("-fx-background-color: " + bg + "; -fx-border-color: " + border + "; -fx-border-width: 1; -fx-border-radius: 14; -fx-background-radius: 14;");
        pill.setMinWidth(Region.USE_PREF_SIZE);
        pill.setMaxHeight(Region.USE_PREF_SIZE);
        return pill;
    }

    private static HBox buildLegendDot(String hex, String text) {
        Circle dot = new Circle(4.5, Color.web(hex));
        Label lbl = new Label(text);
        lbl.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #CBD5E1;");
        HBox item = new HBox(7, dot, lbl);
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }
}

