package com.lotusstay.javafx.ui;

import com.lotusstay.javafx.model.Booking;
import com.lotusstay.javafx.model.Customer;
import com.lotusstay.javafx.model.Room;
import com.lotusstay.javafx.model.RoomType;
import com.lotusstay.javafx.net.ApiService;
import com.lotusstay.javafx.net.Session;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Giao diện Sơ đồ phòng (Room Grid Diagram) - chuẩn theo thiết kế Dark PMS
 * Luxury.
 * Mặc định hiển thị sơ đồ thẻ phòng trực quan với chỉ báo màu sắc trạng thái.
 */
public class RoomsView {

    public static BorderPane build(MainShell shell) {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(20, 24, 24, 24));
        root.setStyle("-fx-background-color: transparent;");

        VBox container = new VBox(18);
        VBox.setVgrow(container, Priority.ALWAYS);

        // Data collection
        ObservableList<Room> masterData = FXCollections.observableArrayList();
        FilteredList<Room> filteredData = new FilteredList<>(masterData, p -> true);
        ObservableList<Room> pagedData = FXCollections.observableArrayList();

        // ── 1. TOP TOOLBAR: LEGEND & ACTIONS (Khớp 100% Screenshot) ────────────
        HBox topBar = new HBox(16);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(4, 0, 8, 0));

        // Legend items (Dot + Text)
        HBox legendBox = new HBox(18);
        legendBox.setAlignment(Pos.CENTER_LEFT);
        legendBox.getChildren().addAll(
                buildLegendItem("#10B981", "Trống"),
                buildLegendItem("#38BDF8", "Đặt trước"),
                buildLegendItem("#8B5CF6", "Đang ở"),
                buildLegendItem("#F59E0B", "Đang dọn"),
                buildLegendItem("#EF4444", "Đang bảo trì"));

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        // Chuyển đổi Sơ đồ phòng / Bảng danh sách
        ToggleButton gridToggle = new ToggleButton("Sơ đồ phòng");
        gridToggle.setGraphic(IconUtils.icon("grid", 13, Color.web("#F59E0B")));
        gridToggle.setGraphicTextGap(6);

        ToggleButton tableToggle = new ToggleButton("Danh sách bảng");
        tableToggle.setGraphic(IconUtils.icon("table", 13, Color.web("#94A3B8")));
        tableToggle.setGraphicTextGap(6);

        ToggleGroup viewGroup = new ToggleGroup();
        gridToggle.setToggleGroup(viewGroup);
        tableToggle.setToggleGroup(viewGroup);
        gridToggle.setSelected(true); // Mặc định hiển thị Sơ đồ phòng
        gridToggle.getStyleClass().add("btn-outline");
        tableToggle.getStyleClass().add("btn-outline");
        gridToggle.setStyle(
                "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 12px; -fx-font-weight: 600; -fx-padding: 6 14; -fx-cursor: hand;");
        tableToggle.setStyle(
                "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 12px; -fx-font-weight: 600; -fx-padding: 6 14; -fx-cursor: hand;");

        HBox viewSwitcher = new HBox(6, gridToggle, tableToggle);
        viewSwitcher.setAlignment(Pos.CENTER_RIGHT);

        // Nút + Thêm phòng (vàng gold nổi bật chuẩn ảnh 1)
        Button addBtn = new Button("Thêm phòng");
        addBtn.setGraphic(IconUtils.icon("plus", 14, Color.web("#0A0D14")));
        addBtn.setGraphicTextGap(6);
        addBtn.getStyleClass().add("btn-add-room-gold");
        addBtn.setStyle(
                "-fx-font-family: 'Montserrat', sans-serif; -fx-font-size: 13.5px; -fx-font-weight: 800; -fx-padding: 8 20; -fx-background-color: #F59E0B; -fx-text-fill: #0A0D14; -fx-background-radius: 8; -fx-cursor: hand; -fx-effect: dropshadow(gaussian, rgba(245,158,11,0.35), 8, 0, 0, 2);");
        addBtn.setVisible(Session.canManagePhysicalRooms());
        addBtn.setManaged(Session.canManagePhysicalRooms());

        topBar.getChildren().addAll(legendBox, topSpacer, viewSwitcher, addBtn);

        // ── 2. SƠ ĐỒ THẺ PHÒNG (GRID CARDS - VIEW MẶC ĐỊNH CHUẨN ẢNH 1) ────────
        FlowPane roomGrid = new FlowPane(16, 16);
        roomGrid.setPadding(new Insets(6, 0, 24, 0));
        roomGrid.setPrefWrapLength(4 * 252 + 3 * 16 + 20);

        ScrollPane gridScroll = new ScrollPane(roomGrid);
        gridScroll.setFitToWidth(true);
        gridScroll.setStyle(
                "-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent;");
        gridScroll.getStyleClass().add("room-diagram-scroll");
        VBox.setVgrow(gridScroll, Priority.ALWAYS);

        // ── 3. BẢNG DANH SÁCH (TABLE VIEW - TÙY CHỌN BỔ TRỢ) ─────────────────
        VBox tableContainer = new VBox(12);
        tableContainer.setVisible(false);
        tableContainer.setManaged(false);
        VBox.setVgrow(tableContainer, Priority.ALWAYS);

        // Bộ lọc khi ở chế độ bảng
        TextField search = new TextField();
        search.setPromptText("Tìm theo số phòng, STT...");
        search.setPrefWidth(255);

        ComboBox<String> typeFilter = new ComboBox<>();
        typeFilter.getItems().add("Tất cả loại phòng");
        typeFilter.setValue("Tất cả loại phòng");
        typeFilter.setMinWidth(180);
        typeFilter.setPrefWidth(180);

        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("Tất cả trạng thái", "Trống", "Đặt trước", "Đang ở", "Đang dọn", "Bảo trì");
        statusFilter.setValue("Tất cả trạng thái");
        statusFilter.setMinWidth(180);
        statusFilter.setPrefWidth(180);

        Button searchBtn = new Button("Tìm kiếm");
        searchBtn.getStyleClass().add("btn-outline");
        searchBtn.setGraphic(IconUtils.icon("search", 13, Color.web("#94A3B8")));
        searchBtn.setStyle(
                "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 12.5px; -fx-padding: 6 14; -fx-cursor: hand;");

        Button refreshBtn = new Button("Làm mới");
        refreshBtn.getStyleClass().add("btn-outline");
        refreshBtn.setGraphic(IconUtils.icon("refresh", 13, Color.web("#94A3B8")));
        refreshBtn.setStyle(
                "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 12.5px; -fx-padding: 6 14; -fx-cursor: hand;");

        ComboBox<String> sortOrder = new ComboBox<>();
        sortOrder.getItems().addAll("STT tăng dần", "STT giảm dần");
        sortOrder.setValue("STT tăng dần");

        HBox filterBar = new HBox(10, search, typeFilter, statusFilter, searchBtn, refreshBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        TableView<Room> table = new TableView<>();
        table.getStyleClass().add("table-view");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setItems(pagedData);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPlaceholder(new Label("Không có phòng nào phù hợp."));

        final Runnable[] reloadAllRef = new Runnable[1];

        // ── Pagination Bar & Backend Query Logic ──────────────────────────────
        int[] currentPage = new int[] { 1 };
        int[] currentPageSize = new int[] { PaginationHelper.DEFAULT_PAGE_SIZE };
        PaginationHelper.PaginationBar paginationBar = new PaginationHelper.PaginationBar("phòng");

        Map<String, Long> roomTypeIdByName = new HashMap<>();
        Util.runAsync(ApiService::roomTypes, list -> {
            for (RoomType rt : list) {
                if (!typeFilter.getItems().contains(rt.name)) {
                    typeFilter.getItems().add(rt.name);
                }
                if (rt.name != null && rt.id != null) {
                    roomTypeIdByName.put(rt.name, rt.id);
                }
            }
        });

        @SuppressWarnings("unchecked")
        java.util.function.Consumer<Integer>[] loadRoomPage = new java.util.function.Consumer[1];
        loadRoomPage[0] = targetPage -> {
            currentPage[0] = Math.max(1, targetPage);
            String q = search.getText() == null ? "" : search.getText().trim();
            String tVal = typeFilter.getValue();
            Long typeId = (tVal != null && !"Tất cả loại phòng".equals(tVal)) ? roomTypeIdByName.get(tVal) : null;
            String stVal = statusFilter.getValue();
            String sDir = "STT giảm dần".equals(sortOrder.getValue()) ? "desc" : "asc";

            Util.runAsync(() -> ApiService.roomPage(currentPage[0], currentPageSize[0], q, typeId, stVal, sDir),
                    page -> {
                        int totalPages = Math.max(1, page.totalPages);
                        long totalElements = page.totalElements;
                        currentPage[0] = Math.max(1, page.pageNo);
                        pagedData.setAll(page.getContent() != null ? page.getContent() : List.of());
                        table.scrollTo(0);

                        paginationBar.update(currentPage[0], currentPageSize[0], (int) totalElements, newPage -> {
                            loadRoomPage[0].accept(newPage);
                        });
                    });
        };

        // Chỉ truy vấn Backend khi bấm nút Tìm kiếm hoặc nhấn Enter
        searchBtn.setOnAction(e -> loadRoomPage[0].accept(1));
        search.setOnAction(e -> loadRoomPage[0].accept(1));
        refreshBtn.setOnAction(e -> {
            search.clear();
            typeFilter.setValue("Tất cả loại phòng");
            statusFilter.setValue("Tất cả trạng thái");
            sortOrder.setValue("STT tăng dần");
            loadRoomPage[0].accept(1);
            if (reloadAllRef[0] != null)
                reloadAllRef[0].run();
        });

        paginationBar.getPageSizeCombo().setOnAction(e -> {
            Integer selectedSize = paginationBar.getPageSizeCombo().getValue();
            if (selectedSize != null && selectedSize != currentPageSize[0]) {
                currentPageSize[0] = selectedSize;
                loadRoomPage[0].accept(1);
            }
        });

        TableColumn<Room, String> idCol = new TableColumn<>();
        idCol.setMinWidth(64);
        idCol.setPrefWidth(72);
        Label idHeader = new Label("STT ▲");
        idHeader.setStyle("-fx-font-weight: 800; -fx-cursor: hand; -fx-text-fill: #FFFFFF; -fx-font-size: 13px;");
        idCol.setGraphic(idHeader);
        idCol.setSortable(false);
        Util.setupSequentialSttColumn(
                idCol,
                () -> currentPage[0],
                () -> currentPageSize[0],
                "-fx-font-weight: 800; -fx-alignment: CENTER_LEFT; -fx-font-size: 13.5px; -fx-text-fill: #FFFFFF;",
                Pos.CENTER_LEFT);

        idHeader.setOnMouseClicked(e -> {
            if ("STT tăng dần".equals(sortOrder.getValue())) {
                sortOrder.setValue("STT giảm dần");
            } else {
                sortOrder.setValue("STT tăng dần");
            }
        });
        sortOrder.valueProperty().addListener((obs, oldV, newV) -> {
            idHeader.setText("STT " + ("STT giảm dần".equals(newV) ? "▼" : "▲"));
            loadRoomPage[0].accept(1);
        });

        TableColumn<Room, String> numberCol = new TableColumn<>("Số phòng");
        numberCol.setMinWidth(86);
        numberCol.setPrefWidth(100);
        numberCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().number));
        numberCol.setStyle(
                "-fx-font-weight: 800; -fx-alignment: CENTER_LEFT; -fx-font-size: 14px; -fx-text-fill: #FFFFFF;");

        TableColumn<Room, String> typeCol = new TableColumn<>("Loại phòng");
        typeCol.setMinWidth(105);
        typeCol.setPrefWidth(125);
        typeCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().roomType != null ? d.getValue().roomType.name : "—"));
        typeCol.setStyle("-fx-font-weight: 600;");

        TableColumn<Room, String> priceCol = new TableColumn<>("Giá loại phòng");
        priceCol.setMinWidth(120);
        priceCol.setPrefWidth(145);
        priceCol.setCellValueFactory(d -> {
            BigDecimal p = null;
            if (d.getValue().roomType != null && d.getValue().roomType.basePrice != null) {
                p = d.getValue().roomType.basePrice;
            } else if (d.getValue().basePrice != null) {
                p = d.getValue().basePrice;
            }
            return new SimpleStringProperty(p != null ? Util.money(p) : "—");
        });
        priceCol.setStyle(
                "-fx-font-weight: 800; -fx-text-fill: #10B981; -fx-alignment: CENTER_LEFT; -fx-font-size: 13.5px;");

        TableColumn<Room, String> floorCol = new TableColumn<>("Tầng");
        floorCol.setMinWidth(60);
        floorCol.setPrefWidth(72);
        floorCol.setCellValueFactory(
                d -> new SimpleStringProperty(String.valueOf(d.getValue().floor != null ? d.getValue().floor : 1)));
        floorCol.setStyle("-fx-font-weight: 700; -fx-alignment: CENTER_LEFT;");

        TableColumn<Room, String> statusCol = new TableColumn<>("Trạng thái");
        statusCol.setMinWidth(190);
        statusCol.setPrefWidth(220);
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().statusLabel()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Room r = getTableView().getItems().get(getIndex());
                    Label badge = new Label(item);
                    badge.getStyleClass().addAll("badge", r.badgeClass());
                    String baseStyle = "-fx-font-size: 11.5px; -fx-font-weight: 800; -fx-padding: 3 10; -fx-background-radius: 12; -fx-border-radius: 12; -fx-border-width: 1; ";
                    String st = r.status == null ? "" : r.status;
                    String statusStyle = switch (st) {
                        case "TRONG" -> baseStyle
                                + "-fx-background-color: rgba(16, 185, 129, 0.16); -fx-text-fill: #34D399; -fx-border-color: #10B981;";
                        case "DAT_TRUOC" -> baseStyle
                                + "-fx-background-color: rgba(56, 189, 248, 0.16); -fx-text-fill: #38BDF8; -fx-border-color: #0284C7;";
                        case "DANG_O" -> baseStyle
                                + "-fx-background-color: rgba(139, 92, 246, 0.16); -fx-text-fill: #C4B5FD; -fx-border-color: #8B5CF6;";
                        case "DANG_DON" -> baseStyle
                                + "-fx-background-color: rgba(245, 158, 11, 0.16); -fx-text-fill: #FBBF24; -fx-border-color: #F59E0B;";
                        case "BAO_TRI", "DANG_BAO_TRI" -> baseStyle
                                + "-fx-background-color: rgba(239, 68, 68, 0.16); -fx-text-fill: #F87171; -fx-border-color: #EF4444;";
                        default -> baseStyle
                                + "-fx-background-color: rgba(148, 163, 184, 0.16); -fx-text-fill: #94A3B8; -fx-border-color: #64748B;";
                    };
                    badge.setStyle(statusStyle);
                    badge.setMinWidth(Region.USE_PREF_SIZE);
                    if (r.upcomingScheduleSummary != null && !r.upcomingScheduleSummary.isBlank()) {
                        Label schedLbl = new Label("📅 " + r.upcomingScheduleSummary);
                        schedLbl.setWrapText(false);
                        schedLbl.setMinWidth(Region.USE_PREF_SIZE);
                        schedLbl.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #38BDF8;");
                        VBox cellBox = new VBox(3, badge, schedLbl);
                        cellBox.setAlignment(Pos.CENTER_LEFT);
                        cellBox.setMaxHeight(46);
                        setGraphic(cellBox);
                    } else {
                        setGraphic(badge);
                    }
                    setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        TableColumn<Room, String> noteCol = new TableColumn<>("Ghi chú");
        noteCol.setMinWidth(180);
        noteCol.setPrefWidth(280);
        noteCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().notes != null && !d.getValue().notes.isBlank() ? d.getValue().notes : "—"));

        TableColumn<Room, Void> actionCol = new TableColumn<>("Thao tác");
        actionCol.setMinWidth(166);
        actionCol.setPrefWidth(172);
        actionCol.setMaxWidth(195);
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button("Sửa");
            private final Button delBtn = new Button("Xóa");
            private final HBox box = new HBox(8, editBtn, delBtn);

            {
                editBtn.getStyleClass().add("btn-action-edit");
                editBtn.setGraphic(IconUtils.icon("edit", 12, Color.WHITE));
                editBtn.setGraphicTextGap(6);
                editBtn.setMinWidth(68);
                editBtn.setStyle("-fx-padding: 4 11; -fx-font-size: 12px; -fx-font-weight: 600; -fx-min-width: 68px;");

                delBtn.getStyleClass().add("btn-danger");
                delBtn.setGraphic(IconUtils.icon("trash", 12, Color.WHITE));
                delBtn.setGraphicTextGap(6);
                delBtn.setMinWidth(68);
                delBtn.setStyle("-fx-padding: 4 11; -fx-font-size: 12px; -fx-font-weight: 600; -fx-min-width: 68px;");

                box.setAlignment(Pos.CENTER_LEFT);
                setAlignment(Pos.CENTER_LEFT);

                editBtn.setOnAction(e -> {
                    Room r = getTableView().getItems().get(getIndex());
                    openRoomDialog(r, () -> {
                        if (reloadAllRef[0] != null)
                            reloadAllRef[0].run();
                    });
                });

                delBtn.setOnAction(e -> {
                    Room r = getTableView().getItems().get(getIndex());
                    confirmDelete(r, () -> {
                        if (reloadAllRef[0] != null)
                            reloadAllRef[0].run();
                    });
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    boolean canManage = Session.canManagePhysicalRooms();
                    delBtn.setVisible(canManage);
                    delBtn.setManaged(canManage);
                    editBtn.setVisible(canManage);
                    editBtn.setManaged(canManage);
                    setGraphic(canManage ? box : null);
                }
            }
        });

        if (Session.canManagePhysicalRooms()) {
            table.getColumns().addAll(idCol, numberCol, typeCol, priceCol, floorCol, statusCol, noteCol, actionCol);
        } else {
            table.getColumns().addAll(idCol, numberCol, typeCol, priceCol, floorCol, statusCol, noteCol);
        }
        tableContainer.getChildren().addAll(filterBar, table, paginationBar);

        // ── 4. RENDER VÀ ĐỒNG BỘ SƠ ĐỒ THẺ PHÒNG ──────────────────────────────
        Runnable refreshGrid = () -> {
            roomGrid.getChildren().clear();
            for (Room r : filteredData) {
                roomGrid.getChildren().add(buildDiagramCard(r, shell, () -> {
                    if (reloadAllRef[0] != null)
                        reloadAllRef[0].run();
                }));
            }
        };

        Runnable refreshAll = () -> {
            refreshGrid.run();
            if (loadRoomPage[0] != null) {
                loadRoomPage[0].accept(currentPage[0]);
            }
        };

        reloadAllRef[0] = () -> reload(masterData, refreshAll);

        filteredData.addListener((ListChangeListener<Room>) c -> Platform.runLater(refreshGrid));

        // Chuyển đổi giữa Sơ đồ phòng và Bảng
        gridToggle.setOnAction(e -> {
            gridScroll.setVisible(true);
            gridScroll.setManaged(true);
            tableContainer.setVisible(false);
            tableContainer.setManaged(false);
            refreshGrid.run();
        });

        tableToggle.setOnAction(e -> {
            gridScroll.setVisible(false);
            gridScroll.setManaged(false);
            tableContainer.setVisible(true);
            tableContainer.setManaged(true);
            if (loadRoomPage[0] != null) {
                loadRoomPage[0].accept(currentPage[0]);
            }
        });

        // Tải dữ liệu ban đầu
        Runnable loadAction = reloadAllRef[0];
        loadAction.run();

        // Nút thêm phòng
        addBtn.setOnAction(e -> openRoomDialog(null, loadAction));

        // Nạp danh mục loại phòng vào bộ lọc bảng
        Util.runAsync(ApiService::roomTypes, list -> {
            for (RoomType rt : list) {
                if (!typeFilter.getItems().contains(rt.name)) {
                    typeFilter.getItems().add(rt.name);
                }
            }
        });

        container.getChildren().addAll(topBar, gridScroll, tableContainer);
        root.setCenter(container);
        return root;
    }

    /**
     * Tạo 1 thẻ phòng chuẩn giao diện Sơ đồ phòng (ảnh screenshot của người dùng)
     */
    /**
     * Tạo 1 thẻ phòng chuẩn giao diện Sơ đồ phòng (ảnh 1 của người dùng)
     */
    private static VBox buildDiagramCard(Room r, MainShell shell, Runnable reload) {
        VBox card = new VBox(8);
        card.getStyleClass().add("room-diagram-card");
        card.setPrefWidth(252);
        card.setMinWidth(238);
        card.setPrefHeight(130);

        String st = r.status == null ? "TRONG" : r.status.toUpperCase();
        String borderCol = "#10B981"; // default xanh trống

        switch (st) {
            case "DAT_TRUOC" -> {
                card.getStyleClass().add("status-dat_truoc");
                borderCol = "#38BDF8";
            }
            case "DANG_O" -> {
                card.getStyleClass().add("status-dang_o");
                borderCol = "#8B5CF6";
            }
            case "DANG_DON" -> {
                card.getStyleClass().add("status-dang_don");
                borderCol = "#F59E0B";
            }
            case "BAO_TRI", "DANG_BAO_TRI" -> {
                card.getStyleClass().add("status-bao_tri");
                borderCol = "#EF4444";
            }
            default -> {
                card.getStyleClass().add("status-trong");
                borderCol = "#10B981";
            }
        }

        final String finalBorderCol = borderCol;

        // Inline style dự phòng để đảm bảo 100% hiển thị thẻ nổi chuẩn ảnh 1
        card.setStyle("-fx-background-color: #141A23; -fx-background-radius: 10; -fx-border-radius: 10; " +
                "-fx-border-color: #212936 #212936 #212936 " + finalBorderCol + "; -fx-border-width: 1 1 1 4; " +
                "-fx-padding: 14 18; -fx-cursor: hand; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.35), 8, 0, 0, 2);");

        card.setOnMouseEntered(
                e -> card.setStyle("-fx-background-color: #1B2436; -fx-background-radius: 10; -fx-border-radius: 10; " +
                        "-fx-border-color: #2D3748 #2D3748 #2D3748 " + finalBorderCol + "; -fx-border-width: 1 1 1 4; "
                        +
                        "-fx-padding: 14 18; -fx-cursor: hand; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.55), 12, 0, 0, 4);"));
        card.setOnMouseExited(
                e -> card.setStyle("-fx-background-color: #141A23; -fx-background-radius: 10; -fx-border-radius: 10; " +
                        "-fx-border-color: #212936 #212936 #212936 " + finalBorderCol + "; -fx-border-width: 1 1 1 4; "
                        +
                        "-fx-padding: 14 18; -fx-cursor: hand; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.35), 8, 0, 0, 2);"));

        // 1. Tên/Mã phòng lớn màu trắng (P101, P102...)
        String displayNum = r.number != null ? (r.number.startsWith("P") ? r.number : "P" + r.number) : "P000";
        Label numberLabel = new Label(displayNum);
        numberLabel.getStyleClass().add("room-diagram-number");
        numberLabel.setStyle(
                "-fx-font-family: 'Montserrat', sans-serif; -fx-font-size: 20px; -fx-font-weight: 800; -fx-text-fill: #FFFFFF;");

        // 2. Thông tin phụ (Phòng Đôi · Tầng 1)
        String typeName = (r.roomType != null && r.roomType.name != null) ? r.roomType.name : "Phòng";
        int floorNum = r.floor != null ? r.floor : 1;
        Label subLabel = new Label(typeName + " · Tầng " + floorNum);
        subLabel.getStyleClass().add("room-diagram-sub");
        subLabel.setStyle(
                "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 12.5px; -fx-font-weight: 500; -fx-text-fill: #8C9CB2;");

        // 3. Badge trạng thái pill bo góc
        Label badgeLabel = new Label();
        badgeLabel.getStyleClass().add("room-diagram-badge");
        badgeLabel.setMinWidth(Region.USE_PREF_SIZE);
        badgeLabel.setMaxWidth(Region.USE_PREF_SIZE);

        switch (st) {
            case "DAT_TRUOC" -> {
                badgeLabel.setText("ĐẶT TRƯỚC");
                badgeLabel.getStyleClass().add("badge-dark-dat_truoc");
                badgeLabel.setStyle(
                        "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 11px; -fx-font-weight: 800; -fx-padding: 3 10; -fx-background-radius: 8; -fx-background-color: rgba(56, 189, 248, 0.16); -fx-text-fill: #38BDF8; -fx-border-color: rgba(56, 189, 248, 0.35); -fx-border-radius: 8; -fx-border-width: 1;");
            }
            case "DANG_O" -> {
                badgeLabel.setText("ĐANG Ở");
                badgeLabel.getStyleClass().add("badge-dark-dang_o");
                badgeLabel.setStyle(
                        "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 11px; -fx-font-weight: 800; -fx-padding: 3 10; -fx-background-radius: 8; -fx-background-color: rgba(139, 92, 246, 0.16); -fx-text-fill: #C4B5FD; -fx-border-color: rgba(139, 92, 246, 0.35); -fx-border-radius: 8; -fx-border-width: 1;");
            }
            case "DANG_DON" -> {
                badgeLabel.setText("ĐANG DỌN");
                badgeLabel.getStyleClass().add("badge-dark-dang_don");
                badgeLabel.setStyle(
                        "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 11px; -fx-font-weight: 800; -fx-padding: 3 10; -fx-background-radius: 8; -fx-background-color: rgba(245, 158, 11, 0.16); -fx-text-fill: #FBBF24; -fx-border-color: rgba(245, 158, 11, 0.35); -fx-border-radius: 8; -fx-border-width: 1;");
            }
            case "BAO_TRI", "DANG_BAO_TRI" -> {
                badgeLabel.setText("ĐANG BẢO TRÌ");
                badgeLabel.getStyleClass().add("badge-dark-bao_tri");
                badgeLabel.setStyle(
                        "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 11px; -fx-font-weight: 800; -fx-padding: 3 10; -fx-background-radius: 8; -fx-background-color: rgba(239, 68, 68, 0.16); -fx-text-fill: #F87171; -fx-border-color: rgba(239, 68, 68, 0.35); -fx-border-radius: 8; -fx-border-width: 1;");
            }
            default -> {
                badgeLabel.setText("TRỐNG");
                badgeLabel.getStyleClass().add("badge-dark-trong");
                badgeLabel.setStyle(
                        "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 11px; -fx-font-weight: 800; -fx-padding: 3 10; -fx-background-radius: 8; -fx-background-color: rgba(16, 185, 129, 0.16); -fx-text-fill: #34D399; -fx-border-color: rgba(16, 185, 129, 0.35); -fx-border-radius: 8; -fx-border-width: 1;");
            }
        }

        // 4. Giá loại phòng
        BigDecimal cardPrice = (r.roomType != null && r.roomType.basePrice != null) ? r.roomType.basePrice
                : r.basePrice;
        String priceText = cardPrice != null ? Util.money(cardPrice) : "—";
        Label priceLabel = new Label(priceText);
        priceLabel.setMinWidth(Region.USE_PREF_SIZE);
        priceLabel.setStyle(
                "-fx-font-family: 'Montserrat', sans-serif; -fx-font-size: 13px; -fx-font-weight: 800; -fx-text-fill: #10B981;");

        Region bottomSpacer = new Region();
        HBox.setHgrow(bottomSpacer, Priority.ALWAYS);

        HBox bottomRow = new HBox(8, badgeLabel, bottomSpacer, priceLabel);
        bottomRow.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(numberLabel, subLabel, bottomRow);
        if (r.upcomingScheduleSummary != null && !r.upcomingScheduleSummary.isBlank()) {
            Label scheduleLbl = new Label("📅 " + r.upcomingScheduleSummary);
            scheduleLbl.setWrapText(true);
            scheduleLbl.setStyle(
                    "-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 11.5px; -fx-font-weight: 700; -fx-text-fill: #38BDF8; -fx-background-color: rgba(56, 189, 248, 0.10); -fx-padding: 4 8; -fx-background-radius: 6;");
            card.getChildren().add(scheduleLbl);
        }

        // Bấm vào thẻ để thực hiện thao tác nhanh
        card.setOnMouseClicked(e -> handleRoomQuickAction(r, shell, reload));
        return card;
    }

    /**
     * Tạo 1 mục chú thích trên thanh legend (Chấm tròn màu + Chữ)
     */
    private static HBox buildLegendItem(String colorHex, String labelText) {
        Circle dot = new Circle(4.5);
        dot.setFill(Color.web(colorHex));

        Label label = new Label(labelText);
        label.setStyle("-fx-text-fill: #CBD5E1; -fx-font-size: 13px; -fx-font-weight: 500;");

        HBox item = new HBox(8, dot, label);
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }

    private static void reload(ObservableList<Room> masterData, Runnable afterReload) {
        Util.runAsync(ApiService::rooms, list -> {
            masterData.setAll(list);
            if (afterReload != null)
                afterReload.run();
        });
    }

    private static void confirmDelete(Room r, Runnable reload) {
        Util.confirmDelete(
                "Xác nhận xóa phòng",
                "Xác nhận xóa phòng " + r.number + "?",
                "Bạn có chắc chắn muốn xóa phòng " + r.number + " không?\nLưu ý: Không thể xóa phòng đang có khách lưu trú.",
                () -> Util.runAsyncVoid(() -> ApiService.deleteRoom(r.id), reload)
        );
    }

    private static void handleRoomQuickAction(Room r, MainShell shell, Runnable reload) {
        switch (r.status == null ? "TRONG" : r.status) {
            case "TRONG" -> openCheckInDialog(r, reload);
            case "DAT_TRUOC" -> openReservedRoomDialog(r, reload);
            case "DANG_O" -> openCheckOutDialog(r, reload);
            case "DANG_DON" -> confirmAndSetStatus(r, "TRONG", "Xác nhận đã dọn xong phòng " + r.number + "?", reload);
            case "BAO_TRI", "DANG_BAO_TRI" ->
                confirmAndSetStatus(r, "TRONG", "Xác nhận hoàn tất bảo trì phòng " + r.number + "?", reload);
            default -> openRoomDialog(r, reload);
        }
    }

    private static LocalDate parseDateOrderSafe(String str) {
        if (str == null || str.isBlank() || "—".equals(str)) return LocalDate.MAX;
        try {
            String s = str.trim();
            if (s.contains("/")) {
                return LocalDate.parse(s, DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            }
            if (s.length() >= 10) {
                return LocalDate.parse(s.substring(0, 10));
            }
        } catch (Exception ignored) {
        }
        return LocalDate.MAX;
    }

    private static void openReservedRoomDialog(Room r, Runnable reload) {
        Util.runAsync(ApiService::bookings, bookings -> {
            List<Booking> reservedList = bookings.stream()
                    .filter(b -> ("DAT_TRUOC".equalsIgnoreCase(b.status) || "CHO_XAC_NHAN".equalsIgnoreCase(b.status))
                            && b.room != null && b.room.id != null && b.room.id.equals(r.id))
                    .sorted(Comparator.comparing(b -> parseDateOrderSafe(b.checkIn)))
                    .toList();

            Dialog<Void> dialog = new Dialog<>();
            dialog.setTitle("Phòng " + r.number + " — Đã đặt trước");
            dialog.getDialogPane().getStylesheets().add(
                    RoomsView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());

            VBox content = new VBox(12);
            content.setPadding(new Insets(18));
            content.setPrefWidth(480);

            Label warn = new Label("📌 Phòng " + r.number
                    + " đang có lịch ĐẶT TRƯỚC.\nChỉ cho phép đặt thêm cho ngày tương lai nếu không trùng khoảng ngày đã đặt.");
            warn.setWrapText(true);
            warn.setStyle(
                    "-fx-background-color: rgba(56, 189, 248, 0.14); -fx-text-fill: #38BDF8; -fx-border-color: rgba(56, 189, 248, 0.45); -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10 12; -fx-font-weight: 700; -fx-font-size: 12.5px;");
            content.getChildren().add(warn);

            if (!reservedList.isEmpty()) {
                Booking b = reservedList.get(0);
                String cust = b.customer != null && b.customer.fullName != null ? b.customer.fullName
                        : "Khách vãng lai";
                String phone = b.customer != null && b.customer.phone != null ? b.customer.phone : "Chưa có SĐT";
                StringBuilder detailText = new StringBuilder();
                detailText.append("Đơn gần nhất:\n")
                        .append("• Mã đặt phòng: #").append(b.id).append("\n")
                        .append("• Khách hàng: ").append(cust).append(" (").append(phone).append(")\n")
                        .append("• Ngày nhận dự kiến: ").append(b.checkIn != null ? b.checkIn : "—").append("\n")
                        .append("• Ngày trả dự kiến: ").append(b.checkOutPlanned != null ? b.checkOutPlanned : "—").append("\n")
                        .append("• Số khách: ").append(b.numberOfGuests != null ? b.numberOfGuests : 1).append(" người");
                if (b.notes != null && !b.notes.isBlank()) {
                    detailText.append("\n• Ghi chú: ").append(b.notes);
                }
                if (reservedList.size() > 1) {
                    detailText.append("\n\nCác lịch đặt tiếp theo trên phòng này:");
                    for (int i = 1; i < reservedList.size(); i++) {
                        Booking nextB = reservedList.get(i);
                        String nextCust = nextB.customer != null && nextB.customer.fullName != null
                                ? nextB.customer.fullName : "Khách vãng lai";
                        detailText.append("\n• #").append(nextB.id).append(": ")
                                .append(nextB.checkIn != null ? nextB.checkIn : "—")
                                .append(" → ")
                                .append(nextB.checkOutPlanned != null ? nextB.checkOutPlanned : "—")
                                .append(" (").append(nextCust).append(")");
                    }
                }
                Label detail = new Label(detailText.toString());
                detail.setWrapText(true);
                detail.setStyle(
                        "-fx-text-fill: #E2E8F0; -fx-font-size: 13px; -fx-background-color: #141A24; -fx-padding: 12; -fx-background-radius: 8; -fx-border-color: #232D3F; -fx-border-radius: 8;");
                content.getChildren().add(detail);

                ButtonType checkInBtnType = new ButtonType("Nhận phòng cho khách này", ButtonBar.ButtonData.OK_DONE);
                ButtonType cancelBookingType = new ButtonType("Hủy đặt trước (→ Trống)", ButtonBar.ButtonData.LEFT);
                ButtonType closeType = new ButtonType("Đóng", ButtonBar.ButtonData.CANCEL_CLOSE);
                dialog.getDialogPane().getButtonTypes().addAll(checkInBtnType, cancelBookingType, closeType);

                dialog.setResultConverter(bt -> {
                    if (bt == checkInBtnType) {
                        Platform.runLater(() -> BookingsView.openCheckInDialog(b, reload));
                    } else if (bt == cancelBookingType) {
                        Util.confirm(
                                "Xác nhận hủy đặt trước",
                                "Hủy đơn đặt phòng #" + b.id + " của phòng " + r.number + "?",
                                "Bạn có chắc chắn muốn hủy đơn đặt phòng này không?\nPhòng " + r.number + " sẽ tự động chuyển về trạng thái phù hợp.",
                                "Xác nhận hủy",
                                "Hủy bỏ",
                                () -> Util.runAsync(() -> ApiService.cancelBooking(b.id), res -> reload.run())
                        );
                    }
                    return null;
                });
            } else {
                ButtonType resetEmptyType = new ButtonType("Giải phóng về Trống", ButtonBar.ButtonData.LEFT);
                ButtonType closeType = new ButtonType("Đóng", ButtonBar.ButtonData.CANCEL_CLOSE);
                dialog.getDialogPane().getButtonTypes().addAll(resetEmptyType, closeType);
                dialog.setResultConverter(bt -> {
                    if (bt == resetEmptyType) {
                        confirmAndSetStatus(r, "TRONG", "Chuyển phòng " + r.number + " về trạng thái Trống?", reload);
                    }
                    return null;
                });
            }

            dialog.getDialogPane().setContent(content);
            dialog.showAndWait();
        });
    }

    private static void confirmAndSetStatus(Room r, String newStatus, String question, Runnable reload) {
        Util.confirm(
                "Xác nhận cập nhật trạng thái phòng",
                "Cập nhật trạng thái phòng " + r.number,
                question,
                "Xác nhận",
                "Hủy bỏ",
                () -> Util.runAsync(() -> ApiService.updateRoomStatus(r.id, newStatus), room -> {
                    String msg = switch (newStatus) {
                        case "TRONG" -> "Phòng " + r.number + " đã sẵn sàng đón khách (Trống)!";
                        case "BAO_TRI", "DANG_BAO_TRI" -> "Phòng " + r.number + " đã chuyển sang trạng thái Bảo trì.";
                        case "DANG_DON" -> "Phòng " + r.number + " đã chuyển sang trạng thái Đang dọn.";
                        default -> "Cập nhật trạng thái phòng " + r.number + " thành công!";
                    };
                    Util.success(msg);
                    reload.run();
                })
        );
    }

    private static void openRoomDialog(Room existing, Runnable reload) {
        boolean isEdit = existing != null;
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Cập nhật thông tin phòng" : "Thêm mới phòng");
        dialog.getDialogPane().getStylesheets().add(
                RoomsView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
        dialog.getDialogPane().setStyle("-fx-background-color: #0A0D14;");

        HBox banner = Util.createDialogTopBanner(
                isEdit ? "Cập nhật thông tin phòng" : "Thêm mới phòng",
                isEdit && existing.number != null ? "Phòng " + existing.number : "Quản lý phòng",
                "#F59E0B");

        TextField number = new TextField(isEdit ? existing.number : "");
        number.setPromptText("VD: 101, 202 (tối đa 5 ký tự)");
        number.setStyle("-fx-font-weight: 800; -fx-text-fill: #FBBF24;");

        TextField floor = new TextField(isEdit && existing.floor != null ? String.valueOf(existing.floor) : "1");
        floor.setPromptText("VD: 1, 2, 3...");
        floor.setStyle("-fx-font-weight: 800; -fx-text-fill: #38BDF8;");

        ComboBox<RoomType> typeBox = new ComboBox<>();
        typeBox.setPromptText("— Chọn loại phòng —");
        typeBox.setMaxWidth(Double.MAX_VALUE);

        Label typePreviewLbl = new Label("Chọn loại phòng để xem đơn giá & sức chứa");
        typePreviewLbl.setStyle("-fx-font-size: 12.5px; -fx-font-weight: 700; -fx-text-fill: #34D399;");
        Runnable updateTypePreview = () -> {
            RoomType rt = typeBox.getValue();
            if (rt != null) {
                int maxG = rt.maxGuests != null ? rt.maxGuests : 2;
                typePreviewLbl.setText(
                        "Đơn giá niêm yết: " + Util.money(rt.basePrice) + " / đêm  ·  Tối đa " + maxG + " khách");
            } else {
                typePreviewLbl.setText("Chọn loại phòng để xem đơn giá & sức chứa");
            }
        };
        typeBox.setOnAction(e -> updateTypePreview.run());

        Util.runAsync(ApiService::roomTypes, list -> {
            typeBox.getItems().setAll(list);
            if (isEdit && existing.roomType != null) {
                list.stream().filter(t -> t.id.equals(existing.roomType.id)).findFirst().ifPresent(typeBox::setValue);
            }
            updateTypePreview.run();
        });

        ComboBox<String> statusBox = new ComboBox<>();
        statusBox.getItems().addAll("TRONG", "DAT_TRUOC", "DANG_O", "DANG_DON", "BAO_TRI");
        statusBox.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(String s) {
                if (s == null)
                    return "";
                return switch (s) {
                    case "TRONG" -> "Trống";
                    case "DAT_TRUOC" -> "Đặt trước";
                    case "DANG_O" -> "Đang ở";
                    case "DANG_DON" -> "Đang dọn";
                    case "BAO_TRI", "DANG_BAO_TRI" -> "Đang bảo trì";
                    default -> s;
                };
            }

            @Override
            public String fromString(String s) {
                return s;
            }
        });
        statusBox.setValue(isEdit && existing.status != null ? existing.status : "TRONG");
        statusBox.setMaxWidth(Double.MAX_VALUE);

        TextArea notes = new TextArea(isEdit && existing.notes != null ? existing.notes : "");
        notes.setPromptText("Ghi chú phòng (hướng nhìn, ban công, trang bị đặc biệt...)");
        notes.setPrefRowCount(3);

        VBox numBox = Util.labeledField("Số phòng (*)", number);
        VBox floorBox = Util.labeledField("Tầng (*)", floor);
        HBox.setHgrow(numBox, Priority.ALWAYS);
        floorBox.setPrefWidth(155);

        VBox roomInfoCard = Util.createSectionCard("1. THÔNG TIN PHÒNG & HẠNG PHÒNG", "#38BDF8");
        roomInfoCard.getChildren().addAll(
                new HBox(12, numBox, floorBox),
                Util.labeledField("Loại phòng (*)", typeBox),
                typePreviewLbl);

        VBox stateCard = Util.createSectionCard("2. TRẠNG THÁI & GHI CHÚ", "#10B981");
        stateCard.getChildren().addAll(
                Util.labeledField("Trạng thái phòng", statusBox),
                Util.labeledField("Ghi chú phòng", notes));

        VBox form = new VBox(12, banner, roomInfoCard, stateCard);
        form.setPadding(new Insets(16, 20, 14, 20));
        form.setPrefWidth(520);

        Util.setScrollableContent(dialog, form, 560);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
        Util.styleDialogButtons(dialog, isEdit ? "Lưu thay đổi" : "Thêm phòng", "Hủy bỏ");

        Button roomOkBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        if (roomOkBtn != null) {
            roomOkBtn.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
                String numVal = number.getText().trim();
                if (numVal.isBlank()) {
                    Util.error("Số phòng không được để trống.");
                    ev.consume();
                    return;
                }
                if (numVal.length() > 5) {
                    Util.error("Số phòng không được vượt quá 5 ký tự.");
                    ev.consume();
                    return;
                }
                if (typeBox.getValue() == null) {
                    Util.error("Vui lòng chọn loại phòng.");
                    ev.consume();
                    return;
                }
                try {
                    int fl = Integer.parseInt(floor.getText().trim());
                    if (fl < 1) {
                        Util.error("Tầng phải từ 1 trở lên.");
                        ev.consume();
                    }
                } catch (Exception ex) {
                    Util.error("Tầng phải là số nguyên.");
                    ev.consume();
                }
            });
        }

        dialog.setResultConverter(bt -> {
            if (bt == ButtonType.OK) {
                String numVal = number.getText().trim();
                int fl = Integer.parseInt(floor.getText().trim());
                Long typeId = typeBox.getValue().id;
                String st = statusBox.getValue();
                String noteVal = notes.getText().trim();

                if (isEdit) {
                    Util.runAsync(() -> ApiService.updateRoom(existing.id, null, numVal, typeId, fl, st, noteVal),
                            r -> reload.run());
                } else {
                    Util.runAsync(() -> ApiService.createRoom(null, numVal, typeId, fl, st, noteVal),
                            r -> reload.run());
                }
            }
            return null;
        });
        dialog.showAndWait();
    }

    private static void openCheckInDialog(Room r, Runnable reload) {
        if ("BAO_TRI".equalsIgnoreCase(r.status) || "DANG_BAO_TRI".equalsIgnoreCase(r.status)) {
            Util.error("Không thể nhận phòng! Phòng " + r.number + " hiện đang bảo trì.");
            return;
        }
        if ("DANG_DON".equalsIgnoreCase(r.status)) {
            Util.error("Không thể nhận phòng! Phòng " + r.number + " đang dọn dẹp, chưa sẵn sàng đón khách.");
            return;
        }
        if ("DAT_TRUOC".equalsIgnoreCase(r.status)) {
            Util.error("Không thể đặt hoặc nhận phòng mới! Phòng " + r.number + " hiện đang ở trạng thái Đặt trước.");
            return;
        }
        if ("DANG_O".equalsIgnoreCase(r.status)) {
            Util.error("Không thể nhận phòng! Phòng " + r.number + " hiện đang có khách lưu trú.");
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Nhận phòng — Phòng " + r.number);
        dialog.getDialogPane().getStylesheets().add(
                RoomsView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());

        ComboBox<Customer> customerBox = new ComboBox<>();
        customerBox.setPromptText("— Chọn khách hàng có sẵn —");
        customerBox.setMaxWidth(Double.MAX_VALUE);
        Util.runAsync(() -> ApiService.customers(null), customerBox.getItems()::setAll);

        TextField newName = new TextField();
        newName.setPromptText("Tên khách mới (nếu không chọn khách có sẵn ở trên)");
        TextField newPhone = new TextField();
        newPhone.setPromptText("Số điện thoại khách mới");

        LocalDate today = LocalDate.now();
        TextField checkInTodayField = new TextField("Hôm nay — " + java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        checkInTodayField.setDisable(true);
        checkInTodayField.setStyle(
                "-fx-font-weight: 800; -fx-text-fill: #34D399; -fx-background-color: #0E2520; -fx-border-color: #059669; -fx-opacity: 1.0;");

        DatePicker checkOut = new DatePicker(today.plusDays(1));
        Util.applyVnDateFormat(checkOut);
        checkOut.setMaxWidth(Double.MAX_VALUE);

        Label noonNote = new Label(
                "🕒 Ngày nhận phòng lấy theo hôm nay; ngày trả thực tế ghi nhận lúc 12:00 trưa ngày dự kiến trả.");
        noonNote.setWrapText(true);
        noonNote.setStyle("-fx-text-fill: #38BDF8; -fx-font-size: 12px; -fx-font-weight: 600;");

        VBox form = new VBox(10);
        if (r.upcomingScheduleSummary != null && !r.upcomingScheduleSummary.isBlank()) {
            Label schedWarn = new Label("⚠️ Lưu ý: Phòng " + r.number + " đã có lịch đặt trước ("
                    + r.upcomingScheduleSummary + "). Ngày trả dự kiến không được trùng lịch này!");
            schedWarn.setWrapText(true);
            schedWarn.setStyle(
                    "-fx-background-color: rgba(245, 158, 11, 0.14); -fx-text-fill: #FBBF24; -fx-border-color: rgba(245, 158, 11, 0.45); -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 8 10; -fx-font-size: 12px; -fx-font-weight: 700;");
            form.getChildren().add(schedWarn);
        }
        form.getChildren().addAll(
                new Label("Khách hàng"), customerBox,
                new Label("Hoặc tạo khách hàng mới trực tiếp"), newName, newPhone,
                new HBox(10, labeledBox("Ngày nhận thực tế (*)", checkInTodayField),
                        labeledBox("Ngày trả dự kiến / thực tế (12:00)", checkOut)),
                noonNote);
        form.setPadding(new Insets(16));
        form.setPrefWidth(460);
        Util.setScrollableContent(dialog, form, 540);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        if (okBtn != null) {
            okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
                Long customerId = customerBox.getValue() != null ? customerBox.getValue().id : null;
                String nameVal = newName.getText() != null ? newName.getText().trim() : "";
                String phoneVal = newPhone.getText() != null ? newPhone.getText().trim() : "";
                if (customerId == null && nameVal.isBlank()) {
                    Util.error("Vui lòng chọn khách hàng hoặc nhập tên khách mới.");
                    ev.consume();
                    return;
                }
                if (customerId == null && nameVal.length() > 30) {
                    Util.error("Tên khách hàng mới không được vượt quá 30 ký tự.");
                    ev.consume();
                    return;
                }
                if (customerId == null && !phoneVal.isEmpty() && !phoneVal.matches("^\\d{10}$")) {
                    Util.error("Số điện thoại khách mới phải gồm đúng 10 chữ số (hoặc để trống).");
                    ev.consume();
                    return;
                }
                if (checkOut.getValue() == null || checkOut.getValue().isBefore(today)) {
                    Util.error("Ngày trả dự kiến phải bằng hoặc sau hôm nay ("
                            + today.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ").");
                    ev.consume();
                }
            });
        }

        dialog.setResultConverter(bt -> {
            if (bt == ButtonType.OK) {
                Long customerId = customerBox.getValue() != null ? customerBox.getValue().id : null;
                LocalDate selectedOut = checkOut.getValue();
                Util.runAsync(() -> {
                    Booking created = ApiService.createBooking(
                            customerId, newName.getText(), newPhone.getText(),
                            r.id, today.toString(), selectedOut.toString(), false);
                    if (created != null && created.id != null) {
                        return ApiService.checkInBooking(created.id, java.time.LocalDateTime.now(), selectedOut,
                                "Khách nhận phòng trực tiếp");
                    }
                    return created;
                }, b -> reload.run());
            }
            return null;
        });
        dialog.showAndWait();
    }

    private static void openCheckOutDialog(Room r, Runnable reload) {
        Util.runAsync(ApiService::bookings, bookings -> {
            Optional<Booking> active = bookings.stream()
                    .filter(b -> "DANG_O".equals(b.status) && b.room != null && b.room.id.equals(r.id))
                    .findFirst();

            Dialog<Void> dialog = new Dialog<>();
            dialog.setTitle("Trả phòng — Phòng " + r.number);
            dialog.getDialogPane().getStylesheets().add(
                    RoomsView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());

            Label guestInfo = new Label(active.map(b -> "Khách đang lưu trú: "
                    + (b.customer != null && b.customer.fullName != null ? b.customer.fullName : "Khách vãng lai")
                    + " (" + (b.customer != null && b.customer.phone != null ? b.customer.phone : "Chưa có SĐT") + ")")
                    .orElse("Không tìm thấy lượt lưu trú mở — thanh toán vãng lai."));
            guestInfo.getStyleClass().add("hint-text");

            String fallbackPrice = (r.roomType != null && r.roomType.basePrice != null)
                    ? r.roomType.basePrice.toPlainString()
                    : "0";
            TextField roomFee = new TextField(fallbackPrice);
            TextField penaltyFee = new TextField("0");
            DatePicker checkOutDate = new DatePicker(LocalDate.now());

            Label serviceSummaryLbl = new Label("Dịch vụ phòng phát sinh: Đang tải...");
            serviceSummaryLbl.setStyle("-fx-text-fill: #38BDF8; -fx-font-size: 12.5px; -fx-font-weight: 700;");

            Label pricingHintLbl = new Label();
            pricingHintLbl.setWrapText(true);
            pricingHintLbl.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 12px;");

            CheckBox calcTodayCheck = new CheckBox("Tính tiền phòng theo ngày trả thực tế hôm nay (nếu trả sớm)");
            calcTodayCheck.setStyle("-fx-text-fill: #38BDF8; -fx-font-size: 12px; -fx-font-weight: 600;");
            CheckBox applySurchargeCheck = new CheckBox("Áp dụng phụ thu nhận sớm / trả muộn (14:00 / 12:00)");
            applySurchargeCheck.setSelected(true);
            applySurchargeCheck.setStyle("-fx-text-fill: #FBBF24; -fx-font-size: 12px; -fx-font-weight: 600;");

            if (active.isPresent()) {
                Booking act = active.get();
                if (act.room != null && (act.room.roomType == null || act.room.roomType.basePrice == null)) {
                    act.room.roomType = r.roomType;
                }
                Runnable updateRoomCheckoutPricing = () -> {
                    Util.PmsBilling pms = Util.computePmsBilling(act, calcTodayCheck.isSelected(),
                            applySurchargeCheck.isSelected());
                    roomFee.setText(pms.roomFee.toPlainString());
                    penaltyFee.setText(pms.surchargeFee.toPlainString());
                    pricingHintLbl.setText("• " + pms.stayFormulaText + "\n• " + pms.surchargeDetailText);
                };
                LocalDate plannedOut = Util.parseFlexibleDate(act.checkOutPlanned);
                boolean canEarly = plannedOut != null && LocalDate.now().isBefore(plannedOut);
                calcTodayCheck.setVisible(canEarly);
                calcTodayCheck.setManaged(canEarly);
                calcTodayCheck.setOnAction(e -> updateRoomCheckoutPricing.run());
                applySurchargeCheck.setOnAction(e -> updateRoomCheckoutPricing.run());
                updateRoomCheckoutPricing.run();

                if (act.id != null) {
                    Util.runAsync(() -> ApiService.bookingServiceDetailsByBooking(act.id), details -> {
                        BigDecimal svcTotal = details.stream()
                                .map(d -> d.totalPrice != null ? d.totalPrice : BigDecimal.ZERO)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
                        serviceSummaryLbl.setText(details.isEmpty()
                                ? "Dịch vụ phòng phát sinh: 0 ₫"
                                : "Dịch vụ phòng phát sinh (" + details.size() + " món): " + Util.money(svcTotal)
                                        + " (tự động cộng vào hóa đơn)");
                    });
                } else {
                    serviceSummaryLbl.setText("Dịch vụ phòng phát sinh: 0 ₫");
                }
            } else {
                calcTodayCheck.setVisible(false);
                calcTodayCheck.setManaged(false);
                applySurchargeCheck.setVisible(false);
                applySurchargeCheck.setManaged(false);
                serviceSummaryLbl.setText("Dịch vụ phòng phát sinh: 0 ₫");
            }

            VBox form = new VBox(10, guestInfo,
                    pricingHintLbl,
                    calcTodayCheck,
                    applySurchargeCheck,
                    serviceSummaryLbl,
                    labeledBox("Tiền phòng (VNĐ)", roomFee),
                    labeledBox("Tiền phụ thu / phạt phát sinh (nếu có)", penaltyFee),
                    labeledBox("Ngày trả phòng", checkOutDate));
            form.setPadding(new Insets(16));
            form.setPrefWidth(480);
            Util.setScrollableContent(dialog, form, 540);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);

            dialog.setResultConverter(bt -> {
                if (bt == ButtonType.OK) {
                    BigDecimal fee = parseMoney(roomFee.getText());
                    BigDecimal penalty = parseMoney(penaltyFee.getText());
                    Long bookingId = active.map(b -> b.id).orElse(null);
                    Long customerId = active.map(b -> b.customer != null ? b.customer.id : null).orElse(null);
                    Util.runAsync(() -> ApiService.checkout(
                            bookingId, r.id, customerId, checkOutDate.getValue().toString(),
                            fee, penalty, List.of()), inv -> reload.run());
                }
                return null;
            });
            dialog.showAndWait();
        });
    }

    private static BigDecimal parseMoney(String s) {
        try {
            return new BigDecimal(s.trim().isEmpty() ? "0" : s.trim());
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private static VBox labeledBox(String label, javafx.scene.Node field) {
        Label l = new Label(label);
        l.getStyleClass().add("form-label");
        return new VBox(4, l, field);
    }
}
