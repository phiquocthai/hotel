package com.lotusstay.javafx.ui;

import com.lotusstay.javafx.model.ShiftAssignment;
import com.lotusstay.javafx.model.Staff;
import com.lotusstay.javafx.model.WorkShift;
import com.lotusstay.javafx.net.ApiService;
import com.lotusstay.javafx.net.PageResponse;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Giao diện Phân ca làm việc — Chuẩn Dark Luxury Theme:
 * - Cột ID chuẩn hóa khóa chính (1, 2, 3...)
 * - Thanh tìm kiếm: tên nhân viên, dropdown loại ca, DatePicker ngày làm việc,
 * nút Tìm kiếm, nút Làm mới
 * - Phân trang đầy đủ giống Quản lý khách hàng
 * - Nút 'Chấm công' và 'Xóa' đồng bộ
 */
public class ShiftAssignmentView {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static class ShiftFilterOption {
        public final Long id;
        public final String name;

        public ShiftFilterOption(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public static BorderPane build() {
        final Runnable[] reloadPageRef = new Runnable[1];
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: transparent;");

        VBox card = new VBox(20);
        card.getStyleClass().add("panel");
        VBox.setVgrow(card, Priority.ALWAYS);

        // ── Header row ────────────────────────────────────────────────────
        HBox headerRow = new HBox(12);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(4);
        Label title = new Label("Phân ca làm việc");
        title.getStyleClass().add("page-heading");

        Label sub = new Label("Lịch phân công nhân sự trực ca theo ngày, điều phối ca sáng, chiều, đêm linh hoạt");
        sub.getStyleClass().add("page-subtitle");
        titleBox.getChildren().addAll(title, sub);

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        ToggleButton gridToggle = new ToggleButton("Lưới phân ca");
        gridToggle.setGraphic(IconUtils.icon("grid", 13, Color.web("#F59E0B")));
        gridToggle.setGraphicTextGap(6);

        ToggleButton tableToggle = new ToggleButton("Danh sách bảng");
        tableToggle.setGraphic(IconUtils.icon("table", 13, Color.web("#94A3B8")));
        tableToggle.setGraphicTextGap(6);

        ToggleGroup viewGroup = new ToggleGroup();
        gridToggle.setToggleGroup(viewGroup);
        tableToggle.setToggleGroup(viewGroup);
        gridToggle.setSelected(true);
        gridToggle.setMinWidth(Region.USE_PREF_SIZE);
        tableToggle.setMinWidth(Region.USE_PREF_SIZE);

        Runnable styleSwitcher = () -> {
            boolean isGrid = gridToggle.isSelected();
            String activeStyle = "-fx-background-color: rgba(245, 158, 11, 0.14); -fx-border-color: #F59E0B; "
                    + "-fx-border-width: 1.2; -fx-border-radius: 7; -fx-background-radius: 7; "
                    + "-fx-text-fill: #FBBF24; -fx-font-family: 'Inter', sans-serif; -fx-font-size: 12.5px; "
                    + "-fx-font-weight: 700; -fx-padding: 7 14; -fx-cursor: hand;";
            String inactiveStyle = "-fx-background-color: #141A24; -fx-border-color: #232D3F; "
                    + "-fx-border-width: 1; -fx-border-radius: 7; -fx-background-radius: 7; "
                    + "-fx-text-fill: #94A3B8; -fx-font-family: 'Inter', sans-serif; -fx-font-size: 12.5px; "
                    + "-fx-font-weight: 600; -fx-padding: 7 14; -fx-cursor: hand;";
            gridToggle.setStyle(isGrid ? activeStyle : inactiveStyle);
            tableToggle.setStyle(isGrid ? inactiveStyle : activeStyle);
            gridToggle.setGraphic(IconUtils.icon("grid", 13, Color.web(isGrid ? "#F59E0B" : "#94A3B8")));
            tableToggle.setGraphic(IconUtils.icon("table", 13, Color.web(isGrid ? "#94A3B8" : "#F59E0B")));
        };
        styleSwitcher.run();

        HBox viewSwitcher = new HBox(6, gridToggle, tableToggle);
        viewSwitcher.setAlignment(Pos.CENTER_RIGHT);

        Button addBtn = new Button("Phân ca mới");
        addBtn.setGraphic(IconUtils.icon("plus", 14, Color.web("#0A0D14")));
        addBtn.setGraphicTextGap(8);
        addBtn.getStyleClass().add("btn-gold");
        addBtn.setMinWidth(Region.USE_PREF_SIZE);
        addBtn.setStyle(
                "-fx-font-family: 'Montserrat', sans-serif; -fx-font-size: 13.5px; -fx-font-weight: 800; -fx-padding: 9 22; -fx-background-color: #F59E0B; -fx-text-fill: #0A0D14; -fx-background-radius: 8; -fx-cursor: hand;");

        headerRow.getChildren().addAll(titleBox, headerSpacer, viewSwitcher, addBtn);

        // ── Toolbar: Tìm kiếm theo tên NV, Loại ca, Ngày làm việc ────────
        TextField staffSearchField = new TextField();
        staffSearchField.setPromptText("Tên nhân viên...");
        staffSearchField.setPrefWidth(220);

        ComboBox<ShiftFilterOption> shiftFilterCombo = new ComboBox<>();
        shiftFilterCombo.setPrefWidth(200);
        ShiftFilterOption allShiftsOption = new ShiftFilterOption(null, "Tất cả loại ca");
        shiftFilterCombo.getItems().add(allShiftsOption);
        Util.runAsync(ApiService::workShifts, shifts -> {
            for (WorkShift ws : shifts) {
                String lbl = ws.shiftName
                        + (ws.startTime != null && ws.endTime != null ? " (" + ws.startTime + " - " + ws.endTime + ")"
                                : "");
                shiftFilterCombo.getItems().add(new ShiftFilterOption(ws.id, lbl));
            }
        });
        shiftFilterCombo.setValue(allShiftsOption);

        DatePicker dateFilter = new DatePicker();
        Util.applyVnDateFormat(dateFilter);
        dateFilter.setPrefWidth(150);

        Button searchBtn = new Button("🔍 Tìm kiếm");
        searchBtn.getStyleClass().add("btn-outline");

        Button refreshBtn = new Button("🔄 Làm mới");
        refreshBtn.getStyleClass().add("btn-outline");

        Region toolSpacer = new Region();
        HBox.setHgrow(toolSpacer, Priority.ALWAYS);

        ComboBox<String> sortOrder = new ComboBox<>();
        sortOrder.getItems().addAll("STT tăng dần", "STT giảm dần");
        sortOrder.setValue("STT tăng dần");

        HBox toolbar = new HBox(10, staffSearchField, shiftFilterCombo, dateFilter, searchBtn, refreshBtn, toolSpacer);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        // ── Table ─────────────────────────────────────────────────────────
        ObservableList<ShiftAssignment> data = FXCollections.observableArrayList();

        TableView<ShiftAssignment> table = new TableView<>(data);
        table.getStyleClass().add("table-view");
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPlaceholder(new Label("Chưa có dữ liệu phân ca nào."));

        TableColumn<ShiftAssignment, String> idCol = new TableColumn<>();
        idCol.setMinWidth(82);
        idCol.setPrefWidth(88);
        Label idHeader = new Label("STT ▲");
        idHeader.setStyle("-fx-font-weight: 800; -fx-cursor: hand; -fx-text-fill: #FFFFFF; -fx-font-size: 13px;");
        idCol.setGraphic(idHeader);
        idCol.setSortable(false);

        idHeader.setOnMouseClicked(e -> {
            if ("STT tăng dần".equals(sortOrder.getValue())) {
                sortOrder.setValue("STT giảm dần");
            } else {
                sortOrder.setValue("STT tăng dần");
            }
        });
        final boolean[] suppressSortReload = new boolean[] { false };
        sortOrder.valueProperty().addListener((obs, oldV, newV) -> {
            idHeader.setText("STT " + ("STT giảm dần".equals(newV) ? "▼" : "▲"));
            if (!suppressSortReload[0] && reloadPageRef[0] != null)
                reloadPageRef[0].run();
        });

        TableColumn<ShiftAssignment, String> staffCol = new TableColumn<>("Nhân viên");
        staffCol.setMinWidth(200);
        staffCol.setPrefWidth(240);
        staffCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().staff != null ? d.getValue().staff.fullName : "—"));
        staffCol.setStyle("-fx-font-weight: 700; -fx-alignment: CENTER_LEFT;");
        staffCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle(
                            "-fx-font-family: 'Inter', sans-serif; -fx-font-weight: 800; -fx-text-fill: #FFFFFF; -fx-font-size: 14px; -fx-alignment: CENTER_LEFT;");
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        TableColumn<ShiftAssignment, String> shiftCol = new TableColumn<>("Ca làm việc");
        shiftCol.setMinWidth(145);
        shiftCol.setPrefWidth(160);
        shiftCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().workShift != null ? d.getValue().workShift.shiftName : "—"));
        shiftCol.setStyle("-fx-font-weight: 700; -fx-alignment: CENTER_LEFT;");
        shiftCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle(
                            "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 14px; -fx-text-fill: #F59E0B; -fx-font-weight: 700; -fx-alignment: CENTER_LEFT;");
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        TableColumn<ShiftAssignment, String> startTimeCol = new TableColumn<>("Giờ bắt đầu");
        startTimeCol.setMinWidth(135);
        startTimeCol.setPrefWidth(145);
        startTimeCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().workShift != null && d.getValue().workShift.startTime != null
                        && !d.getValue().workShift.startTime.isBlank()
                                ? d.getValue().workShift.startTime
                                : "—"));
        startTimeCol.setStyle("-fx-alignment: CENTER_LEFT;");
        startTimeCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle(
                            "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 13.5px; -fx-text-fill: #38BDF8; -fx-font-weight: 700; -fx-alignment: CENTER_LEFT;");
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        TableColumn<ShiftAssignment, String> endTimeCol = new TableColumn<>("Giờ kết thúc");
        endTimeCol.setMinWidth(140);
        endTimeCol.setPrefWidth(150);
        endTimeCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().workShift != null && d.getValue().workShift.endTime != null
                        && !d.getValue().workShift.endTime.isBlank()
                                ? d.getValue().workShift.endTime
                                : "—"));
        endTimeCol.setStyle("-fx-alignment: CENTER_LEFT;");
        endTimeCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle(
                            "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 13.5px; -fx-text-fill: #A78BFA; -fx-font-weight: 700; -fx-alignment: CENTER_LEFT;");
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        TableColumn<ShiftAssignment, String> dateCol = new TableColumn<>("Ngày làm việc");
        dateCol.setMinWidth(150);
        dateCol.setPrefWidth(160);
        dateCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().workDate));
        dateCol.setStyle("-fx-alignment: CENTER_LEFT;");
        dateCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle(
                            "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 14px; -fx-text-fill: #F1F5F9; -fx-font-weight: 600; -fx-alignment: CENTER_LEFT;");
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        TableColumn<ShiftAssignment, Void> actionCol = new TableColumn<>("Thao tác");
        actionCol.setMinWidth(180);
        actionCol.setPrefWidth(190);
        actionCol.setStyle("-fx-alignment: CENTER_LEFT;");

        table.getColumns().addAll(idCol, staffCol, shiftCol, startTimeCol, endTimeCol, dateCol, actionCol);

        // ── Thanh phân trang Footer ───────────────────────────────────────
        HBox paginationBar = new HBox(16);
        paginationBar.setAlignment(Pos.CENTER_LEFT);
        paginationBar.setPadding(new Insets(12, 0, 4, 0));

        Label recordInfoLabel = new Label("Hiển thị 0 phân ca");
        recordInfoLabel.setStyle(
                "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 13px; -fx-text-fill: #94A3B8; -fx-font-weight: 600;");

        Label sizeLabel = new Label("Số bản ghi / trang:");
        sizeLabel.setStyle(
                "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 12.5px; -fx-text-fill: #94A3B8; -fx-font-weight: 500;");

        ComboBox<Integer> pageSizeCombo = new ComboBox<>(FXCollections.observableArrayList(5, 10, 15, 20));
        pageSizeCombo.setValue(DEFAULT_PAGE_SIZE);

        HBox leftPagingBox = new HBox(16, recordInfoLabel, sizeLabel, pageSizeCombo);
        leftPagingBox.setAlignment(Pos.CENTER_LEFT);

        Region pagSpacer = new Region();
        HBox.setHgrow(pagSpacer, Priority.ALWAYS);

        HBox pageButtonsBox = new HBox(6);
        pageButtonsBox.setAlignment(Pos.CENTER_RIGHT);

        paginationBar.getChildren().addAll(leftPagingBox, pagSpacer, pageButtonsBox);

        // ── State phân trang & hàm load ───────────────────────────────────
        int[] currentPage = new int[] { 1 };
        int[] currentPageSize = new int[] { DEFAULT_PAGE_SIZE };
        Util.setupSequentialSttColumn(
                idCol,
                () -> currentPage[0],
                () -> currentPageSize[0],
                "-fx-font-family: 'Inter', sans-serif; -fx-font-weight: 800; -fx-text-fill: #F59E0B; -fx-font-size: 13.5px; -fx-alignment: CENTER_LEFT;",
                Pos.CENTER_LEFT);

        @SuppressWarnings("unchecked")
        java.util.function.Consumer<Integer>[] loadPageHolder = new java.util.function.Consumer[1];

        reloadPageRef[0] = () -> loadPageHolder[0].accept(1);
        loadPageHolder[0] = targetPage -> {
            currentPage[0] = Math.max(1, targetPage);
            String staffQuery = staffSearchField.getText() == null ? "" : staffSearchField.getText().trim();
            ShiftFilterOption selShift = shiftFilterCombo.getValue();
            Long shiftId = selShift != null ? selShift.id : null;
            LocalDate selDate = Util.commitAndGetDate(dateFilter);
            String dateQuery = selDate != null ? DATE_FMT.format(selDate) : null;

            String sDir = "STT giảm dần".equals(sortOrder.getValue()) ? "desc" : "asc";
            Util.runAsync(
                    () -> ApiService.shiftAssignmentPage(currentPage[0], currentPageSize[0], staffQuery, shiftId,
                            dateQuery, sDir),
                    (PageResponse<ShiftAssignment> page) -> {
                        List<ShiftAssignment> content = page.getContent() != null ? page.getContent() : List.of();
                        int totalPages = Math.max(1, page.totalPages);
                        if (content.isEmpty() && currentPage[0] > 1 && currentPage[0] > totalPages) {
                            loadPageHolder[0].accept(totalPages);
                            return;
                        }
                        long totalElements = page.totalElements;
                        currentPage[0] = Math.max(1, page.pageNo);
                        data.setAll(content);
                        table.scrollTo(0);

                        if (totalElements == 0) {
                            recordInfoLabel.setText("Hiển thị 0 phân ca");
                        } else {
                            int from = (page.pageNo - 1) * page.pageSize + 1;
                            int to = (int) Math.min((long) page.pageNo * page.pageSize, totalElements);
                            recordInfoLabel.setText(
                                    "Hiển thị " + from + " – " + to + " trên tổng " + totalElements + " phân ca");
                        }

                        renderPageButtons(pageButtonsBox, currentPage[0], totalPages,
                                newPage -> loadPageHolder[0].accept(newPage));
                    });
        };

        Runnable loadCurrentPage = () -> loadPageHolder[0].accept(currentPage[0]);

        // Action cell: Nút Sửa (đổi ca làm việc linh hoạt) và Xóa
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button("Sửa");
            private final Button delBtn = new Button("Xóa");
            private final HBox box = new HBox(8, editBtn, delBtn);

            {
                editBtn.getStyleClass().add("btn-action-edit");
                delBtn.getStyleClass().add("btn-action-del");

                editBtn.setGraphic(IconUtils.icon("edit", 12, Color.WHITE));
                editBtn.setGraphicTextGap(6);
                editBtn.setMinWidth(72);
                editBtn.setStyle("-fx-padding: 4 12; -fx-font-size: 12px; -fx-font-weight: 600; -fx-min-width: 72px;");

                delBtn.setGraphic(IconUtils.icon("trash", 12, Color.WHITE));
                delBtn.setGraphicTextGap(6);
                delBtn.setMinWidth(72);
                delBtn.setStyle("-fx-padding: 4 12; -fx-font-size: 12px; -fx-font-weight: 600; -fx-min-width: 72px;");

                box.setAlignment(Pos.CENTER_LEFT);
                setAlignment(Pos.CENTER_LEFT);

                editBtn.setOnAction(e -> {
                    ShiftAssignment sa = getTableView().getItems().get(getIndex());
                    openEditDialog(sa, loadCurrentPage);
                });

                delBtn.setOnAction(e -> {
                    ShiftAssignment sa = getTableView().getItems().get(getIndex());
                    confirmDeleteAssignment(sa, loadCurrentPage);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        // ── Tìm kiếm & Làm mới ──────────────────────────────────────────
        // Bắt buộc ấn nút Tìm kiếm hoặc Enter ở ô nhập mới truy vấn xuống backend
        searchBtn.setOnAction(e -> loadPageHolder[0].accept(1));
        staffSearchField.setOnAction(e -> loadPageHolder[0].accept(1));

        refreshBtn.setOnAction(e -> {
            staffSearchField.clear();
            shiftFilterCombo.setValue(allShiftsOption);
            dateFilter.setValue(null);
            if (dateFilter.getEditor() != null) {
                dateFilter.getEditor().clear();
            }
            suppressSortReload[0] = true;
            sortOrder.setValue("STT tăng dần");
            suppressSortReload[0] = false;
            loadPageHolder[0].accept(1);
        });

        pageSizeCombo.setOnAction(e -> {
            Integer selectedSize = pageSizeCombo.getValue();
            if (selectedSize != null && selectedSize != currentPageSize[0]) {
                currentPageSize[0] = selectedSize;
                loadPageHolder[0].accept(1);
            }
        });

        // ── Vùng chuyển đổi 2 chế độ: Lưới phân ca (mặc định) & Danh sách bảng ─
        VBox tableContainer = new VBox(16, toolbar, table, paginationBar);
        VBox.setVgrow(tableContainer, Priority.ALWAYS);
        tableContainer.setVisible(false);
        tableContainer.setManaged(false);

        ShiftGridPane.GridHandle gridHandle = ShiftGridPane.build(null);

        Runnable reloadActiveMode = () -> {
            if (gridToggle.isSelected()) {
                gridHandle.reload.run();
            } else {
                loadCurrentPage.run();
            }
        };

        gridToggle.setOnAction(e -> {
            if (!gridToggle.isSelected()) {
                gridToggle.setSelected(true);
                return;
            }
            styleSwitcher.run();
            gridHandle.node.setVisible(true);
            gridHandle.node.setManaged(true);
            tableContainer.setVisible(false);
            tableContainer.setManaged(false);
            gridHandle.reload.run();
        });

        tableToggle.setOnAction(e -> {
            if (!tableToggle.isSelected()) {
                tableToggle.setSelected(true);
                return;
            }
            styleSwitcher.run();
            gridHandle.node.setVisible(false);
            gridHandle.node.setManaged(false);
            tableContainer.setVisible(true);
            tableContainer.setManaged(true);
            loadCurrentPage.run();
        });

        addBtn.setOnAction(e -> openShiftAssignmentDialog(null, null, null, reloadActiveMode));

        card.getChildren().addAll(headerRow, gridHandle.node, tableContainer);
        root.setCenter(card);
        return root;
    }

    // ── Pagination helpers ────────────────────────────────────────────────
    private static void renderPageButtons(HBox box, int cur, int total, java.util.function.Consumer<Integer> onSelect) {
        box.getChildren().clear();

        Button prev = new Button("‹");
        prev.setStyle(pageButtonStyle(false));
        prev.setDisable(cur <= 1);
        prev.setOnAction(e -> onSelect.accept(cur - 1));
        box.getChildren().add(prev);

        if (total <= 7) {
            for (int i = 1; i <= total; i++) {
                box.getChildren().add(createNumBtn(i, i == cur, onSelect));
            }
        } else {
            if (cur <= 4) {
                for (int i = 1; i <= 4; i++) {
                    box.getChildren().add(createNumBtn(i, i == cur, onSelect));
                }
                box.getChildren().add(createEllipsis());
                box.getChildren().add(createNumBtn(total, total == cur, onSelect));
            } else if (cur >= total - 3) {
                box.getChildren().add(createNumBtn(1, 1 == cur, onSelect));
                box.getChildren().add(createEllipsis());
                for (int i = total - 3; i <= total; i++) {
                    box.getChildren().add(createNumBtn(i, i == cur, onSelect));
                }
            } else {
                box.getChildren().add(createNumBtn(1, 1 == cur, onSelect));
                box.getChildren().add(createEllipsis());
                box.getChildren().add(createNumBtn(cur - 1, false, onSelect));
                box.getChildren().add(createNumBtn(cur, true, onSelect));
                box.getChildren().add(createNumBtn(cur + 1, false, onSelect));
                box.getChildren().add(createEllipsis());
                box.getChildren().add(createNumBtn(total, false, onSelect));
            }
        }

        Button next = new Button("›");
        next.setStyle(pageButtonStyle(false));
        next.setDisable(cur >= total);
        next.setOnAction(e -> onSelect.accept(cur + 1));
        box.getChildren().add(next);
    }

    private static Button createNumBtn(int page, boolean active, java.util.function.Consumer<Integer> onSelect) {
        Button b = new Button(String.valueOf(page));
        b.setStyle(pageButtonStyle(active));
        b.setOnAction(e -> {
            if (!active)
                onSelect.accept(page);
        });
        return b;
    }

    private static Label createEllipsis() {
        Label l = new Label("…");
        l.setStyle("-fx-text-fill: #64748B; -fx-font-size: 14px; -fx-padding: 0 4;");
        return l;
    }

    private static String pageButtonStyle(boolean active) {
        if (active) {
            return "-fx-background-color: #0284C7; -fx-text-fill: #FFFFFF; -fx-font-weight: 800; " +
                    "-fx-background-radius: 6; -fx-min-width: 32px; -fx-pref-height: 32px; -fx-cursor: hand;";
        }
        return "-fx-background-color: #1E293B; -fx-text-fill: #CBD5E1; -fx-font-weight: 600; " +
                "-fx-background-radius: 6; -fx-min-width: 32px; -fx-pref-height: 32px; -fx-cursor: hand; " +
                "-fx-border-color: #334155; -fx-border-radius: 6;";
    }

    static void confirmDeleteAssignment(ShiftAssignment sa, Runnable reload) {
        if (sa == null)
            return;
        String baseMsg = "Bạn có chắc chắn muốn xóa phân ca của nhân viên \""
                + (sa.staff != null ? sa.staff.fullName : "")
                + "\" (" + (sa.workShift != null ? sa.workShift.shiftName : "")
                + ") ngày " + sa.workDate + " không?";
        if (sa.attendance != null) {
            baseMsg += "\n\n⚠️ Cảnh báo: Ca trực này đã có dữ liệu chấm công (#" + sa.attendance.id
                    + " — " + sa.attendance.statusLabel()
                    + "). Nếu xóa phân ca, bản ghi chấm công đi kèm cũng sẽ bị xóa!";
        }
        Util.confirmDelete(
                "Xác nhận xóa phân ca",
                sa.attendance != null ? "Cảnh báo xóa phân ca đã chấm công" : "Xác nhận xóa phân ca",
                baseMsg,
                () -> Util.runAsyncVoid(() -> ApiService.deleteShiftAssignment(sa.id), reload));
    }

    // ── Dialog Thêm / Sửa phân ca làm việc (Modern Card Modal) ──────────────
    private static void openEditDialog(ShiftAssignment sa, Runnable reload) {
        openShiftAssignmentDialog(sa, null, null, reload);
    }

    static void openShiftAssignmentDialog(ShiftAssignment existing, Staff prefillStaff, LocalDate prefillDate,
            Runnable reload) {
        boolean isEdit = existing != null;
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "LotusStay — Sửa phân ca làm việc" : "LotusStay — Phân ca làm việc");
        applyTheme(dialog);
        dialog.getDialogPane().setStyle("-fx-background-color: #0A0D14;");

        String badgeText = isEdit && existing.id != null ? "Mã phân ca #" + existing.id : "Xếp lịch đơn / nhiều ngày";
        HBox banner = Util.createDialogTopBanner(
                isEdit ? "Chỉnh sửa phân ca làm việc" : "Phân ca làm việc mới",
                badgeText,
                "#38BDF8");

        ComboBox<Staff> staffBox = new ComboBox<>();
        staffBox.setPromptText("— Đang tải nhân viên đang hoạt động... —");
        staffBox.setMaxWidth(Double.MAX_VALUE);
        staffBox.setConverter(new javafx.util.StringConverter<>() {
            public String toString(Staff s) {
                if (s == null)
                    return "";
                return (s.username != null && !s.username.isBlank()) ? s.fullName + " (" + s.username + ")"
                        : s.fullName;
            }

            public Staff fromString(String s) {
                return null;
            }
        });

        LocalDate initialDate = isEdit && existing.workDate != null
                ? Util.parseFlexibleDate(existing.workDate)
                : (prefillDate != null ? prefillDate : LocalDate.now());
        if (initialDate == null)
            initialDate = LocalDate.now();

        DatePicker fromPicker = new DatePicker(initialDate);
        DatePicker toPicker = new DatePicker(initialDate);
        Util.applyVnDateFormat(fromPicker, toPicker);
        fromPicker.setMaxWidth(Double.MAX_VALUE);
        toPicker.setMaxWidth(Double.MAX_VALUE);

        String[] dayNames = { "T2", "T3", "T4", "T5", "T6", "T7", "CN" };
        CheckBox[] dayChecks = new CheckBox[7];
        FlowPane weekdaysRow = new FlowPane(10, 6);
        for (int i = 0; i < 7; i++) {
            CheckBox cb = new CheckBox(dayNames[i]);
            cb.setSelected(true);
            cb.setStyle("-fx-text-fill: #E2E8F0; -fx-font-weight: 700; -fx-font-size: 12.5px;");
            dayChecks[i] = cb;
            weekdaysRow.getChildren().add(cb);
        }

        CheckBox skipExistingCb = new CheckBox("Tự bỏ qua ngày đã có lịch ca hoặc trùng giờ trước đó");
        skipExistingCb.setSelected(true);
        skipExistingCb.setStyle("-fx-text-fill: #34D399; -fx-font-weight: 700; -fx-font-size: 12.5px;");

        Label rangePreviewLbl = new Label();
        rangePreviewLbl.setWrapText(true);
        rangePreviewLbl.setStyle("-fx-text-fill: #38BDF8; -fx-font-size: 12.5px; -fx-font-weight: 700;");

        VBox multiDayOptionsBox = new VBox(8);
        VBox staffDateCard = Util.createSectionCard(
                isEdit ? "1. NHÂN VIÊN & NGÀY LÀM VIỆC" : "1. NHÂN VIÊN & KHOẢNG NGÀY LÀM VIỆC", "#38BDF8");

        if (isEdit) {
            staffDateCard.getChildren().addAll(
                    Util.labeledField("Nhân viên phụ trách (*)", staffBox),
                    Util.labeledField("Ngày làm việc (*)", fromPicker));
        } else {
            Label dayFilterLbl = new Label("Áp dụng các thứ trong tuần:");
            dayFilterLbl.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #94A3B8;");

            Button allDaysBtn = new Button("Cả tuần");
            allDaysBtn.getStyleClass().add("preset-chip");
            allDaysBtn.setOnAction(e -> {
                for (CheckBox cb : dayChecks)
                    cb.setSelected(true);
            });
            Button monSatBtn = new Button("T2 – T7");
            monSatBtn.getStyleClass().add("preset-chip");
            monSatBtn.setOnAction(e -> {
                for (int i = 0; i < 7; i++)
                    dayChecks[i].setSelected(i < 6);
            });
            Button monFriBtn = new Button("T2 – T6");
            monFriBtn.getStyleClass().add("preset-chip");
            monFriBtn.setOnAction(e -> {
                for (int i = 0; i < 7; i++)
                    dayChecks[i].setSelected(i < 5);
            });
            HBox weekdayHeader = new HBox(8, dayFilterLbl, new Region(), allDaysBtn, monSatBtn, monFriBtn);
            HBox.setHgrow(weekdayHeader.getChildren().get(1), Priority.ALWAYS);
            weekdayHeader.setAlignment(Pos.CENTER_LEFT);

            multiDayOptionsBox.getChildren().addAll(weekdayHeader, weekdaysRow, skipExistingCb);

            Runnable updateRangePreview = () -> {
                LocalDate f = fromPicker.getValue();
                LocalDate t = toPicker.getValue();
                if (f == null || t == null) {
                    multiDayOptionsBox.setVisible(false);
                    multiDayOptionsBox.setManaged(false);
                    rangePreviewLbl.setText("Chọn Từ ngày và Đến ngày để phân ca.");
                    return;
                }
                if (t.isBefore(f)) {
                    multiDayOptionsBox.setVisible(false);
                    multiDayOptionsBox.setManaged(false);
                    rangePreviewLbl.setText("⚠️ Đến ngày phải bằng hoặc sau Từ ngày.");
                    return;
                }
                boolean isMulti = t.isAfter(f);
                multiDayOptionsBox.setVisible(isMulti);
                multiDayOptionsBox.setManaged(isMulti);
                if (!isMulti) {
                    rangePreviewLbl.setText("Phân ca đơn: 1 ngày (" + DATE_FMT.format(f) + ")");
                    return;
                }
                long span = ChronoUnit.DAYS.between(f, t) + 1;
                if (span > 90) {
                    rangePreviewLbl.setText("⚠️ Khoảng chọn " + span + " ngày vượt quá giới hạn tối đa 90 ngày/lần.");
                    return;
                }
                int count = 0;
                for (LocalDate d = f; !d.isAfter(t); d = d.plusDays(1)) {
                    if (dayChecks[d.getDayOfWeek().getValue() - 1].isSelected()) {
                        count++;
                    }
                }
                rangePreviewLbl.setText("Sẽ phân ca cho " + count + " ngày làm việc ("
                        + DATE_FMT.format(f) + " → " + DATE_FMT.format(t) + ")");
            };

            fromPicker.valueProperty().addListener((o, ov, nv) -> {
                if (nv != null && toPicker.getValue() != null && toPicker.getValue().isBefore(nv)) {
                    toPicker.setValue(nv);
                }
                updateRangePreview.run();
            });
            toPicker.valueProperty().addListener((o, ov, nv) -> updateRangePreview.run());
            for (CheckBox cb : dayChecks) {
                cb.selectedProperty().addListener((o, ov, nv) -> updateRangePreview.run());
            }
            allDaysBtn.addEventHandler(ActionEvent.ACTION, e -> updateRangePreview.run());
            monSatBtn.addEventHandler(ActionEvent.ACTION, e -> updateRangePreview.run());
            monFriBtn.addEventHandler(ActionEvent.ACTION, e -> updateRangePreview.run());
            updateRangePreview.run();

            VBox fromBox = Util.labeledField("Từ ngày (*)", fromPicker);
            VBox toBox = Util.labeledField("Đến ngày (*)", toPicker);
            HBox.setHgrow(fromBox, Priority.ALWAYS);
            HBox.setHgrow(toBox, Priority.ALWAYS);

            staffDateCard.getChildren().addAll(
                    Util.labeledField("Nhân viên phụ trách (*)", staffBox),
                    new HBox(12, fromBox, toBox),
                    multiDayOptionsBox,
                    rangePreviewLbl);
        }

        ComboBox<WorkShift> shiftBox = new ComboBox<>();
        shiftBox.setPromptText("— Đang tải ca làm việc... —");
        shiftBox.setMaxWidth(Double.MAX_VALUE);
        shiftBox.setConverter(new javafx.util.StringConverter<>() {
            public String toString(WorkShift w) {
                return w == null ? ""
                        : w.shiftName + (w.startTime != null && w.endTime != null
                                ? " (" + w.startTime + " - " + w.endTime + ")"
                                : "");
            }

            public WorkShift fromString(String s) {
                return null;
            }
        });

        String lockFieldBase = "-fx-background-color: #0B101A; -fx-border-color: rgba(148, 163, 184, 0.32); -fx-border-radius: 6; -fx-background-radius: 6; -fx-font-weight: 800; -fx-font-size: 13.5px;";
        TextField startTimeField = new TextField("—");
        startTimeField.setEditable(false);
        startTimeField.setFocusTraversable(false);
        startTimeField.setStyle(lockFieldBase + " -fx-text-fill: #38BDF8;");

        TextField endTimeField = new TextField("—");
        endTimeField.setEditable(false);
        endTimeField.setFocusTraversable(false);
        endTimeField.setStyle(lockFieldBase + " -fx-text-fill: #A78BFA;");

        Label timeNote = new Label("🔒 Giờ bắt đầu và kết thúc tự động lấy theo ca đã chọn.");
        timeNote.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #94A3B8; -fx-font-style: italic;");

        Runnable updateTimes = () -> {
            WorkShift curWs = shiftBox.getValue();
            if (curWs != null) {
                startTimeField.setText(curWs.startTime != null && !curWs.startTime.isBlank() ? curWs.startTime : "—");
                endTimeField.setText(curWs.endTime != null && !curWs.endTime.isBlank() ? curWs.endTime : "—");
                if (curWs.startTime != null && curWs.endTime != null && curWs.endTime.compareTo(curWs.startTime) <= 0) {
                    timeNote.setText(
                            "🌙 Ca qua đêm (kết thúc sáng ngày hôm sau) · Tự động kiểm tra chồng lấn giờ trực.");
                } else {
                    timeNote.setText("🔒 Giờ bắt đầu và kết thúc tự động lấy theo ca đã chọn.");
                }
            } else {
                startTimeField.setText("—");
                endTimeField.setText("—");
            }
        };
        shiftBox.valueProperty().addListener((obs, oldV, newV) -> updateTimes.run());

        Label quickShiftLabel = new Label("⚡ Chọn nhanh ca làm việc:");
        quickShiftLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #F59E0B;");
        FlowPane quickChips = new FlowPane(8, 8);
        VBox quickShiftBox = new VBox(6, quickShiftLabel, quickChips);

        VBox startBox = Util.labeledField("Giờ bắt đầu (theo ca)", startTimeField);
        VBox endBox = Util.labeledField("Giờ kết thúc (theo ca)", endTimeField);
        HBox.setHgrow(startBox, Priority.ALWAYS);
        HBox.setHgrow(endBox, Priority.ALWAYS);

        VBox shiftCard = Util.createSectionCard("2. CA LÀM VIỆC & KHUNG GIỜ", "#A78BFA");
        shiftCard.getChildren().addAll(
                quickShiftBox,
                Util.labeledField("Ca làm việc (*)", shiftBox),
                new HBox(12, startBox, endBox),
                timeNote);

        // Chỉ tải nhân viên đang hoạt động (active = true) để không phân nhầm nhân viên
        // đã khóa
        Util.runAsync(ApiService::activeStaff, staffList -> {
            staffBox.getItems().setAll(staffList);
            Staff targetStaff = isEdit ? existing.staff : prefillStaff;
            if (targetStaff != null) {
                Staff matched = null;
                for (Staff s : staffList) {
                    if ((targetStaff.id != null && targetStaff.id.equals(s.id))
                            || (targetStaff.fullName != null && targetStaff.fullName.equalsIgnoreCase(s.fullName))) {
                        matched = s;
                        break;
                    }
                }
                if (matched == null && targetStaff.id != null) {
                    staffBox.getItems().add(0, targetStaff);
                    matched = targetStaff;
                }
                if (matched != null) {
                    staffBox.setValue(matched);
                }
            }
            if (staffBox.getValue() == null && !staffBox.getItems().isEmpty()) {
                staffBox.setValue(staffBox.getItems().get(0));
            }
        });

        Util.runAsync(ApiService::workShifts, shiftList -> {
            shiftBox.getItems().setAll(shiftList);
            quickChips.getChildren().clear();
            for (WorkShift ws : shiftList) {
                Button chipBtn = new Button(ws.shiftName);
                chipBtn.getStyleClass().add("preset-chip");
                chipBtn.setOnAction(e -> shiftBox.setValue(ws));
                quickChips.getChildren().add(chipBtn);
            }
            if (isEdit && existing.workShift != null) {
                WorkShift matched = null;
                for (WorkShift ws : shiftList) {
                    if ((existing.workShift.id != null && existing.workShift.id.equals(ws.id))
                            || (existing.workShift.shiftName != null
                                    && existing.workShift.shiftName.equalsIgnoreCase(ws.shiftName))) {
                        matched = ws;
                        break;
                    }
                }
                if (matched == null && existing.workShift.id != null) {
                    shiftBox.getItems().add(0, existing.workShift);
                    matched = existing.workShift;
                }
                if (matched != null) {
                    shiftBox.setValue(matched);
                }
            }
            if (shiftBox.getValue() == null && !shiftBox.getItems().isEmpty()) {
                shiftBox.setValue(shiftBox.getItems().get(0));
            }
            updateTimes.run();
        });

        VBox modalContent = new VBox(12, banner, staffDateCard, shiftCard);
        modalContent.setPadding(new Insets(16, 20, 14, 20));
        modalContent.setPrefWidth(560);

        Util.setScrollableContent(dialog, modalContent, 600);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
        Util.styleDialogButtons(dialog, isEdit ? "Lưu thay đổi" : "Lưu phân ca", "Hủy bỏ");

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.addEventFilter(ActionEvent.ACTION, ev -> {
            Staff s = staffBox.getValue();
            WorkShift w = shiftBox.getValue();
            LocalDate fromD = Util.commitAndGetDate(fromPicker);
            LocalDate toD = isEdit ? fromD : Util.commitAndGetDate(toPicker);

            if (s == null || s.id == null) {
                Util.error("Danh sách nhân viên chưa sẵn sàng hoặc chưa chọn nhân viên.");
                ev.consume();
                return;
            }
            if (w == null || w.id == null) {
                Util.error("Vui lòng chọn ca làm việc.");
                ev.consume();
                return;
            }
            if (fromD == null || (!isEdit && toD == null)) {
                Util.error("Vui lòng chọn ngày làm việc hợp lệ (dd/MM/yyyy).");
                ev.consume();
                return;
            }
            if (!isEdit && toD.isBefore(fromD)) {
                Util.error("Đến ngày phải bằng hoặc sau Từ ngày.");
                ev.consume();
                return;
            }
            if (!isEdit && ChronoUnit.DAYS.between(fromD, toD) + 1 > 90) {
                Util.error("Chỉ hỗ trợ phân ca tối đa 90 ngày trong một lần.");
                ev.consume();
                return;
            }

            if (isEdit) {
                String dateStr = DATE_FMT.format(fromD);
                Util.runAsync(() -> ApiService.updateShiftAssignment(existing.id, s.id, w.id, dateStr),
                        updated -> reload.run());
                return;
            }

            if (fromD.equals(toD)) {
                String dateStr = DATE_FMT.format(fromD);
                Util.runAsync(() -> ApiService.createShiftAssignment(s.id, w.id, dateStr),
                        sa -> reload.run());
                return;
            }

            Set<Integer> selectedDays = new LinkedHashSet<>();
            for (int i = 0; i < 7; i++) {
                if (dayChecks[i].isSelected()) {
                    selectedDays.add(i + 1);
                }
            }
            if (selectedDays.isEmpty()) {
                Util.error("Vui lòng chọn ít nhất 1 thứ trong tuần để phân ca.");
                ev.consume();
                return;
            }
            boolean skipDup = skipExistingCb.isSelected();
            Util.runAsync(() -> ApiService.createShiftAssignmentBatch(
                    s.id, w.id, fromD, toD, selectedDays, skipDup), res -> reload.run());
        });

        dialog.showAndWait();
    }

    private static void applyTheme(Dialog<?> d) {
        d.getDialogPane().getStylesheets().add(
                ShiftAssignmentView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
    }
}
