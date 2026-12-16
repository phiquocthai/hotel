package com.lotusstay.javafx.ui;

import com.lotusstay.javafx.model.Booking;
import com.lotusstay.javafx.model.BookingServiceDetail;
import com.lotusstay.javafx.model.Room;
import com.lotusstay.javafx.model.ServiceItem;
import com.lotusstay.javafx.net.ApiService;
import com.lotusstay.javafx.net.PageResponse;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.beans.property.SimpleStringProperty;

public class BookingServiceDetailsView {

    private static final DecimalFormat CURRENCY_FMT = new DecimalFormat("#,###");

    private static int currentPage = 1;
    private static int pageSize = 10;
    private static int totalPages = 1;
    private static long totalElements = 0;

    public static Node build() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: transparent;");

        VBox card = new VBox(16);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(20));

        // ── Header Row ────────────────────────────────────────────────────────
        HBox headerRow = new HBox(12);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(4);
        Label titleLbl = new Label("Chi tiết dịch vụ phòng");
        titleLbl.getStyleClass().add("card-title");
        titleLbl.setStyle(
                "-fx-font-family: 'Montserrat', sans-serif; -fx-font-size: 18px; -fx-font-weight: 800; -fx-text-fill: #FFFFFF;");

        Label subtitleLbl = new Label("Quản lý và ghi nhận các dịch vụ khách sử dụng trong quá trình lưu trú");
        subtitleLbl.setStyle("-fx-font-family: 'Inter', sans-serif; -fx-font-size: 12px; -fx-text-fill: #8C9CB2;");
        titleBox.getChildren().addAll(titleLbl, subtitleLbl);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addBtn = new Button("Thêm dịch vụ phòng");
        addBtn.getStyleClass().add("btn-gold");
        addBtn.setGraphic(IconUtils.icon("plus", 12, Color.web("#0A0D14")));
        addBtn.setGraphicTextGap(8);

        headerRow.getChildren().addAll(titleBox, spacer, addBtn);

        // ── Toolbar: Filter & Search ───────────────────────────────────────────
        TextField searchField = new TextField();
        searchField.setPromptText("Từ khóa (phòng, khách, DV)...");
        searchField.setPrefWidth(240);

        ComboBox<RoomOption> roomFilter = new ComboBox<>();
        roomFilter.setPromptText("Tất cả phòng");
        roomFilter.setPrefWidth(140);

        ComboBox<ServiceOption> serviceFilter = new ComboBox<>();
        serviceFilter.setPromptText("Tất cả dịch vụ");
        serviceFilter.setPrefWidth(160);

        ComboBox<BookingOption> bookingFilter = new ComboBox<>();
        bookingFilter.setPromptText("Tất cả đơn đặt");
        bookingFilter.setPrefWidth(180);

        TextField minPriceField = new TextField();
        minPriceField.setPromptText("Tiền từ (đ)");
        minPriceField.setPrefWidth(110);

        Label rangeDash = new Label("—");
        rangeDash.setStyle("-fx-text-fill: #94A3B8; -fx-font-weight: 700;");

        TextField maxPriceField = new TextField();
        maxPriceField.setPromptText("Tiền đến (đ)");
        maxPriceField.setPrefWidth(110);

        Button searchBtn = new Button("Tìm kiếm");
        searchBtn.getStyleClass().add("btn-outline");
        searchBtn.setGraphic(IconUtils.icon("search", 13, Color.web("#F59E0B")));
        searchBtn.setGraphicTextGap(6);

        Button refreshBtn = new Button("Làm mới");
        refreshBtn.getStyleClass().add("btn-outline");
        refreshBtn.setGraphic(IconUtils.icon("refresh", 13, Color.web("#94A3B8")));
        refreshBtn.setGraphicTextGap(6);

        ComboBox<String> sortOrder = new ComboBox<>();
        sortOrder.getItems().addAll("STT giảm dần", "STT tăng dần");
        sortOrder.setValue("STT giảm dần");

        HBox toolbar = new HBox(8, searchField, roomFilter, serviceFilter, bookingFilter, minPriceField, rangeDash,
                maxPriceField, searchBtn, refreshBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        // ── Table ─────────────────────────────────────────────────────────────
        TableView<BookingServiceDetail> table = new TableView<>();
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("Chưa có bản ghi dịch vụ phòng nào"));
        VBox.setVgrow(table, Priority.ALWAYS);

        ObservableList<BookingServiceDetail> masterData = FXCollections.observableArrayList();
        table.setItems(masterData);

        // ── Pagination Footer Controls (Chuẩn PaginationHelper thống nhất giao diện)
        // ──
        PaginationHelper.PaginationBar paginationBar = new PaginationHelper.PaginationBar("dịch vụ phòng");

        // ── Load rooms into filter ComboBox ────────────────────────────────────
        Runnable loadRooms = () -> Util.runAsync(ApiService::rooms, list -> {
            roomFilter.getItems().clear();
            roomFilter.getItems().add(new RoomOption(null, "Tất cả phòng"));
            for (Room r : list) {
                if (r.number != null) {
                    roomFilter.getItems().add(new RoomOption(r.id, "Phòng " + r.number));
                }
            }
            if (!roomFilter.getItems().isEmpty()) {
                roomFilter.setValue(roomFilter.getItems().get(0));
            }
        });
        loadRooms.run();

        // ── Load services into filter ComboBox ─────────────────────────────────
        Runnable loadServices = () -> Util.runAsync(ApiService::services, list -> {
            serviceFilter.getItems().clear();
            serviceFilter.getItems().add(new ServiceOption(null, "Tất cả dịch vụ", BigDecimal.ZERO, "Tất cả dịch vụ"));
            for (ServiceItem s : list) {
                serviceFilter.getItems()
                        .add(new ServiceOption(s.id, s.name, s.price, s.name != null ? s.name : "DV #" + s.id));
            }
            if (!serviceFilter.getItems().isEmpty()) {
                serviceFilter.setValue(serviceFilter.getItems().get(0));
            }
        });
        loadServices.run();

        // ── Load bookings into filter ComboBox ─────────────────────────────────
        Runnable loadBookings = () -> Util.runAsync(ApiService::bookings, list -> {
            bookingFilter.getItems().clear();
            bookingFilter.getItems().add(new BookingOption(null, "Tất cả đơn đặt phòng"));
            for (Booking b : list) {
                String label = (b.room != null ? "Phòng " + b.room.number : "Đơn #" + b.id)
                        + (b.customer != null ? " - " + b.customer.fullName : "")
                        + " (" + (b.status != null ? b.status : "") + ")";
                bookingFilter.getItems().add(new BookingOption(b.id, label));
            }
            if (!bookingFilter.getItems().isEmpty()) {
                bookingFilter.setValue(bookingFilter.getItems().get(0));
            }
        });
        loadBookings.run();

        // ── Reload Table Data from Backend Search API ──────────────────────────
        final Runnable[] reloadRef = new Runnable[1];
        reloadRef[0] = () -> {
            String q = searchField.getText() == null ? "" : searchField.getText().trim();
            Long selRoomId = (roomFilter.getValue() != null) ? roomFilter.getValue().roomId : null;
            Long selServiceId = (serviceFilter.getValue() != null) ? serviceFilter.getValue().serviceId : null;
            Long selBookingId = (bookingFilter.getValue() != null) ? bookingFilter.getValue().bookingId : null;

            BigDecimal minVal = null;
            if (minPriceField.getText() != null && !minPriceField.getText().trim().isEmpty()) {
                try {
                    minVal = new BigDecimal(minPriceField.getText().trim().replaceAll("[^0-9.]", ""));
                } catch (Exception ignored) {
                }
            }

            BigDecimal maxVal = null;
            if (maxPriceField.getText() != null && !maxPriceField.getText().trim().isEmpty()) {
                try {
                    maxVal = new BigDecimal(maxPriceField.getText().trim().replaceAll("[^0-9.]", ""));
                } catch (Exception ignored) {
                }
            }

            final BigDecimal fMin = minVal;
            final BigDecimal fMax = maxVal;

            String sDir = "STT tăng dần".equals(sortOrder.getValue()) ? "asc" : "desc";
            Util.runAsync(() -> ApiService.bookingServiceDetailsPage(
                    currentPage, pageSize, q, selBookingId, selRoomId, selServiceId, fMin, fMax, sDir), page -> {
                        totalElements = page.totalElements;
                        totalPages = Math.max(1, page.totalPages);
                        currentPage = Math.max(1, Math.min(page.pageNo, totalPages));
                        masterData.setAll(page.getContent() != null ? page.getContent() : List.of());

                        paginationBar.update(currentPage, pageSize, totalElements, p -> {
                            currentPage = p;
                            reloadRef[0].run();
                        });
                    });
        };
        Runnable reload = () -> reloadRef[0].run();
        Runnable doSearch = () -> {
            currentPage = 1;
            reload.run();
        };

        // Bắt buộc nhấn Tìm kiếm hoặc Enter mới truy vấn xuống backend
        searchBtn.setOnAction(e -> doSearch.run());
        searchField.setOnAction(e -> doSearch.run());
        minPriceField.setOnAction(e -> doSearch.run());
        maxPriceField.setOnAction(e -> doSearch.run());

        paginationBar.getPageSizeCombo().setOnAction(e -> {
            Integer selectedSize = paginationBar.getPageSizeCombo().getValue();
            if (selectedSize != null && selectedSize != pageSize) {
                pageSize = selectedSize;
                currentPage = 1;
                reload.run();
            }
        });

        refreshBtn.setOnAction(e -> {
            searchField.clear();
            minPriceField.clear();
            maxPriceField.clear();
            if (!roomFilter.getItems().isEmpty())
                roomFilter.setValue(roomFilter.getItems().get(0));
            if (!serviceFilter.getItems().isEmpty())
                serviceFilter.setValue(serviceFilter.getItems().get(0));
            if (!bookingFilter.getItems().isEmpty())
                bookingFilter.setValue(bookingFilter.getItems().get(0));
            loadRooms.run();
            loadServices.run();
            loadBookings.run();
            doSearch.run();
        });

        // ── Columns Definition ────────────────────────────────────────────────
        TableColumn<BookingServiceDetail, String> idCol = new TableColumn<>();
        idCol.setMinWidth(80);
        idCol.setMaxWidth(98);
        Label idHeader = new Label("STT ▼");
        idHeader.setStyle(
                "-fx-alignment: CENTER-LEFT; -fx-font-family: 'Montserrat', sans-serif; -fx-font-weight: 700; -fx-cursor: hand; -fx-text-fill: #94A3B8;");
        idCol.setGraphic(idHeader);
        idCol.setSortable(false);
        Util.setupSequentialSttColumn(
                idCol,
                () -> currentPage,
                () -> pageSize,
                "-fx-alignment: CENTER-LEFT; -fx-font-family: 'Montserrat', sans-serif; -fx-font-weight: 700; -fx-text-fill: #94A3B8;",
                Pos.CENTER_LEFT);

        idHeader.setOnMouseClicked(e -> {
            if ("STT giảm dần".equals(sortOrder.getValue())) {
                sortOrder.setValue("STT tăng dần");
            } else {
                sortOrder.setValue("STT giảm dần");
            }
        });
        sortOrder.valueProperty().addListener((obs, oldV, newV) -> {
            idHeader.setText("STT " + ("STT giảm dần".equals(newV) ? "▼" : "▲"));
            doSearch.run();
        });

        TableColumn<BookingServiceDetail, String> timeCol = new TableColumn<>("THỜI GIAN SỬ DỤNG");
        timeCol.setMinWidth(175);
        timeCol.setPrefWidth(185);
        timeCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().usedAt != null && !d.getValue().usedAt.isBlank() ? d.getValue().usedAt : "—"));
        timeCol.setStyle("-fx-alignment: CENTER; -fx-text-fill: #94A3B8; -fx-font-size: 12px;");

        TableColumn<BookingServiceDetail, String> custCol = new TableColumn<>("TÊN KHÁCH");
        custCol.setMinWidth(170);
        custCol.setPrefWidth(195);
        custCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().customerName != null && !d.getValue().customerName.isBlank() ? d.getValue().customerName
                        : "—"));
        custCol.setStyle("-fx-alignment: CENTER-LEFT; -fx-font-weight: 600; -fx-text-fill: #F1F5F9;");

        TableColumn<BookingServiceDetail, String> roomCol = new TableColumn<>("PHÒNG");
        roomCol.setMinWidth(115);
        roomCol.setPrefWidth(125);
        roomCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().roomNumber != null && !d.getValue().roomNumber.isBlank()
                        ? "Phòng " + d.getValue().roomNumber
                        : "—"));
        roomCol.setStyle(
                "-fx-alignment: CENTER-LEFT; -fx-font-family: 'Montserrat', sans-serif; -fx-font-weight: 800; -fx-text-fill: #FCD34D;");

        TableColumn<BookingServiceDetail, String> serviceCol = new TableColumn<>("DỊCH VỤ");
        serviceCol.setMinWidth(175);
        serviceCol.setPrefWidth(195);
        serviceCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().serviceName != null && !d.getValue().serviceName.isBlank() ? d.getValue().serviceName
                        : "—"));
        serviceCol.setStyle("-fx-alignment: CENTER-LEFT; -fx-font-weight: 700; -fx-text-fill: #38BDF8;");

        TableColumn<BookingServiceDetail, String> qtyCol = new TableColumn<>("SL");
        qtyCol.setMinWidth(70);
        qtyCol.setPrefWidth(80);
        qtyCol.setMaxWidth(95);
        qtyCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().quantity != null ? String.valueOf(d.getValue().quantity) : "1"));
        qtyCol.setStyle("-fx-alignment: CENTER; -fx-font-weight: 700; -fx-text-fill: #F1F5F9;");

        TableColumn<BookingServiceDetail, String> priceCol = new TableColumn<>("ĐƠN GIÁ");
        priceCol.setMinWidth(130);
        priceCol.setPrefWidth(145);
        priceCol.setCellValueFactory(d -> new SimpleStringProperty(
                (d.getValue().unitPrice != null ? CURRENCY_FMT.format(d.getValue().unitPrice) : "0") + " đ"));
        priceCol.setStyle("-fx-alignment: CENTER-RIGHT; -fx-text-fill: #E2E8F0;");

        TableColumn<BookingServiceDetail, String> totalCol = new TableColumn<>("THÀNH TIỀN");
        totalCol.setMinWidth(140);
        totalCol.setPrefWidth(155);
        totalCol.setCellValueFactory(d -> new SimpleStringProperty(
                (d.getValue().totalPrice != null ? CURRENCY_FMT.format(d.getValue().totalPrice) : "0") + " đ"));
        totalCol.setStyle(
                "-fx-alignment: CENTER-RIGHT; -fx-font-family: 'Montserrat', sans-serif; -fx-font-weight: 800; -fx-text-fill: #F59E0B;");

        TableColumn<BookingServiceDetail, Void> actionCol = new TableColumn<>("THAO TÁC");
        actionCol.setMinWidth(175);
        actionCol.setPrefWidth(185);
        actionCol.setMaxWidth(205);
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button("Sửa");
            private final Button delBtn = new Button("Xóa");
            private final HBox box = new HBox(8, editBtn, delBtn);

            {
                editBtn.getStyleClass().add("btn-action-edit");
                editBtn.setGraphic(IconUtils.icon("edit", 11, Color.WHITE));
                editBtn.setGraphicTextGap(5);
                editBtn.setMinWidth(65);
                editBtn.setStyle("-fx-padding: 4 9; -fx-font-size: 12px; -fx-font-weight: 600; -fx-min-width: 65px;");

                delBtn.getStyleClass().add("btn-danger");
                delBtn.setGraphic(IconUtils.icon("trash", 11, Color.WHITE));
                delBtn.setGraphicTextGap(5);
                delBtn.setMinWidth(65);
                delBtn.setStyle("-fx-padding: 4 9; -fx-font-size: 12px; -fx-font-weight: 600; -fx-min-width: 65px;");

                box.setAlignment(Pos.CENTER_LEFT);
                setAlignment(Pos.CENTER_LEFT);

                editBtn.setOnAction(e -> {
                    BookingServiceDetail item = getTableView().getItems().get(getIndex());
                    openEditDialog(item, reload);
                });

                delBtn.setOnAction(e -> {
                    BookingServiceDetail item = getTableView().getItems().get(getIndex());
                    Util.confirmDelete(
                            "Xác nhận xóa dịch vụ phòng",
                            "Xác nhận xóa dịch vụ \"" + item.serviceName + "\"?",
                            "Bạn có chắc chắn muốn xóa dịch vụ \"" + item.serviceName + "\" khỏi phòng "
                                    + item.roomNumber + " không?",
                            () -> Util.runAsyncVoid(() -> ApiService.deleteBookingServiceDetail(item.id), reload));
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                } else {
                    setGraphic(box);
                }
            }
        });

        table.getColumns().addAll(idCol, timeCol, custCol, roomCol, serviceCol, qtyCol, priceCol, totalCol, actionCol);

        addBtn.setOnAction(e -> openAddDialog(
                bookingFilter.getValue() != null ? bookingFilter.getValue().bookingId : null, reload));

        // Load ban đầu
        reload.run();

        card.getChildren().addAll(headerRow, toolbar, table, paginationBar);
        root.setCenter(card);
        return root;
    }

    // ── Dialog Thêm Nhiều Dịch vụ theo phong cách Grab (Dynamic Rows) ──────────
    public static void openAddDialog(Long defaultBookingId, Runnable reload) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Thêm dịch vụ phòng");
        dialog.setHeaderText("Chọn phòng đang lưu trú và thêm một hoặc nhiều dịch vụ");
        try {
            dialog.getDialogPane().getStylesheets().add(
                    BookingServiceDetailsView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
        } catch (Exception ignored) {
        }

        // 1. Chọn phòng đang lưu trú trong card nổi bật
        VBox bookingCard = Util.createSectionCard("1. PHÒNG ĐANG LƯU TRÚ", "#38BDF8");
        Label bookingLbl = new Label("Phòng / Đơn lưu trú (*)");
        bookingLbl.setStyle("-fx-font-weight: 700; -fx-text-fill: #E2E8F0; -fx-font-size: 13px;");
        bookingLbl.setMinWidth(Region.USE_PREF_SIZE);

        ComboBox<BookingOption> bookingBox = new ComboBox<>();
        bookingBox.setPromptText("— Chọn phòng đang lưu trú (Đang ở) —");
        bookingBox.setMaxWidth(Double.MAX_VALUE);

        Label bookingWarningLbl = new Label();
        bookingWarningLbl.setWrapText(true);
        bookingWarningLbl.setVisible(false);
        bookingWarningLbl.setManaged(false);
        bookingWarningLbl.setStyle(
                "-fx-background-color: rgba(245, 158, 11, 0.14); -fx-text-fill: #FBBF24; " +
                        "-fx-border-color: rgba(245, 158, 11, 0.45); -fx-border-radius: 8; -fx-background-radius: 8; " +
                        "-fx-padding: 10 14; -fx-font-size: 12.5px; -fx-font-weight: 600;");

        bookingCard.getChildren().addAll(bookingLbl, bookingBox, bookingWarningLbl);
        VBox bookingSection = bookingCard;

        // 2. Tiêu đề danh sách dịch vụ + nút dấu cộng (+) thêm dòng bên dưới kiểu Grab
        Label listTitleLbl = new Label("Dịch vụ sử dụng tại phòng (*)");
        listTitleLbl.setStyle("-fx-font-weight: 800; -fx-text-fill: #F8FAFC; -fx-font-size: 13.5px;");
        listTitleLbl.setMinWidth(Region.USE_PREF_SIZE);

        Label rowCountPill = new Label("1 dịch vụ");
        rowCountPill.setStyle(
                "-fx-background-color: rgba(56, 189, 248, 0.14); -fx-text-fill: #38BDF8; " +
                        "-fx-border-color: rgba(56, 189, 248, 0.35); -fx-border-radius: 10; -fx-background-radius: 10; "
                        +
                        "-fx-padding: 2 10; -fx-font-size: 11.5px; -fx-font-weight: 700;");
        rowCountPill.setMinWidth(Region.USE_PREF_SIZE);

        Region midSpacer = new Region();
        HBox.setHgrow(midSpacer, Priority.ALWAYS);

        Button addRowBtn = new Button("Thêm dịch vụ");
        addRowBtn.setGraphic(IconUtils.icon("plus", 12, Color.web("#0A0D14")));
        addRowBtn.setGraphicTextGap(6);
        addRowBtn.getStyleClass().add("btn-gold");
        addRowBtn.setStyle("-fx-padding: 6 14; -fx-font-size: 12.5px; -fx-font-weight: 800; -fx-cursor: hand;");
        addRowBtn.setMinWidth(Region.USE_PREF_SIZE);

        HBox listHeaderRow = new HBox(10, listTitleLbl, rowCountPill, midSpacer, addRowBtn);
        listHeaderRow.setAlignment(Pos.CENTER_LEFT);

        // 3. Container chứa các dòng nhập liệu dịch vụ động
        VBox rowsContainer = new VBox(10);
        List<ServiceOption> availableServices = new ArrayList<>();
        List<GrabServiceRow> activeRows = new ArrayList<>();

        Label totalCountLbl = new Label("Tổng: 1 dòng dịch vụ · SL: 1");
        totalCountLbl.setStyle("-fx-font-size: 12.5px; -fx-font-weight: 600; -fx-text-fill: #94A3B8;");
        totalCountLbl.setMinWidth(Region.USE_PREF_SIZE);

        Label grandTotalLbl = new Label("0 đ");
        grandTotalLbl.setStyle(
                "-fx-font-family: 'Montserrat', sans-serif; -fx-font-size: 17px; -fx-font-weight: 800; -fx-text-fill: #F59E0B;");
        grandTotalLbl.setMinWidth(Region.USE_PREF_SIZE);

        Runnable[] recalcAllHolder = new Runnable[1];
        recalcAllHolder[0] = () -> {
            int chosenLines = 0;
            int totalQty = 0;
            BigDecimal grandTotal = BigDecimal.ZERO;
            for (int i = 0; i < activeRows.size(); i++) {
                GrabServiceRow row = activeRows.get(i);
                row.indexBadge.setText("#" + (i + 1));
                row.removeBtn.setDisable(activeRows.size() <= 1);
                ServiceOption sel = row.serviceCombo.getValue();
                int qty = row.qtyControl.getQuantity();
                BigDecimal unitPrice = (sel != null && sel.price != null) ? sel.price : BigDecimal.ZERO;
                BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(qty));
                row.unitPriceLbl
                        .setText("Đơn giá: " + (sel != null ? CURRENCY_FMT.format(unitPrice) + " đ" : "Chưa chọn"));
                row.lineTotalLbl.setText("Thành tiền: " + CURRENCY_FMT.format(lineTotal) + " đ");
                if (sel != null && sel.serviceId != null) {
                    chosenLines++;
                    totalQty += qty;
                    grandTotal = grandTotal.add(lineTotal);
                }
            }
            rowCountPill.setText(activeRows.size() + " dòng");
            totalCountLbl
                    .setText("Đã chọn " + chosenLines + "/" + activeRows.size() + " dịch vụ · Tổng SL: " + totalQty);
            grandTotalLbl.setText(CURRENCY_FMT.format(grandTotal) + " đ");
        };

        Runnable appendServiceRow = () -> {
            GrabServiceRow row = createGrabServiceRow(availableServices, () -> recalcAllHolder[0].run(), r -> {
                if (activeRows.size() <= 1) {
                    return;
                }
                activeRows.remove(r);
                rowsContainer.getChildren().remove(r.card);
                recalcAllHolder[0].run();
            });
            activeRows.add(row);
            rowsContainer.getChildren().add(row.card);
            recalcAllHolder[0].run();
        };

        // Tạo sẵn 1 dòng nhập đầu tiên ngay khi mở form
        appendServiceRow.run();

        addRowBtn.setOnAction(e -> appendServiceRow.run());

        // 4. Nạp danh sách phòng ĐANG LƯU TRÚ (DANG_O)
        Util.runAsync(ApiService::bookings, bookings -> {
            boolean requestedNotStaying = false;
            for (Booking b : bookings) {
                boolean isStaying = "DANG_O".equalsIgnoreCase(b.status) || "DANG_SU_DUNG".equalsIgnoreCase(b.status);
                if (!isStaying) {
                    if (defaultBookingId != null && defaultBookingId.equals(b.id)) {
                        requestedNotStaying = true;
                    }
                    continue;
                }
                String label = (b.room != null ? "Phòng " + b.room.number : "Đơn #" + b.id)
                        + (b.customer != null ? " — " + b.customer.fullName : "")
                        + " (Đang lưu trú)";
                BookingOption opt = new BookingOption(b.id, label);
                bookingBox.getItems().add(opt);
                if (defaultBookingId != null && defaultBookingId.equals(b.id)) {
                    bookingBox.setValue(opt);
                }
            }
            if (bookingBox.getValue() == null && !bookingBox.getItems().isEmpty()) {
                bookingBox.setValue(bookingBox.getItems().get(0));
            }
            if (bookingBox.getItems().isEmpty()) {
                bookingWarningLbl.setText(
                        "Lưu ý: Hiện chưa có phòng nào đang lưu trú (Đang ở). Vui lòng Nhận phòng cho khách trước khi ghi nhận dịch vụ.");
                bookingWarningLbl.setVisible(true);
                bookingWarningLbl.setManaged(true);
            } else if (requestedNotStaying) {
                bookingWarningLbl.setText(
                        "Lưu ý: Đơn bạn chọn trước đó chưa nhận phòng nên không thể ghi nhận dịch vụ. Đã chuyển sang danh sách phòng đang lưu trú.");
                bookingWarningLbl.setVisible(true);
                bookingWarningLbl.setManaged(true);
            }
        });

        // 5. Nạp danh mục dịch vụ đang phục vụ vào tất cả các dòng
        Util.runAsync(ApiService::services, services -> {
            availableServices.clear();
            for (ServiceItem s : services) {
                if (!s.active)
                    continue;
                String label = s.name + " (" + CURRENCY_FMT.format(s.price != null ? s.price : BigDecimal.ZERO) + " đ)";
                availableServices.add(new ServiceOption(s.id, s.name, s.price, label));
            }
            for (GrabServiceRow row : activeRows) {
                ServiceOption cur = row.serviceCombo.getValue();
                row.serviceCombo.getItems().setAll(availableServices);
                if (cur != null) {
                    row.serviceCombo.setValue(cur);
                }
            }
            recalcAllHolder[0].run();
        });

        // 6. Thanh tổng tiền tạm tính nổi bật ở đáy form
        Label grandTitleLbl = new Label("TỔNG CỘNG TẠM TÍNH");
        grandTitleLbl.setStyle("-fx-font-size: 12px; -fx-font-weight: 800; -fx-text-fill: #CBD5E1;");
        grandTitleLbl.setMinWidth(Region.USE_PREF_SIZE);

        VBox totalLeftBox = new VBox(2, grandTitleLbl, totalCountLbl);
        Region sumSpacer = new Region();
        HBox.setHgrow(sumSpacer, Priority.ALWAYS);

        HBox summaryCard = new HBox(12, totalLeftBox, sumSpacer, grandTotalLbl);
        summaryCard.setAlignment(Pos.CENTER_LEFT);
        summaryCard.setPadding(new Insets(12, 16, 12, 16));
        summaryCard.setStyle(
                "-fx-background-color: #0F172A; -fx-border-color: rgba(245, 158, 11, 0.45); " +
                        "-fx-border-radius: 10; -fx-background-radius: 10;");

        Label mergeHintLbl = new Label(
                "Mẹo: Bấm '+ Thêm dịch vụ' để thêm nhiều dòng món khác nhau; nếu chọn trùng dịch vụ, hệ thống tự cộng dồn số lượng.");
        mergeHintLbl.setWrapText(true);
        mergeHintLbl.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11.5px;");

        VBox contentBox = new VBox(14,
                bookingSection,
                listHeaderRow,
                rowsContainer,
                mergeHintLbl,
                summaryCard);
        contentBox.setPadding(new Insets(18, 22, 18, 22));
        contentBox.setPrefWidth(720);
        contentBox.setMinWidth(680);

        Util.setScrollableContent(dialog, contentBox, 600);
        ButtonType saveBtnType = new ButtonType("Xác nhận thêm", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelBtnType = new ButtonType("Hủy bỏ", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtnType, cancelBtnType);

        Button saveBtn = (Button) dialog.getDialogPane().lookupButton(saveBtnType);
        if (saveBtn != null) {
            saveBtn.getStyleClass().add("btn-gold");
            saveBtn.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
                BookingOption bOpt = bookingBox.getValue();
                if (bOpt == null || bOpt.bookingId == null) {
                    Util.error("Vui lòng chọn phòng đang lưu trú để thêm dịch vụ.");
                    ev.consume();
                    return;
                }
                if (activeRows.isEmpty()) {
                    Util.error("Vui lòng chọn ít nhất 1 dịch vụ.");
                    ev.consume();
                    return;
                }
                for (GrabServiceRow row : activeRows) {
                    ServiceOption sOpt = row.serviceCombo.getValue();
                    if (sOpt == null || sOpt.serviceId == null) {
                        Util.error("Vui lòng chọn dịch vụ cho dòng " + row.indexBadge.getText()
                                + " hoặc bấm xóa dòng trống.");
                        ev.consume();
                        return;
                    }
                }
            });
        }

        dialog.setResultConverter(bt -> {
            if (bt == saveBtnType) {
                BookingOption bOpt = bookingBox.getValue();
                List<Map<String, Object>> payloadItems = new ArrayList<>();
                for (GrabServiceRow row : activeRows) {
                    ServiceOption sOpt = row.serviceCombo.getValue();
                    int qty = row.qtyControl.commitAndGet();
                    Map<String, Object> itemMap = new HashMap<>();
                    itemMap.put("serviceId", sOpt.serviceId);
                    itemMap.put("quantity", qty);
                    payloadItems.add(itemMap);
                }

                Util.runAsync(() -> ApiService.createBookingServiceDetailsBatch(bOpt.bookingId, payloadItems), res -> {
                    if (reload != null)
                        reload.run();
                });
            }
            return null;
        });

        dialog.showAndWait();
    }

    // ── Dialog Sửa Dịch vụ phòng (Chuẩn card PMS gọn đẹp, cho đổi món hoặc sửa SL)
    // ──
    private static void openEditDialog(BookingServiceDetail item, Runnable reload) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Cập nhật dịch vụ phòng");
        try {
            dialog.getDialogPane().getStylesheets().add(
                    BookingServiceDetailsView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
        } catch (Exception ignored) {
        }
        dialog.getDialogPane().setStyle("-fx-background-color: #0A0D14;");

        String roomDisplay = "Phòng " + (item.roomNumber != null ? item.roomNumber : "—")
                + (item.customerName != null && !item.customerName.isBlank() ? " — " + item.customerName : "");
        HBox banner = Util.createDialogTopBanner(
                "Cập nhật dịch vụ sử dụng tại phòng",
                "Chi tiết #" + (item.id != null ? item.id : "—"),
                "#38BDF8");

        // Card 1: Thông tin phòng đang lưu trú (Viền Xanh Cyan)
        VBox stayCard = Util.createSectionCard("1. THÔNG TIN PHÒNG LƯU TRÚ", "#38BDF8");
        Label roomValLbl = new Label(roomDisplay);
        roomValLbl.setStyle("-fx-font-weight: 800; -fx-text-fill: #FFFFFF; -fx-font-size: 14px;");
        String usedAtText = (item.usedAt != null && !item.usedAt.isBlank()) ? item.usedAt : "Vừa ghi nhận";
        Label usedAtLbl = new Label("Thời gian ghi nhận: " + usedAtText);
        usedAtLbl.setStyle("-fx-font-size: 12.5px; -fx-font-weight: 600; -fx-text-fill: #94A3B8;");
        stayCard.getChildren().addAll(roomValLbl, usedAtLbl);

        // Card 2: Dịch vụ & Số lượng (Viền Tím Violet)
        VBox serviceCard = Util.createSectionCard("2. DỊCH VỤ & SỐ LƯỢNG SỬ DỤNG", "#A78BFA");

        ServiceOption initialService = new ServiceOption(
                item.serviceId,
                item.serviceName != null ? item.serviceName : "Dịch vụ",
                item.unitPrice != null ? item.unitPrice : BigDecimal.ZERO,
                (item.serviceName != null ? item.serviceName : "Dịch vụ") + " ("
                        + CURRENCY_FMT.format(item.unitPrice != null ? item.unitPrice : BigDecimal.ZERO) + " đ)");

        ComboBox<ServiceOption> serviceBox = new ComboBox<>();
        serviceBox.getItems().add(initialService);
        serviceBox.setValue(initialService);
        serviceBox.setMaxWidth(Double.MAX_VALUE);

        TextField priceField = new TextField(
                CURRENCY_FMT.format(initialService.price != null ? initialService.price : BigDecimal.ZERO) + " ₫");
        priceField.setEditable(false);
        priceField.setFocusTraversable(false);
        priceField.setStyle(
                "-fx-background-color: #0B101A; -fx-border-color: rgba(148, 163, 184, 0.35); " +
                        "-fx-text-fill: #38BDF8; -fx-font-weight: 800; -fx-font-size: 13.5px;");

        Label formulaSubLbl = new Label();
        formulaSubLbl.setStyle("-fx-font-size: 12.5px; -fx-font-weight: 600; -fx-text-fill: #CBD5E1;");
        Label totalCalcLabel = new Label();
        totalCalcLabel.setStyle(
                "-fx-font-family: 'Montserrat', sans-serif; -fx-font-size: 18px; -fx-font-weight: 800; -fx-text-fill: #F59E0B;");
        totalCalcLabel.setMinWidth(Region.USE_PREF_SIZE);

        final QuantityStepper[] stepperRef = new QuantityStepper[1];
        Runnable updateSummary = () -> {
            ServiceOption sel = serviceBox.getValue() != null ? serviceBox.getValue() : initialService;
            BigDecimal uPrice = sel.price != null ? sel.price : BigDecimal.ZERO;
            int qty = stepperRef[0] != null ? stepperRef[0].getQuantity() : 1;
            BigDecimal lineTotal = uPrice.multiply(BigDecimal.valueOf(qty));
            priceField.setText(CURRENCY_FMT.format(uPrice) + " ₫");
            formulaSubLbl.setText(qty + " × " + CURRENCY_FMT.format(uPrice) + " đ");
            totalCalcLabel.setText(CURRENCY_FMT.format(lineTotal) + " ₫");
        };

        QuantityStepper qtyStepper = createQuantityStepper(item.quantity != null ? item.quantity : 1, 1, 999,
                q -> updateSummary.run());
        stepperRef[0] = qtyStepper;
        serviceBox.setOnAction(e -> updateSummary.run());
        updateSummary.run();

        Util.runAsync(ApiService::services, services -> {
            List<ServiceOption> opts = new ArrayList<>();
            ServiceOption match = null;
            for (ServiceItem s : services) {
                if (!s.active && (item.serviceId == null || !item.serviceId.equals(s.id))) {
                    continue;
                }
                BigDecimal p = (item.serviceId != null && item.serviceId.equals(s.id) && item.unitPrice != null)
                        ? item.unitPrice
                        : (s.price != null ? s.price : BigDecimal.ZERO);
                ServiceOption opt = new ServiceOption(s.id, s.name, p,
                        s.name + " (" + CURRENCY_FMT.format(p) + " đ)");
                opts.add(opt);
                if (item.serviceId != null && item.serviceId.equals(s.id)) {
                    match = opt;
                }
            }
            if (!opts.isEmpty()) {
                serviceBox.getItems().setAll(opts);
                serviceBox.setValue(match != null ? match : initialService);
                updateSummary.run();
            }
        });

        VBox serviceFieldBox = new VBox(5, mutedHeader("Dịch vụ sử dụng (*)"), serviceBox);
        VBox priceBox = new VBox(5, mutedHeader("Đơn giá niêm yết"), priceField);
        HBox.setHgrow(priceBox, Priority.ALWAYS);
        VBox qtyBox = new VBox(5, mutedHeader("Số lượng (*)"), qtyStepper.container);
        qtyBox.setMinWidth(Region.USE_PREF_SIZE);

        HBox priceQtyRow = new HBox(14, priceBox, qtyBox);
        priceQtyRow.setAlignment(Pos.BOTTOM_LEFT);
        serviceCard.getChildren().addAll(serviceFieldBox, priceQtyRow);

        // Card 3: Tạm tính thành tiền (Viền Vàng Gold)
        VBox totalCard = Util.createSectionCard("3. TẠM TÍNH THÀNH TIỀN", "#F59E0B");
        HBox totalRow = new HBox(12, formulaSubLbl, new Region(), totalCalcLabel);
        HBox.setHgrow(totalRow.getChildren().get(1), Priority.ALWAYS);
        totalRow.setAlignment(Pos.CENTER_LEFT);
        totalCard.getChildren().add(totalRow);

        VBox content = new VBox(12, banner, stayCard, serviceCard, totalCard);
        content.setPadding(new Insets(16, 20, 14, 20));
        content.setPrefWidth(520);

        Util.setScrollableContent(dialog, content, 520);
        ButtonType saveBtnType = new ButtonType("Lưu thay đổi", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelBtnType = new ButtonType("Hủy bỏ", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(cancelBtnType, saveBtnType);

        Button saveBtn = (Button) dialog.getDialogPane().lookupButton(saveBtnType);
        if (saveBtn != null) {
            saveBtn.getStyleClass().add("btn-gold");
            saveBtn.setMinWidth(Region.USE_PREF_SIZE);
            saveBtn.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
                ServiceOption sel = serviceBox.getValue() != null ? serviceBox.getValue() : initialService;
                if (sel == null || sel.serviceId == null) {
                    Util.error("Vui lòng chọn dịch vụ.");
                    ev.consume();
                }
            });
        }
        Button cancelBtn = (Button) dialog.getDialogPane().lookupButton(cancelBtnType);
        if (cancelBtn != null) {
            cancelBtn.setMinWidth(Region.USE_PREF_SIZE);
        }

        dialog.setResultConverter(bt -> {
            if (bt == saveBtnType) {
                ServiceOption sel = serviceBox.getValue() != null ? serviceBox.getValue() : initialService;
                int q = qtyStepper.commitAndGet();
                BigDecimal finalUnitPrice = sel.price != null ? sel.price : BigDecimal.ZERO;
                Util.runAsync(() -> ApiService.updateBookingServiceDetail(item.id, item.bookingId, sel.serviceId, q,
                        finalUnitPrice), res -> {
                            if (reload != null)
                                reload.run();
                        });
            }
            return null;
        });

        dialog.showAndWait();
    }

    private static Label mutedHeader(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 11.5px; -fx-font-weight: 600; -fx-text-fill: #94A3B8;");
        return l;
    }

    private static GrabServiceRow createGrabServiceRow(
            List<ServiceOption> availableServices,
            Runnable onChange,
            java.util.function.Consumer<GrabServiceRow> onRemove) {

        Label indexBadge = new Label("#1");
        indexBadge.setStyle(
                "-fx-background-color: rgba(245, 158, 11, 0.16); -fx-text-fill: #FBBF24; " +
                        "-fx-border-color: rgba(245, 158, 11, 0.4); -fx-border-radius: 6; -fx-background-radius: 6; " +
                        "-fx-padding: 6 10; -fx-font-size: 12px; -fx-font-weight: 800;");
        indexBadge.setMinWidth(Region.USE_PREF_SIZE);

        ComboBox<ServiceOption> serviceCombo = new ComboBox<>();
        serviceCombo.setPromptText("— Chọn dịch vụ —");
        serviceCombo.getItems().setAll(availableServices);
        serviceCombo.setMaxWidth(Double.MAX_VALUE);
        serviceCombo.setMinWidth(300);
        HBox.setHgrow(serviceCombo, Priority.ALWAYS);

        QuantityStepper qtyControl = createQuantityStepper(1, 1, 999, q -> onChange.run());

        Button removeBtn = new Button();
        removeBtn.setGraphic(IconUtils.icon("trash", 12, Color.WHITE));
        removeBtn.getStyleClass().add("btn-danger");
        removeBtn.setStyle("-fx-padding: 7 10; -fx-cursor: hand;");
        removeBtn.setMinSize(36, 34);
        removeBtn.setTooltip(new Tooltip("Xóa dòng dịch vụ này"));

        HBox topRow = new HBox(10, indexBadge, serviceCombo, qtyControl.container, removeBtn);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label unitPriceLbl = new Label("Đơn giá: Chưa chọn");
        unitPriceLbl.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #94A3B8;");
        unitPriceLbl.setMinWidth(Region.USE_PREF_SIZE);

        Region footSpacer = new Region();
        HBox.setHgrow(footSpacer, Priority.ALWAYS);

        Label lineTotalLbl = new Label("Thành tiền: 0 đ");
        lineTotalLbl.setStyle("-fx-font-size: 12.5px; -fx-font-weight: 800; -fx-text-fill: #10B981;");
        lineTotalLbl.setMinWidth(Region.USE_PREF_SIZE);

        HBox bottomRow = new HBox(8, unitPriceLbl, footSpacer, lineTotalLbl);
        bottomRow.setAlignment(Pos.CENTER_LEFT);
        bottomRow.setPadding(new Insets(2, 2, 0, 40));

        VBox card = new VBox(8, topRow, bottomRow);
        card.setPadding(new Insets(12, 14, 10, 14));
        card.setStyle(
                "-fx-background-color: #111827; -fx-border-color: rgba(167, 139, 250, 0.42); " +
                        "-fx-border-width: 1.2; -fx-border-radius: 10; -fx-background-radius: 10;");

        GrabServiceRow row = new GrabServiceRow(card, indexBadge, serviceCombo, qtyControl, removeBtn, unitPriceLbl,
                lineTotalLbl);
        serviceCombo.setOnAction(e -> onChange.run());
        removeBtn.setOnAction(e -> onRemove.accept(row));
        return row;
    }

    private static QuantityStepper createQuantityStepper(int initial, int min, int max,
            java.util.function.IntConsumer onValueChange) {
        int clamped = Math.max(min, Math.min(max, initial));

        Button minusBtn = new Button("−");
        TextField qtyInput = new TextField(String.valueOf(clamped));
        Button plusBtn = new Button("+");

        String btnStyle = "-fx-min-width: 32px; -fx-pref-width: 32px; -fx-min-height: 32px; -fx-pref-height: 32px; " +
                "-fx-padding: 0; -fx-font-size: 14px; -fx-font-weight: 800; " +
                "-fx-background-color: #1E293B; -fx-text-fill: #F8FAFC; " +
                "-fx-border-color: #334155; -fx-border-radius: 6; -fx-background-radius: 6; -fx-cursor: hand;";
        minusBtn.setStyle(btnStyle);
        plusBtn.setStyle(btnStyle);

        qtyInput.setMinWidth(48);
        qtyInput.setPrefWidth(52);
        qtyInput.setMaxWidth(56);
        qtyInput.setPrefHeight(32);
        qtyInput.setAlignment(Pos.CENTER);
        qtyInput.setStyle(
                "-fx-background-color: #0F172A; -fx-text-fill: #FFFFFF; -fx-font-weight: 800; -fx-font-size: 13px; " +
                        "-fx-border-color: #334155; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 2 4;");

        qtyInput.setTextFormatter(new TextFormatter<>(change -> {
            String next = change.getControlNewText();
            return next.matches("\\d{0,3}") ? change : null;
        }));

        QuantityStepper stepper = new QuantityStepper(new HBox(4, minusBtn, qtyInput, plusBtn), qtyInput, min, max);
        stepper.container.setAlignment(Pos.CENTER);
        stepper.container.setMinWidth(Region.USE_PREF_SIZE);

        minusBtn.setOnAction(e -> {
            int cur = stepper.commitAndGet();
            if (cur > min) {
                qtyInput.setText(String.valueOf(cur - 1));
                onValueChange.accept(cur - 1);
            }
        });
        plusBtn.setOnAction(e -> {
            int cur = stepper.commitAndGet();
            if (cur < max) {
                qtyInput.setText(String.valueOf(cur + 1));
                onValueChange.accept(cur + 1);
            }
        });
        qtyInput.textProperty().addListener((obs, o, n) -> {
            if (n != null && !n.isBlank()) {
                try {
                    int val = Math.max(min, Math.min(max, Integer.parseInt(n.trim())));
                    onValueChange.accept(val);
                } catch (NumberFormatException ignored) {
                }
            }
        });
        qtyInput.focusedProperty().addListener((obs, wasFocused, isNow) -> {
            if (!isNow) {
                int val = stepper.commitAndGet();
                onValueChange.accept(val);
            }
        });
        return stepper;
    }

    private static class QuantityStepper {
        final HBox container;
        final TextField input;
        final int min;
        final int max;

        QuantityStepper(HBox container, TextField input, int min, int max) {
            this.container = container;
            this.input = input;
            this.min = min;
            this.max = max;
        }

        int getQuantity() {
            String text = input.getText();
            if (text == null || text.isBlank()) {
                return min;
            }
            try {
                return Math.max(min, Math.min(max, Integer.parseInt(text.trim())));
            } catch (NumberFormatException e) {
                return min;
            }
        }

        int commitAndGet() {
            int val = getQuantity();
            input.setText(String.valueOf(val));
            return val;
        }
    }

    private static class GrabServiceRow {
        final VBox card;
        final Label indexBadge;
        final ComboBox<ServiceOption> serviceCombo;
        final QuantityStepper qtyControl;
        final Button removeBtn;
        final Label unitPriceLbl;
        final Label lineTotalLbl;

        GrabServiceRow(VBox card, Label indexBadge, ComboBox<ServiceOption> serviceCombo,
                QuantityStepper qtyControl, Button removeBtn, Label unitPriceLbl, Label lineTotalLbl) {
            this.card = card;
            this.indexBadge = indexBadge;
            this.serviceCombo = serviceCombo;
            this.qtyControl = qtyControl;
            this.removeBtn = removeBtn;
            this.unitPriceLbl = unitPriceLbl;
            this.lineTotalLbl = lineTotalLbl;
        }
    }

    // ── Helper Models ─────────────────────────────────────────────────────
    private static class BookingOption {
        final Long bookingId;
        final String label;

        BookingOption(Long bookingId, String label) {
            this.bookingId = bookingId;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static class ServiceOption {
        final Long serviceId;
        final String name;
        final BigDecimal price;
        final String label;

        ServiceOption(Long serviceId, String name, BigDecimal price, String label) {
            this.serviceId = serviceId;
            this.name = name;
            this.price = price;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static class RoomOption {
        final Long roomId;
        final String label;

        RoomOption(Long roomId, String label) {
            this.roomId = roomId;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
