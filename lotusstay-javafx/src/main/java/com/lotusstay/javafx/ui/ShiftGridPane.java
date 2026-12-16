package com.lotusstay.javafx.ui;

import com.lotusstay.javafx.model.ShiftAssignment;
import com.lotusstay.javafx.model.Staff;
import com.lotusstay.javafx.model.WorkShift;
import com.lotusstay.javafx.net.ApiService;
import com.lotusstay.javafx.net.PageResponse;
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
import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Lưới phân ca trực quan dạng Ma trận Nhân viên × Ngày (tham khảo RoomTimelineView).
 * Giúp quản lý quan sát lịch trực theo tuần/14 ngày, phát hiện ngày/nhân sự trống ca
 * và bấm trực tiếp vào ô để Phân ca mới, Sửa hoặc Xóa phân ca.
 */
public class ShiftGridPane {

    private static final double STAFF_COL_WIDTH = 225.0;
    private static final double HEADER_HEIGHT = 56.0;
    private static final DateTimeFormatter DD_MM = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter DD_MM_YYYY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static final class GridHandle {
        public final VBox node;
        public final Runnable reload;

        public GridHandle(VBox node, Runnable reload) {
            this.node = node;
            this.reload = reload;
        }
    }

    public static GridHandle build(Runnable onExternalChange) {
        VBox container = new VBox(12);
        VBox.setVgrow(container, Priority.ALWAYS);

        LocalDate today = LocalDate.now();
        LocalDate[] startDateRef = new LocalDate[]{today.with(DayOfWeek.MONDAY)};
        int[] daysCountRef = new int[]{7};

        List<Staff> allStaff = new ArrayList<>();
        List<ShiftAssignment> allAssignments = new ArrayList<>();

        // ── Toolbar lọc & điều hướng tuần (tham khảo RoomTimelineView) ──────
        TextField searchField = new TextField();
        searchField.setPromptText("Tìm tên, @username...");
        searchField.setMinWidth(170);
        searchField.setPrefWidth(200);

        ComboBox<ShiftAssignmentView.ShiftFilterOption> shiftFilter = new ComboBox<>();
        ShiftAssignmentView.ShiftFilterOption allShiftsOpt = new ShiftAssignmentView.ShiftFilterOption(null, "Tất cả ca làm");
        shiftFilter.getItems().add(allShiftsOpt);
        shiftFilter.setValue(allShiftsOpt);
        shiftFilter.setMinWidth(165);
        shiftFilter.setPrefWidth(180);

        ComboBox<String> rosterFilter = new ComboBox<>();
        rosterFilter.getItems().addAll("Tất cả nhân viên", "Chỉ NV có lịch", "Chưa có ca kỳ này");
        rosterFilter.setValue("Tất cả nhân viên");
        rosterFilter.setMinWidth(165);
        rosterFilter.setPrefWidth(175);

        Separator divider = new Separator(javafx.geometry.Orientation.VERTICAL);
        divider.setPrefHeight(24);

        Button prevBtn = new Button("◀ 7 ngày");
        prevBtn.getStyleClass().add("btn-outline");
        prevBtn.setMinWidth(Region.USE_PREF_SIZE);

        Button thisWeekBtn = new Button("Tuần này");
        thisWeekBtn.setStyle("-fx-background-color: rgba(245, 158, 11, 0.16); -fx-text-fill: #FBBF24; "
                + "-fx-border-color: rgba(245, 158, 11, 0.45); -fx-border-radius: 7; -fx-background-radius: 7; "
                + "-fx-font-weight: 700; -fx-padding: 7 12; -fx-cursor: hand;");
        thisWeekBtn.setMinWidth(Region.USE_PREF_SIZE);

        Button nextBtn = new Button("7 ngày ▶");
        nextBtn.getStyleClass().add("btn-outline");
        nextBtn.setMinWidth(Region.USE_PREF_SIZE);

        DatePicker startPicker = new DatePicker(startDateRef[0]);
        Util.applyVnDateFormat(startPicker);
        startPicker.setMinWidth(140);
        startPicker.setPrefWidth(148);

        ComboBox<String> rangeBox = new ComboBox<>();
        rangeBox.getItems().addAll("7 ngày (1 tuần)", "14 ngày (2 tuần)");
        rangeBox.setValue("7 ngày (1 tuần)");
        rangeBox.setMinWidth(145);
        rangeBox.setPrefWidth(155);

        Button refreshBtn = new Button("🔄 Làm mới");
        refreshBtn.getStyleClass().add("btn-outline");
        refreshBtn.setMinWidth(Region.USE_PREF_SIZE);

        FlowPane toolbar = new FlowPane(8, 8);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.getChildren().addAll(searchField, shiftFilter, rosterFilter, divider,
                prevBtn, thisWeekBtn, nextBtn, startPicker, rangeBox, refreshBtn);
        toolbar.setPadding(new Insets(10, 14, 10, 14));
        toolbar.setStyle("-fx-background-color: #111722; -fx-border-color: #1E2532; -fx-border-radius: 10; -fx-background-radius: 10;");

        // ── Legend + KPI Pills Strip ────────────────────────────────────────
        HBox legendBox = new HBox(16,
                buildLegendDot("#F59E0B", "Ca sáng"),
                buildLegendDot("#38BDF8", "Ca chiều"),
                buildLegendDot("#A78BFA", "Ca đêm"),
                buildLegendDot("#10B981", "✓ Đã chấm công · Bấm ô trống (+ Phân ca)"));
        legendBox.setAlignment(Pos.CENTER_LEFT);

        Label kpiStaffLbl = new Label("0 nhân viên");
        Label kpiShiftsLbl = new Label("0 lượt trực");
        Label kpiAttendedLbl = new Label("0 đã chấm công");
        HBox kpiPills = new HBox(8,
                buildMiniPill(kpiStaffLbl, "#CBD5E1", "rgba(148, 163, 184, 0.14)", "rgba(148, 163, 184, 0.3)"),
                buildMiniPill(kpiShiftsLbl, "#38BDF8", "rgba(56, 189, 248, 0.16)", "rgba(56, 189, 248, 0.4)"),
                buildMiniPill(kpiAttendedLbl, "#34D399", "rgba(16, 185, 129, 0.16)", "rgba(16, 185, 129, 0.4)"));
        kpiPills.setAlignment(Pos.CENTER_RIGHT);

        Region stripSpacer = new Region();
        HBox.setHgrow(stripSpacer, Priority.ALWAYS);

        HBox legendStrip = new HBox(12, legendBox, stripSpacer, kpiPills);
        legendStrip.setAlignment(Pos.CENTER_LEFT);
        legendStrip.setPadding(new Insets(2, 4, 2, 4));

        // ── Matrix Wrapper ──────────────────────────────────────────────────
        StackPane matrixWrapper = new StackPane();
        matrixWrapper.setStyle("-fx-background-color: #111722; -fx-border-color: #1E2532; -fx-border-radius: 12; -fx-background-radius: 12;");
        VBox.setVgrow(matrixWrapper, Priority.ALWAYS);

        container.getChildren().addAll(toolbar, legendStrip, matrixWrapper);

        Runnable[] renderGridRef = new Runnable[1];
        Runnable[] loadDataRef = new Runnable[1];
        Runnable syncReloadAll = () -> {
            if (loadDataRef[0] != null) loadDataRef[0].run();
            if (onExternalChange != null) onExternalChange.run();
        };

        loadDataRef[0] = () -> Util.runAsync(() -> {
            CompletableFuture<List<Staff>> fStaff = CompletableFuture.supplyAsync(ApiService::activeStaff);
            CompletableFuture<PageResponse<ShiftAssignment>> fAssign = CompletableFuture.supplyAsync(
                    () -> ApiService.shiftAssignmentPage(1, 2000, null, null, null, "asc"));
            CompletableFuture<List<WorkShift>> fShifts = CompletableFuture.supplyAsync(ApiService::workShifts);
            CompletableFuture.allOf(fStaff, fAssign, fShifts).join();
            return new Object[]{fStaff.join(), fAssign.join(), fShifts.join()};
        }, res -> {
            @SuppressWarnings("unchecked")
            List<Staff> staffList = (List<Staff>) res[0];
            @SuppressWarnings("unchecked")
            PageResponse<ShiftAssignment> assignPage = (PageResponse<ShiftAssignment>) res[1];
            @SuppressWarnings("unchecked")
            List<WorkShift> shifts = (List<WorkShift>) res[2];

            allAssignments.clear();
            if (assignPage != null && assignPage.getContent() != null) {
                allAssignments.addAll(assignPage.getContent());
            }

            // Gộp activeStaff và nhân viên có trong danh sách phân ca (tránh sót nếu có phân ca cũ)
            Map<Long, Staff> staffMap = new LinkedHashMap<>();
            if (staffList != null) {
                for (Staff s : staffList) {
                    if (s != null && s.id != null) {
                        staffMap.put(s.id, s);
                    }
                }
            }
            for (ShiftAssignment sa : allAssignments) {
                if (sa.staff != null && sa.staff.id != null && !staffMap.containsKey(sa.staff.id)) {
                    staffMap.put(sa.staff.id, sa.staff);
                }
            }
            allStaff.clear();
            allStaff.addAll(staffMap.values().stream()
                    .sorted(Comparator
                            .comparing((Staff s) -> roleSortRank(s))
                            .thenComparing(s -> s.fullName != null ? s.fullName : ""))
                    .toList());

            ShiftAssignmentView.ShiftFilterOption prevSel = shiftFilter.getValue();
            Long prevId = prevSel != null ? prevSel.id : null;
            shiftFilter.getItems().setAll(allShiftsOpt);
            ShiftAssignmentView.ShiftFilterOption restoreSel = allShiftsOpt;
            if (shifts != null) {
                for (WorkShift ws : shifts) {
                    String lbl = ws.shiftName + (ws.startTime != null && ws.endTime != null
                            ? " (" + ws.startTime + "-" + ws.endTime + ")" : "");
                    ShiftAssignmentView.ShiftFilterOption opt = new ShiftAssignmentView.ShiftFilterOption(ws.id, lbl);
                    shiftFilter.getItems().add(opt);
                    if (prevId != null && prevId.equals(ws.id)) {
                        restoreSel = opt;
                    }
                }
            }
            shiftFilter.setValue(restoreSel);

            renderGridRef[0].run();
        });

        renderGridRef[0] = () -> {
            LocalDate start = startDateRef[0];
            int days = daysCountRef[0];
            LocalDate endInclusive = start.plusDays(days - 1L);
            LocalDate nowDate = LocalDate.now();
            double dayColWidth = (days <= 7) ? 126.0 : 120.0;

            String kw = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
            ShiftAssignmentView.ShiftFilterOption selShift = shiftFilter.getValue();
            Long filterShiftId = selShift != null ? selShift.id : null;
            String selRoster = rosterFilter.getValue();

            // Gom phân ca trong khung ngày theo (staffId -> (date -> List<ShiftAssignment>))
            Map<Long, Map<LocalDate, List<ShiftAssignment>>> byStaffDate = new HashMap<>();
            Map<LocalDate, Integer> dayTotals = new HashMap<>();
            int windowTotalShifts = 0;
            int windowAttended = 0;

            for (ShiftAssignment sa : allAssignments) {
                if (sa.staff == null || sa.staff.id == null) continue;
                LocalDate d = Util.parseFlexibleDate(sa.workDate);
                if (d == null || d.isBefore(start) || d.isAfter(endInclusive)) continue;
                if (filterShiftId != null && (sa.workShift == null || !filterShiftId.equals(sa.workShift.id))) {
                    continue;
                }
                byStaffDate
                        .computeIfAbsent(sa.staff.id, k -> new HashMap<>())
                        .computeIfAbsent(d, k -> new ArrayList<>())
                        .add(sa);
            }

            List<Staff> filteredStaff = allStaff.stream().filter(s -> {
                Map<LocalDate, List<ShiftAssignment>> sDays = byStaffDate.getOrDefault(s.id, Collections.emptyMap());
                int sShiftCount = sDays.values().stream().mapToInt(List::size).sum();

                if ("Chỉ NV có lịch".equals(selRoster) && sShiftCount == 0) {
                    return false;
                }
                if ("Chưa có ca kỳ này".equals(selRoster) && sShiftCount > 0) {
                    return false;
                }
                if (!kw.isBlank()) {
                    boolean matchName = s.fullName != null && s.fullName.toLowerCase().contains(kw);
                    boolean matchUser = s.username != null && s.username.toLowerCase().contains(kw);
                    boolean matchRole = s.getRoleDisplay().toLowerCase().contains(kw);
                    return matchName || matchUser || matchRole;
                }
                return true;
            }).toList();

            // Tính KPI trong phạm vi nhân viên đang lọc
            for (Staff s : filteredStaff) {
                Map<LocalDate, List<ShiftAssignment>> sDays = byStaffDate.getOrDefault(s.id, Collections.emptyMap());
                for (Map.Entry<LocalDate, List<ShiftAssignment>> e : sDays.entrySet()) {
                    List<ShiftAssignment> list = e.getValue();
                    list.sort(Comparator.comparing(sa -> sa.workShift != null && sa.workShift.startTime != null
                            ? sa.workShift.startTime : ""));
                    windowTotalShifts += list.size();
                    dayTotals.merge(e.getKey(), list.size(), Integer::sum);
                    for (ShiftAssignment sa : list) {
                        if (sa.attendance != null) windowAttended++;
                    }
                }
            }

            kpiStaffLbl.setText(filteredStaff.size() + " nhân viên");
            kpiShiftsLbl.setText(windowTotalShifts + " lượt trực");
            kpiAttendedLbl.setText(windowAttended + " đã chấm công");

            if (filteredStaff.isEmpty()) {
                Label empty = new Label("Không có nhân viên hoặc phân ca nào phù hợp bộ lọc hiện tại.");
                empty.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 14px; -fx-text-fill: #94A3B8; -fx-padding: 40;");
                matrixWrapper.getChildren().setAll(empty);
                return;
            }

            // ── Sticky Header Row (Pinned at top while body scrolls vertically) ─
            StackPane leftHeader = new StackPane();
            leftHeader.setMinSize(STAFF_COL_WIDTH, HEADER_HEIGHT);
            leftHeader.setPrefSize(STAFF_COL_WIDTH, HEADER_HEIGHT);
            leftHeader.setMaxSize(STAFF_COL_WIDTH, HEADER_HEIGHT);
            leftHeader.setAlignment(Pos.CENTER_LEFT);
            leftHeader.setPadding(new Insets(0, 14, 0, 16));
            leftHeader.setStyle("-fx-background-color: #0B101A; -fx-border-color: transparent #1E2532 transparent transparent; -fx-border-width: 0 1.5 0 0;");
            Label leftHdrLbl = new Label("NHÂN VIÊN / VAI TRÒ");
            leftHdrLbl.setStyle("-fx-font-family: 'Montserrat', sans-serif; -fx-font-size: 11.5px; -fx-font-weight: 800; -fx-text-fill: #F59E0B;");
            leftHeader.getChildren().add(leftHdrLbl);

            double gridWidth = days * dayColWidth;

            // Day Header Row
            HBox dayHeaderRow = new HBox();
            dayHeaderRow.setMinWidth(gridWidth);
            dayHeaderRow.setPrefWidth(gridWidth);
            dayHeaderRow.setMinHeight(HEADER_HEIGHT);
            dayHeaderRow.setPrefHeight(HEADER_HEIGHT);
            dayHeaderRow.setMaxHeight(HEADER_HEIGHT);
            dayHeaderRow.setStyle("-fx-background-color: #0B101A;");

            for (int d = 0; d < days; d++) {
                LocalDate colDate = start.plusDays(d);
                boolean isToday = colDate.equals(nowDate);
                boolean isWeekend = colDate.getDayOfWeek() == DayOfWeek.SATURDAY || colDate.getDayOfWeek() == DayOfWeek.SUNDAY;
                int countOnDay = dayTotals.getOrDefault(colDate, 0);

                VBox dayCell = new VBox(2);
                dayCell.setAlignment(Pos.CENTER);
                dayCell.setMinWidth(dayColWidth);
                dayCell.setPrefWidth(dayColWidth);
                dayCell.setMaxWidth(dayColWidth);
                dayCell.setStyle(isToday
                        ? "-fx-background-color: rgba(245, 158, 11, 0.14); -fx-border-color: transparent #F59E0B transparent #F59E0B; -fx-border-width: 0 1.2 0 1.2;"
                        : "-fx-border-color: transparent #1E2532 transparent transparent; -fx-border-width: 0 1 0 0;");

                Label dowLbl = new Label(isToday ? "HÔM NAY" : vnDayOfWeek(colDate.getDayOfWeek()));
                dowLbl.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 10.5px; -fx-font-weight: 800; -fx-text-fill: "
                        + (isToday ? "#F59E0B" : (isWeekend ? "#38BDF8" : "#64748B")) + ";");

                Label dateLbl = new Label(colDate.format(DD_MM));
                dateLbl.setStyle("-fx-font-family: 'Montserrat', sans-serif; -fx-font-size: 13px; -fx-font-weight: 800; -fx-text-fill: "
                        + (isToday ? "#FFFFFF" : (isWeekend ? "#E2E8F0" : "#CBD5E1")) + ";");

                Label dayCntLbl = new Label(countOnDay + " ca");
                dayCntLbl.setStyle("-fx-font-size: 9.5px; -fx-font-weight: 800; -fx-padding: 1 6; -fx-background-radius: 999; "
                        + (countOnDay > 0
                                ? "-fx-background-color: rgba(56, 189, 248, 0.16); -fx-text-fill: #7DD3FC;"
                                : "-fx-background-color: rgba(239, 68, 68, 0.14); -fx-text-fill: #FCA5A5;"));

                HBox dateSubRow = new HBox(6, dateLbl, dayCntLbl);
                dateSubRow.setAlignment(Pos.CENTER);

                dayCell.getChildren().addAll(dowLbl, dateSubRow);
                dayHeaderRow.getChildren().add(dayCell);
            }

            // ── Left Sticky Staff Body Column + Right Day Body Grid ───────
            VBox leftColumn = new VBox();
            leftColumn.setMinWidth(STAFF_COL_WIDTH);
            leftColumn.setPrefWidth(STAFF_COL_WIDTH);
            leftColumn.setMaxWidth(STAFF_COL_WIDTH);
            leftColumn.setStyle("-fx-background-color: #0E131D; -fx-border-color: transparent #1E2532 transparent transparent; -fx-border-width: 0 1.5 0 0;");

            VBox rightGrid = new VBox();
            rightGrid.setMinWidth(gridWidth);
            rightGrid.setPrefWidth(gridWidth);

            // Rows for each Staff member
            for (int rowIdx = 0; rowIdx < filteredStaff.size(); rowIdx++) {
                Staff s = filteredStaff.get(rowIdx);
                String rowBg = (rowIdx % 2 == 0) ? "#111722" : "#131A26";
                Map<LocalDate, List<ShiftAssignment>> sDays = byStaffDate.getOrDefault(s.id, Collections.emptyMap());

                int maxPerDay = 1;
                int totalForStaff = 0;
                for (int d = 0; d < days; d++) {
                    int n = sDays.getOrDefault(start.plusDays(d), Collections.emptyList()).size();
                    totalForStaff += n;
                    if (n > maxPerDay) maxPerDay = n;
                }
                double rowHeight = Math.max(66.0, 14.0 + maxPerDay * 44.0);

                // ── Left Staff Info Cell ──
                HBox staffCell = new HBox(10);
                staffCell.setMinHeight(rowHeight);
                staffCell.setPrefHeight(rowHeight);
                staffCell.setMaxHeight(rowHeight);
                staffCell.setAlignment(Pos.CENTER_LEFT);
                staffCell.setPadding(new Insets(0, 12, 0, 14));
                staffCell.setStyle("-fx-background-color: " + rowBg + "; -fx-border-color: transparent transparent #1E2532 transparent; -fx-border-width: 0 0 1 0;");

                Circle roleDot = new Circle(4.5, Color.web(roleColor(s)));
                Label sNameLbl = new Label(s.fullName != null && !s.fullName.isBlank() ? s.fullName : "Nhân viên");
                sNameLbl.setStyle("-fx-font-family: 'Montserrat', sans-serif; -fx-font-size: 13px; -fx-font-weight: 800; -fx-text-fill: #FFFFFF;");

                String subMeta = (s.username != null && !s.username.isBlank() ? "@" + s.username + " · " : "") + s.getRoleDisplay();
                Label sSubLbl = new Label(subMeta);
                sSubLbl.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 11px; -fx-text-fill: #8C9CB2;");
                VBox sMeta = new VBox(2, sNameLbl, sSubLbl);
                sMeta.setMinWidth(0);

                Region sSpacer = new Region();
                HBox.setHgrow(sSpacer, Priority.ALWAYS);

                Label countBadge = new Label(totalForStaff + " ca");
                countBadge.setMinWidth(Region.USE_PREF_SIZE);
                countBadge.setStyle("-fx-font-size: 10.5px; -fx-font-weight: 800; -fx-padding: 2 8; -fx-background-radius: 6; "
                        + (totalForStaff > 0
                                ? "-fx-background-color: rgba(16, 185, 129, 0.16); -fx-text-fill: #34D399;"
                                : "-fx-background-color: rgba(100, 116, 139, 0.18); -fx-text-fill: #94A3B8;"));

                staffCell.getChildren().addAll(roleDot, sMeta, sSpacer, countBadge);
                leftColumn.getChildren().add(staffCell);

                // ── Right Day Cells Row ──
                HBox dayCellsRow = new HBox();
                dayCellsRow.setMinHeight(rowHeight);
                dayCellsRow.setPrefHeight(rowHeight);
                dayCellsRow.setMaxHeight(rowHeight);
                dayCellsRow.setStyle("-fx-background-color: " + rowBg + "; -fx-border-color: transparent transparent #1E2532 transparent; -fx-border-width: 0 0 1 0;");

                for (int d = 0; d < days; d++) {
                    LocalDate cellDate = start.plusDays(d);
                    boolean isToday = cellDate.equals(nowDate);
                    boolean isWeekend = cellDate.getDayOfWeek() == DayOfWeek.SATURDAY || cellDate.getDayOfWeek() == DayOfWeek.SUNDAY;

                    List<ShiftAssignment> dayShifts = sDays.getOrDefault(cellDate, Collections.emptyList());

                    StackPane cell = new StackPane();
                    cell.setMinWidth(dayColWidth);
                    cell.setPrefWidth(dayColWidth);
                    cell.setMaxWidth(dayColWidth);
                    cell.setMinHeight(rowHeight - 1);
                    cell.setPrefHeight(rowHeight - 1);
                    cell.setPadding(new Insets(6));

                    String baseCellStyle = isToday
                            ? "-fx-background-color: rgba(245, 158, 11, 0.05); -fx-border-color: transparent rgba(245, 158, 11, 0.35) transparent rgba(245, 158, 11, 0.35); -fx-border-width: 0 1 0 1;"
                            : (isWeekend
                                    ? "-fx-background-color: rgba(255, 255, 255, 0.015); -fx-border-color: transparent #1E2532 transparent transparent; -fx-border-width: 0 1 0 0;"
                                    : "-fx-background-color: transparent; -fx-border-color: transparent #1E2532 transparent transparent; -fx-border-width: 0 1 0 0;");
                    cell.setStyle(baseCellStyle + (dayShifts.isEmpty() ? " -fx-cursor: hand;" : ""));

                    if (dayShifts.isEmpty()) {
                        Label hoverPlus = new Label("+ Phân ca");
                        hoverPlus.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #34D399;");
                        hoverPlus.setVisible(false);
                        cell.getChildren().add(hoverPlus);

                        cell.setOnMouseEntered(ev -> {
                            cell.setStyle("-fx-background-color: rgba(16, 185, 129, 0.12); -fx-border-color: #10B981; -fx-border-width: 1; -fx-cursor: hand;");
                            hoverPlus.setVisible(true);
                        });
                        cell.setOnMouseExited(ev -> {
                            cell.setStyle(baseCellStyle + " -fx-cursor: hand;");
                            hoverPlus.setVisible(false);
                        });
                        cell.setOnMouseClicked(ev ->
                                ShiftAssignmentView.openShiftAssignmentDialog(null, s, cellDate, syncReloadAll));
                    } else {
                        VBox stack = new VBox(5);
                        stack.setAlignment(Pos.CENTER);
                        for (ShiftAssignment sa : dayShifts) {
                            stack.getChildren().add(buildShiftCard(sa, s, cellDate, syncReloadAll));
                        }
                        cell.getChildren().add(stack);
                    }
                    dayCellsRow.getChildren().add(cell);
                }
                rightGrid.getChildren().add(dayCellsRow);
            }

            ScrollPane rightHScroll = new ScrollPane(rightGrid);
            rightHScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            rightHScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            rightHScroll.setFitToHeight(true);
            rightHScroll.setFitToWidth(false);
            rightHScroll.setPadding(Insets.EMPTY);
            rightHScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent;");
            HBox.setHgrow(rightHScroll, Priority.ALWAYS);

            ScrollPane headerHScroll = new ScrollPane(dayHeaderRow);
            headerHScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            headerHScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            headerHScroll.setFitToHeight(true);
            headerHScroll.setFitToWidth(false);
            headerHScroll.setPadding(Insets.EMPTY);
            headerHScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent;");
            headerHScroll.minWidthProperty().bind(rightHScroll.widthProperty());
            headerHScroll.prefWidthProperty().bind(rightHScroll.widthProperty());
            headerHScroll.maxWidthProperty().bind(rightHScroll.widthProperty());
            headerHScroll.hvalueProperty().bindBidirectional(rightHScroll.hvalueProperty());

            HBox stickyHeaderBar = new HBox(leftHeader, headerHScroll);
            stickyHeaderBar.setAlignment(Pos.CENTER_LEFT);
            stickyHeaderBar.setStyle("-fx-background-color: #0B101A; -fx-border-color: transparent transparent #232D3F transparent; -fx-border-width: 0 0 1.5 0;");

            HBox splitMatrix = new HBox(leftColumn, rightHScroll);
            splitMatrix.setStyle("-fx-background-color: #111722;");

            ScrollPane verticalScroll = new ScrollPane(splitMatrix);
            verticalScroll.setFitToWidth(true);
            verticalScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            verticalScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            verticalScroll.setPadding(Insets.EMPTY);
            verticalScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent;");
            VBox.setVgrow(verticalScroll, Priority.ALWAYS);

            VBox pinnedLayout = new VBox(stickyHeaderBar, verticalScroll);
            VBox.setVgrow(pinnedLayout, Priority.ALWAYS);
            matrixWrapper.getChildren().setAll(pinnedLayout);
        };

        // ── Điều hướng & Lọc ────────────────────────────────────────────────
        prevBtn.setOnAction(e -> {
            startDateRef[0] = startDateRef[0].minusDays(7);
            startPicker.setValue(startDateRef[0]);
            renderGridRef[0].run();
        });
        thisWeekBtn.setOnAction(e -> {
            startDateRef[0] = LocalDate.now().with(DayOfWeek.MONDAY);
            startPicker.setValue(startDateRef[0]);
            renderGridRef[0].run();
        });
        nextBtn.setOnAction(e -> {
            startDateRef[0] = startDateRef[0].plusDays(7);
            startPicker.setValue(startDateRef[0]);
            renderGridRef[0].run();
        });
        startPicker.setOnAction(e -> {
            LocalDate picked = Util.commitAndGetDate(startPicker);
            if (picked != null) {
                startDateRef[0] = picked;
                renderGridRef[0].run();
            }
        });
        rangeBox.setOnAction(e -> {
            String v = rangeBox.getValue();
            daysCountRef[0] = (v != null && v.startsWith("14")) ? 14 : 7;
            renderGridRef[0].run();
        });
        searchField.textProperty().addListener((obs, o, n) -> renderGridRef[0].run());
        shiftFilter.setOnAction(e -> renderGridRef[0].run());
        rosterFilter.setOnAction(e -> renderGridRef[0].run());
        refreshBtn.setOnAction(e -> loadDataRef[0].run());

        loadDataRef[0].run();
        return new GridHandle(container, loadDataRef[0]);
    }

    private static Node buildShiftCard(ShiftAssignment sa, Staff staff, LocalDate date, Runnable syncReloadAll) {
        String shiftName = sa.workShift != null && sa.workShift.shiftName != null ? sa.workShift.shiftName : "Ca trực";
        String start = sa.workShift != null && sa.workShift.startTime != null ? sa.workShift.startTime : "";
        String end = sa.workShift != null && sa.workShift.endTime != null ? sa.workShift.endTime : "";
        String hoursText = (!start.isBlank() && !end.isBlank()) ? start + " – " + end : "—";

        String accent = resolveShiftColor(sa.workShift);
        boolean attended = sa.attendance != null;

        Label nameLbl = new Label(shiftName);
        nameLbl.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 11.5px; -fx-font-weight: 800; -fx-text-fill: #FFFFFF;");
        nameLbl.setMinWidth(0);

        HBox topRow = new HBox(4, nameLbl);
        topRow.setAlignment(Pos.CENTER_LEFT);
        if (attended) {
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Label tick = new Label("✓");
            tick.setStyle("-fx-background-color: rgba(16, 185, 129, 0.25); -fx-text-fill: #34D399; "
                    + "-fx-font-size: 9.5px; -fx-font-weight: 900; -fx-padding: 0 5; -fx-background-radius: 999;");
            topRow.getChildren().addAll(sp, tick);
        }

        Label timeLbl = new Label(hoursText);
        timeLbl.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 10.5px; -fx-font-weight: 600; -fx-text-fill: " + accent + ";");

        VBox card = new VBox(1, topRow, timeLbl);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setPadding(new Insets(4, 8, 4, 8));

        String normalStyle = "-fx-background-color: " + hexAlpha(accent, 0.16) + "; "
                + "-fx-border-color: " + hexAlpha(accent, 0.65) + "; -fx-border-width: 1.2; "
                + "-fx-border-radius: 7; -fx-background-radius: 7; -fx-cursor: hand;";
        String hoverStyle = "-fx-background-color: " + hexAlpha(accent, 0.28) + "; "
                + "-fx-border-color: #F59E0B; -fx-border-width: 1.5; "
                + "-fx-border-radius: 7; -fx-background-radius: 7; -fx-cursor: hand;";
        card.setStyle(normalStyle);
        card.setOnMouseEntered(e -> card.setStyle(hoverStyle));
        card.setOnMouseExited(e -> card.setStyle(normalStyle));

        String attText = attended
                ? "Đã chấm công (#" + sa.attendance.id + " — " + sa.attendance.statusLabel() + ")"
                : "Chưa có dữ liệu chấm công";
        Tooltip.install(card, new Tooltip(
                "Nhân viên: " + (staff.fullName != null ? staff.fullName : "—") + "\n"
                        + "Ca làm việc: " + shiftName + " (" + hoursText + ")\n"
                        + "Ngày: " + date.format(DD_MM_YYYY) + "\n"
                        + "Trạng thái: " + attText + "\n\n(Bấm để Sửa / Thêm ca / Xóa)"));

        card.setOnMouseClicked(e -> openShiftActionDialog(sa, staff, date, syncReloadAll));
        return card;
    }

    private static void openShiftActionDialog(ShiftAssignment sa, Staff staff, LocalDate date, Runnable syncReloadAll) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("LotusStay — Chi tiết phân ca #" + sa.id);
        if (ShiftGridPane.class.getResource("/com/lotusstay/javafx/theme.css") != null) {
            dialog.getDialogPane().getStylesheets().add(
                    ShiftGridPane.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
        }
        dialog.getDialogPane().setStyle("-fx-background-color: #0A0D14;");

        String shiftName = sa.workShift != null && sa.workShift.shiftName != null ? sa.workShift.shiftName : "Ca trực";
        String hours = (sa.workShift != null && sa.workShift.startTime != null && sa.workShift.endTime != null)
                ? sa.workShift.startTime + " – " + sa.workShift.endTime : "—";
        String staffName = staff.fullName != null ? staff.fullName : "—";

        HBox banner = Util.createDialogTopBanner(
                shiftName + " · " + date.format(DD_MM_YYYY),
                "Mã phân ca #" + sa.id,
                resolveShiftColor(sa.workShift));

        VBox infoCard = Util.createSectionCard("THÔNG TIN PHÂN CA TRỰC", "#38BDF8");
        infoCard.getChildren().addAll(
                buildDetailLine("Nhân viên:", staffName + (staff.username != null && !staff.username.isBlank() ? " (@" + staff.username + ")" : "")),
                buildDetailLine("Vai trò:", staff.getRoleDisplay()),
                buildDetailLine("Ca làm việc:", shiftName + " (" + hours + ")"),
                buildDetailLine("Ngày trực:", date.format(DD_MM_YYYY)),
                buildDetailLine("Chấm công:", sa.attendance != null
                        ? "Đã chấm công (#" + sa.attendance.id + " — " + sa.attendance.statusLabel() + ")"
                        : "Chưa chấm công")
        );

        VBox box = new VBox(12, banner, infoCard);
        box.setPadding(new Insets(18));
        box.setPrefWidth(480);
        dialog.getDialogPane().setContent(box);

        ButtonType editType = new ButtonType("Sửa / Đổi ca", ButtonBar.ButtonData.OK_DONE);
        ButtonType addExtraType = new ButtonType("+ Thêm ca ngày này", ButtonBar.ButtonData.LEFT);
        ButtonType delType = new ButtonType("Xóa phân ca", ButtonBar.ButtonData.OTHER);
        ButtonType closeType = new ButtonType("Đóng", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(editType, addExtraType, delType, closeType);

        Node delNode = dialog.getDialogPane().lookupButton(delType);
        if (delNode instanceof Button b) {
            b.setStyle("-fx-background-color: rgba(239, 68, 68, 0.16); -fx-border-color: rgba(239, 68, 68, 0.6); "
                    + "-fx-text-fill: #FCA5A5; -fx-font-weight: 700;");
        }

        Optional<ButtonType> chosen = dialog.showAndWait();
        if (chosen.isPresent()) {
            ButtonType bt = chosen.get();
            if (bt == editType) {
                ShiftAssignmentView.openShiftAssignmentDialog(sa, staff, date, syncReloadAll);
            } else if (bt == addExtraType) {
                ShiftAssignmentView.openShiftAssignmentDialog(null, staff, date, syncReloadAll);
            } else if (bt == delType) {
                ShiftAssignmentView.confirmDeleteAssignment(sa, syncReloadAll);
            }
        }
    }

    private static HBox buildDetailLine(String label, String val) {
        Label k = new Label(label);
        k.setMinWidth(105);
        k.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #94A3B8; -fx-font-weight: 600;");
        Label v = new Label(val);
        v.setWrapText(true);
        v.setStyle("-fx-font-size: 13px; -fx-text-fill: #F1F5F9; -fx-font-weight: 700;");
        HBox row = new HBox(8, k, v);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static String resolveShiftColor(WorkShift ws) {
        if (ws == null) return "#10B981";
        String name = ws.shiftName != null ? ws.shiftName.toLowerCase() : "";
        String st = ws.startTime != null ? ws.startTime : "";
        if (name.contains("đêm") || name.contains("tối") || name.contains("night") || st.compareTo("18:00") >= 0 || (!st.isEmpty() && st.compareTo("05:00") < 0)) {
            return "#A78BFA";
        }
        if (name.contains("chiều") || name.contains("trưa") || st.compareTo("12:00") >= 0) {
            return "#38BDF8";
        }
        if (name.contains("sáng") || name.contains("morning") || (!st.isEmpty() && st.compareTo("12:00") < 0)) {
            return "#F59E0B";
        }
        return "#10B981";
    }

    private static String hexAlpha(String hex, double alpha) {
        Color c = Color.web(hex);
        int r = (int) Math.round(c.getRed() * 255);
        int g = (int) Math.round(c.getGreen() * 255);
        int b = (int) Math.round(c.getBlue() * 255);
        return String.format(Locale.US, "rgba(%d, %d, %d, %.2f)", r, g, b, alpha);
    }

    private static int roleSortRank(Staff s) {
        String r = Staff.resolveRole(s.role, s.username);
        return switch (r) {
            case "ADMIN" -> 0;
            case "MANAGER" -> 1;
            default -> 2;
        };
    }

    private static String roleColor(Staff s) {
        String r = Staff.resolveRole(s.role, s.username);
        return switch (r) {
            case "ADMIN" -> "#F59E0B";
            case "MANAGER" -> "#38BDF8";
            default -> "#10B981";
        };
    }

    private static String vnDayOfWeek(DayOfWeek dow) {
        return switch (dow) {
            case MONDAY -> "Thứ 2";
            case TUESDAY -> "Thứ 3";
            case WEDNESDAY -> "Thứ 4";
            case THURSDAY -> "Thứ 5";
            case FRIDAY -> "Thứ 6";
            case SATURDAY -> "Thứ 7";
            case SUNDAY -> "Chủ nhật";
        };
    }

    private static HBox buildLegendDot(String hex, String text) {
        Circle dot = new Circle(4.5, Color.web(hex));
        Label lbl = new Label(text);
        lbl.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 12px; -fx-text-fill: #CBD5E1; -fx-font-weight: 600;");
        HBox box = new HBox(6, dot, lbl);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private static HBox buildMiniPill(Label lbl, String textColor, String bg, String border) {
        lbl.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 12px; -fx-font-weight: 800; -fx-text-fill: " + textColor + ";");
        lbl.setMinWidth(Region.USE_PREF_SIZE);
        HBox box = new HBox(lbl);
        box.setAlignment(Pos.CENTER);
        box.setMinWidth(Region.USE_PREF_SIZE);
        box.setMaxHeight(Region.USE_PREF_SIZE);
        box.setStyle("-fx-background-color: " + bg + "; -fx-border-color: " + border
                + "; -fx-border-width: 1; -fx-border-radius: 999; -fx-background-radius: 999; -fx-padding: 5 12;");
        return box;
    }
}

