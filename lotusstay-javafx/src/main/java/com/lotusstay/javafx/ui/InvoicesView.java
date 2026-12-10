package com.lotusstay.javafx.ui;

import com.lotusstay.javafx.model.*;
import com.lotusstay.javafx.net.ApiClient;
import com.lotusstay.javafx.net.ApiService;
import com.lotusstay.javafx.net.PageResponse;
import com.lotusstay.javafx.net.Session;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Screen;

import java.io.File;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class InvoicesView {

    private static final int DEFAULT_PAGE_SIZE = 10;

    public static BorderPane build() {
        final Runnable[] reloadPageRef = new Runnable[1];
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: transparent;");

        VBox card = new VBox(16);
        card.getStyleClass().add("panel");
        VBox.setVgrow(card, Priority.ALWAYS);

        // Header
        HBox headerRow = new HBox(12);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(4);
        Label title = new Label("Quản lý hóa đơn & Tài chính");
        title.getStyleClass().add("section-title");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: 800; -fx-text-fill: #FFFFFF;");

        Label subtitle = new Label("Theo dõi doanh thu phòng, thanh toán dịch vụ & đối soát công nợ khách hàng");
        subtitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #94A3B8;");
        titleBox.getChildren().addAll(title, subtitle);

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        Button exportBtn = new Button("📊 Xuất CSV");
        exportBtn.getStyleClass().add("btn-outline");

        Button addBtn = new Button("+ Tạo hóa đơn");
        addBtn.getStyleClass().add("btn-gold");

        headerRow.getChildren().addAll(titleBox, topSpacer, exportBtn, addBtn);

        // Data collection
        ObservableList<Invoice> tableData = FXCollections.observableArrayList();

        // Top Toolbar
        TextField search = new TextField();
        search.setPromptText("Tìm STT, tên khách, phòng, SĐT, CCCD...");
        search.setMinWidth(320);
        search.setPrefWidth(340);
        search.setStyle(
                "-fx-background-color: #0F172A; -fx-text-fill: #FFFFFF; -fx-border-color: #334155; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 8 12;");

        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("Tất cả thanh toán", "Đã thanh toán", "Thanh toán một phần", "Chưa thanh toán",
                "Đã hủy");
        statusFilter.setValue("Tất cả thanh toán");
        statusFilter.setPrefWidth(215);
        statusFilter.setMinWidth(205);
        statusFilter.setStyle(
                "-fx-background-color: #0F172A; -fx-border-color: #334155; -fx-border-radius: 6; -fx-background-radius: 6; -fx-cursor: hand;");

        DatePicker fromDate = new DatePicker();
        fromDate.setPromptText("Từ ngày");
        fromDate.setMinWidth(150);
        fromDate.setPrefWidth(155);

        DatePicker toDate = new DatePicker();
        toDate.setPromptText("Đến ngày");
        toDate.setMinWidth(150);
        toDate.setPrefWidth(155);

        Button searchBtn = new Button("🔍 Tìm kiếm");
        searchBtn.getStyleClass().add("btn-outline");
        searchBtn.setMinWidth(115);

        Button refreshBtn = new Button("🔄 Làm mới");
        refreshBtn.getStyleClass().add("btn-outline");
        refreshBtn.setMinWidth(110);

        Region filterSpacer = new Region();
        HBox.setHgrow(filterSpacer, Priority.ALWAYS);

        ComboBox<String> sortOrder = new ComboBox<>();
        sortOrder.getItems().addAll("STT giảm dần", "STT tăng dần");
        sortOrder.setValue("STT giảm dần");

        HBox toolbar = new HBox(10, search, statusFilter, fromDate, toDate, searchBtn, refreshBtn, filterSpacer);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        // Table
        TableView<Invoice> table = new TableView<>();
        table.getStyleClass().add("table-view");
        table.setItems(tableData);
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPlaceholder(new Label("Chưa có hóa đơn nào trong hệ thống."));

        TableColumn<Invoice, String> bookCodeCol = new TableColumn<>();
        bookCodeCol.setMinWidth(82);
        bookCodeCol.setPrefWidth(90);
        Label bookIdHeader = new Label("STT ▼");
        bookIdHeader.setStyle("-fx-font-weight: 800; -fx-cursor: hand; -fx-text-fill: #38BDF8; -fx-font-size: 13px;");
        bookCodeCol.setGraphic(bookIdHeader);
        bookCodeCol.setSortable(false);
        bookCodeCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().booking != null && d.getValue().booking.id != null
                        ? String.valueOf(d.getValue().booking.id)
                        : "—"));
        bookCodeCol.setStyle("-fx-font-weight: 700; -fx-text-fill: #38BDF8; -fx-font-size: 13px;");

        bookIdHeader.setOnMouseClicked(e -> {
            if ("STT giảm dần".equals(sortOrder.getValue())) {
                sortOrder.setValue("STT tăng dần");
            } else {
                sortOrder.setValue("STT giảm dần");
            }
        });
        sortOrder.valueProperty().addListener((obs, oldV, newV) -> {
            bookIdHeader.setText("STT " + ("STT giảm dần".equals(newV) ? "▼" : "▲"));
            if (reloadPageRef[0] != null)
                reloadPageRef[0].run();
        });

        TableColumn<Invoice, String> nameCol = new TableColumn<>("Khách hàng");
        nameCol.setMinWidth(275);
        nameCol.setPrefWidth(310);
        nameCol.setCellValueFactory(d -> {
            String name = d.getValue().customer != null && d.getValue().customer.fullName != null
                    ? d.getValue().customer.fullName
                    : "Khách vãng lai";
            String phone = d.getValue().customer != null && d.getValue().customer.phone != null
                    && !d.getValue().customer.phone.isBlank()
                            ? " (" + d.getValue().customer.phone + ")"
                            : "";
            return new SimpleStringProperty(name + phone);
        });
        nameCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setWrapText(true);
                    setStyle("-fx-font-weight: 600;");
                }
            }
        });

        TableColumn<Invoice, String> roomCol = new TableColumn<>("Phòng");
        roomCol.setMinWidth(95);
        roomCol.setPrefWidth(105);
        roomCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().room != null && d.getValue().room.number != null ? "P" + d.getValue().room.number : "—"));
        roomCol.setStyle("-fx-font-weight: 700; -fx-text-fill: #FCD34D; -fx-alignment: CENTER_LEFT;");

        TableColumn<Invoice, String> roomFeeCol = new TableColumn<>("Tiền phòng");
        roomFeeCol.setMinWidth(135);
        roomFeeCol.setPrefWidth(145);
        roomFeeCol.setCellValueFactory(d -> new SimpleStringProperty(Util.money(d.getValue().roomFee)));
        roomFeeCol.setStyle("-fx-font-weight: 600;");

        TableColumn<Invoice, String> svcFeeCol = new TableColumn<>("Dịch vụ");
        svcFeeCol.setMinWidth(115);
        svcFeeCol.setPrefWidth(125);
        svcFeeCol.setCellValueFactory(d -> new SimpleStringProperty(Util.money(d.getValue().serviceFee)));
        svcFeeCol.setStyle("-fx-font-weight: 600;");

        TableColumn<Invoice, String> penaltyCol = new TableColumn<>("Phụ thu/Phạt");
        penaltyCol.setMinWidth(140);
        penaltyCol.setPrefWidth(150);
        penaltyCol.setCellValueFactory(d -> new SimpleStringProperty(Util.money(d.getValue().penaltyFee)));

        TableColumn<Invoice, String> discountCol = new TableColumn<>("Giảm giá");
        discountCol.setMinWidth(120);
        discountCol.setPrefWidth(130);
        discountCol.setCellValueFactory(d -> new SimpleStringProperty(Util.money(d.getValue().discountFee)));
        discountCol.setStyle("-fx-text-fill: #F87171;");

        TableColumn<Invoice, String> totalCol = new TableColumn<>("Tổng cộng");
        totalCol.setMinWidth(140);
        totalCol.setPrefWidth(150);
        totalCol.setCellValueFactory(d -> new SimpleStringProperty(Util.money(d.getValue().total)));
        totalCol.setStyle("-fx-font-weight: 800; -fx-text-fill: #10B981; -fx-font-size: 14px;");

        TableColumn<Invoice, String> paidCol = new TableColumn<>("Đã thu");
        paidCol.setMinWidth(125);
        paidCol.setPrefWidth(135);
        paidCol.setCellValueFactory(d -> new SimpleStringProperty(Util.money(d.getValue().paidAmount)));
        paidCol.setStyle("-fx-font-weight: 700; -fx-text-fill: #38BDF8;");

        TableColumn<Invoice, String> remainingCol = new TableColumn<>("Còn lại");
        remainingCol.setMinWidth(125);
        remainingCol.setPrefWidth(135);
        remainingCol.setCellValueFactory(d -> new SimpleStringProperty(Util.money(d.getValue().remainingAmount)));
        remainingCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    Invoice inv = getTableView().getItems().get(getIndex());
                    if (inv.remainingAmount != null && inv.remainingAmount.compareTo(BigDecimal.ZERO) > 0) {
                        setStyle("-fx-text-fill: #EF4444; -fx-font-weight: 700;");
                    } else {
                        setStyle("-fx-text-fill: #94A3B8;");
                    }
                }
            }
        });

        TableColumn<Invoice, String> paymentCol = new TableColumn<>("Trạng thái");
        paymentCol.setMinWidth(185);
        paymentCol.setPrefWidth(195);
        paymentCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().paymentStatusLabel()));
        paymentCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Invoice inv = getTableView().getItems().get(getIndex());
                    Label badge = new Label(item);
                    badge.getStyleClass().addAll("badge", inv.badgeClass());
                    badge.setStyle(
                            "-fx-font-size: 11.5px; -fx-font-weight: 700; -fx-padding: 4 10; -fx-background-radius: 6;");
                    badge.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
                    badge.setWrapText(false);
                    setGraphic(badge);
                    setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        TableColumn<Invoice, String> staffCol = new TableColumn<>("Nhân viên");
        staffCol.setMinWidth(160);
        staffCol.setPrefWidth(175);
        staffCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().staffName != null && !d.getValue().staffName.isBlank() ? d.getValue().staffName
                        : "Trần Văn Hùng"));
        staffCol.setStyle("-fx-font-weight: 700; -fx-text-fill: #A78BFA;");

        TableColumn<Invoice, String> createdCol = new TableColumn<>("Ngày tạo");
        createdCol.setMinWidth(170);
        createdCol.setPrefWidth(180);
        createdCol.setCellValueFactory(d -> new SimpleStringProperty(formatDateTime(d.getValue().createdAt)));

        TableColumn<Invoice, String> modifiedCol = new TableColumn<>("Ngày sửa");
        modifiedCol.setMinWidth(165);
        modifiedCol.setPrefWidth(175);
        modifiedCol.setCellValueFactory(d -> new SimpleStringProperty(formatDateTime(d.getValue().modifiedAt)));

        // Pagination Bar
        PaginationHelper.PaginationBar paginationBar = new PaginationHelper.PaginationBar("hóa đơn");

        // State phân trang
        int[] currentPage = new int[] { 1 };
        int[] currentPageSize = new int[] { DEFAULT_PAGE_SIZE };

        // Reload action holder
        @SuppressWarnings("unchecked")
        java.util.function.Consumer<Integer>[] loadPageHolder = new java.util.function.Consumer[1];

        // Column Thao tác
        TableColumn<Invoice, Void> actionCol = new TableColumn<>("Thao tác");
        actionCol.setMinWidth(275);
        actionCol.setPrefWidth(285);
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button viewBtn = new Button("Chi tiết");
            private final Button payBtn = new Button("Thu tiền");
            private final Button delBtn = new Button("Hủy HĐ");
            private final HBox box = new HBox(6, viewBtn, payBtn, delBtn);

            {
                viewBtn.getStyleClass().add("btn-outline");
                viewBtn.setGraphic(IconUtils.icon("print", 12, Color.web("#93C5FD")));
                viewBtn.setGraphicTextGap(5);
                viewBtn.setMinWidth(Region.USE_PREF_SIZE);
                viewBtn.setStyle("-fx-padding: 4 10; -fx-font-size: 12px; -fx-font-weight: 600; -fx-cursor: hand;");

                payBtn.getStyleClass().add("btn-gold");
                payBtn.setMinWidth(Region.USE_PREF_SIZE);
                payBtn.setStyle("-fx-padding: 4 10; -fx-font-size: 12px; -fx-font-weight: 700; -fx-cursor: hand;");

                delBtn.getStyleClass().add("btn-danger");
                delBtn.setGraphic(IconUtils.icon("trash", 12, Color.WHITE));
                delBtn.setMinWidth(Region.USE_PREF_SIZE);
                delBtn.setStyle("-fx-padding: 4 10; -fx-font-size: 12px; -fx-font-weight: 600; -fx-cursor: hand;");

                box.setAlignment(Pos.CENTER_LEFT);
                setAlignment(Pos.CENTER_LEFT);

                viewBtn.setOnAction(e -> {
                    Invoice inv = getTableView().getItems().get(getIndex());
                    openInvoiceDetailDialog(inv.id, () -> loadPageHolder[0].accept(currentPage[0]));
                });

                payBtn.setOnAction(e -> {
                    Invoice inv = getTableView().getItems().get(getIndex());
                    if ("DA_HUY".equalsIgnoreCase(inv.paymentStatus)) {
                        Util.error("Hóa đơn #" + inv.id + " đã bị hủy, không thể thu tiền!");
                        return;
                    }
                    openPaymentDialog(inv, () -> loadPageHolder[0].accept(currentPage[0]));
                });

                delBtn.setOnAction(e -> {
                    Invoice inv = getTableView().getItems().get(getIndex());
                    if ("DA_HUY".equalsIgnoreCase(inv.paymentStatus)) {
                        Util.info("Hóa đơn #" + inv.id + " đã ở trạng thái Đã hủy.");
                        return;
                    }
                    Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
                    alert.setTitle("Xác nhận hủy hóa đơn");
                    alert.setHeaderText("Hủy hóa đơn #" + inv.id + "?");
                    alert.setContentText(
                            "Hóa đơn sẽ chuyển sang trạng thái 'Đã hủy'. Lịch sử các giao dịch thanh toán vẫn được bảo lưu đầy đủ để đối soát.");
                    Util.applyTheme(alert);
                    alert.showAndWait().filter(bt -> bt == ButtonType.OK).ifPresent(bt -> {
                        Util.runAsyncVoid(() -> ApiService.deleteInvoice(inv.id),
                                () -> loadPageHolder[0].accept(currentPage[0]));
                    });
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Invoice inv = getTableView().getItems().get(getIndex());
                    boolean isCanceled = "DA_HUY".equalsIgnoreCase(inv.paymentStatus);
                    boolean needPay = !isCanceled && inv.remainingAmount != null
                            && inv.remainingAmount.compareTo(BigDecimal.ZERO) > 0;
                    payBtn.setVisible(needPay);
                    payBtn.setManaged(needPay);

                    // Nút Hủy HĐ chỉ dành cho Admin và chỉ khi hóa đơn chưa bị hủy
                    boolean canCancel = Session.canDeleteInvoice() && !isCanceled;
                    delBtn.setVisible(canCancel);
                    delBtn.setManaged(canCancel);
                    setGraphic(box);
                }
            }
        });

        table.getColumns().addAll(bookCodeCol, nameCol, roomCol, roomFeeCol, svcFeeCol, penaltyCol, discountCol,
                totalCol, paidCol, remainingCol, paymentCol, staffCol, createdCol, modifiedCol, actionCol);

        // Footer Summary
        HBox summaryFooter = new HBox(24);
        summaryFooter.setAlignment(Pos.CENTER_RIGHT);
        summaryFooter.setPadding(new Insets(10, 16, 4, 16));
        summaryFooter.setStyle(
                "-fx-background-color: #0F172A; -fx-background-radius: 8; -fx-border-color: #1E293B; -fx-border-radius: 8;");

        Label countLabel = new Label("Tổng: 0 hóa đơn");
        countLabel.setStyle("-fx-text-fill: #94A3B8; -fx-font-weight: 600;");

        Label totalPaidLabel = new Label("TỔNG ĐÃ THU: 0 ₫");
        totalPaidLabel.setStyle("-fx-font-weight: 800; -fx-text-fill: #10B981; -fx-font-size: 14px;");

        Label totalPendingLabel = new Label("CÔNG NỢ CẦN THU: 0 ₫");
        totalPendingLabel.setStyle("-fx-font-weight: 800; -fx-text-fill: #EF4444; -fx-font-size: 14px;");

        summaryFooter.getChildren().addAll(countLabel, totalPaidLabel, totalPendingLabel);

        // Load page function
        reloadPageRef[0] = () -> loadPageHolder[0].accept(1);
        loadPageHolder[0] = targetPage -> {
            currentPage[0] = Math.max(1, targetPage);
            String q = search.getText() == null ? "" : search.getText().trim();
            String st = statusFilter.getValue();
            LocalDate fDate = fromDate.getValue();
            LocalDate tDate = toDate.getValue();

            String sDir = "STT tăng dần".equals(sortOrder.getValue()) ? "asc" : "desc";
            Util.runAsync(() -> ApiService.invoicePage(currentPage[0], currentPageSize[0], q, st, fDate, tDate, sDir),
                    (PageResponse<Invoice> page) -> {
                        List<Invoice> list = page != null && page.getContent() != null ? page.getContent()
                                : Collections.emptyList();
                        tableData.setAll(list);
                        table.scrollTo(0);

                        long totalElements = page != null ? page.totalElements : 0;
                        paginationBar.update(currentPage[0], currentPageSize[0], totalElements,
                                newPage -> loadPageHolder[0].accept(newPage));

                        // Cập nhật summary footer
                        countLabel.setText("Tổng: " + totalElements + " hóa đơn");

                        BigDecimal sumPaid = list.stream()
                                .map(i -> i.paidAmount != null ? i.paidAmount : BigDecimal.ZERO)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
                        totalPaidLabel.setText("TỔNG ĐÃ THU TRANG: " + Util.money(sumPaid));

                        BigDecimal sumPending = list.stream()
                                .map(i -> i.remainingAmount != null ? i.remainingAmount : BigDecimal.ZERO)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
                        totalPendingLabel.setText("CÔNG NỢ TRANG: " + Util.money(sumPending));
                    });
        };

        // Gán sự kiện đổi pageSize
        paginationBar.getPageSizeCombo().setOnAction(e -> {
            Integer selectedSize = paginationBar.getPageSizeCombo().getValue();
            if (selectedSize != null && selectedSize != currentPageSize[0]) {
                currentPageSize[0] = selectedSize;
                loadPageHolder[0].accept(1);
            }
        });

        // Trigger search / filter
        Runnable executeSearch = () -> loadPageHolder[0].accept(1);
        searchBtn.setOnAction(e -> executeSearch.run());
        search.setOnAction(e -> executeSearch.run());
        statusFilter.setOnAction(e -> executeSearch.run());
        fromDate.setOnAction(e -> executeSearch.run());
        toDate.setOnAction(e -> executeSearch.run());

        refreshBtn.setOnAction(e -> {
            search.clear();
            statusFilter.setValue("Tất cả thanh toán");
            sortOrder.setValue("STT giảm dần");
            fromDate.setValue(null);
            toDate.setValue(null);
            executeSearch.run();
        });

        addBtn.setOnAction(e -> openCreateInvoiceDialog(() -> loadPageHolder[0].accept(currentPage[0])));

        exportBtn.setOnAction(e -> {
            exportCsv(tableData);
        });

        // First load
        loadPageHolder[0].accept(1);

        card.getChildren().addAll(headerRow, toolbar, table, paginationBar, summaryFooter);
        root.setCenter(card);
        return root;
    }

    // =========================================================================
    // MODAL 1: XEM CHI TIẾT & IN HÓA ĐƠN KHÁCH SẠN
    // =========================================================================
    private static void openInvoiceDetailDialog(Long invoiceId, Runnable onUpdate) {
        Util.runAsync(() -> ApiService.getInvoiceById(invoiceId), inv -> {
            if (inv == null) {
                Util.info("Không tìm thấy thông tin hóa đơn lưu trú.");
                return;
            }

            String cName = inv.customer != null && inv.customer.fullName != null ? inv.customer.fullName
                    : "Khách vãng lai";
            String rNum = inv.room != null && inv.room.number != null ? "Phòng " + inv.room.number : "—";
            String rType = inv.room != null && inv.room.roomType != null && inv.room.roomType.name != null
                    ? inv.room.roomType.name
                    : "Tiêu chuẩn";

            String invDisplayCode = (inv.code != null && !inv.code.isBlank()) ? inv.code : String.format("HD%03d", inv.id);
            Dialog<Void> dialog = new Dialog<>();
            dialog.setTitle("Chi tiết hóa đơn lưu trú — " + invDisplayCode + " | " + rNum + " (" + cName + ")");
            dialog.getDialogPane().getStylesheets().add(
                    InvoicesView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
            dialog.getDialogPane().setStyle("-fx-background-color: #0A0D14;");

            VBox rootForm = new VBox(12);
            rootForm.setPadding(new Insets(14, 18, 12, 18));
            rootForm.setPrefWidth(980);
            rootForm.setStyle("-fx-background-color: #0A0D14;");

            // 1. Header Banner sang trọng (đồng bộ form Lập/Sửa hóa đơn) + Nút Phóng to
            HBox topBanner = new HBox(12);
            topBanner.setAlignment(Pos.CENTER_LEFT);
            topBanner.setPadding(new Insets(12, 16, 12, 16));
            topBanner.setStyle(
                    "-fx-background-color: #111827; -fx-background-radius: 10; "
                    + "-fx-border-color: rgba(245, 158, 11, 0.55); -fx-border-width: 1.2; -fx-border-radius: 10;");

            VBox brandText = new VBox(3);
            HBox brandTitleRow = new HBox(8);
            brandTitleRow.setAlignment(Pos.CENTER_LEFT);
            Label hotelName = new Label("LOTUSSTAY HOTEL & SUITES");
            hotelName.setStyle(
                    "-fx-font-family: 'Montserrat', sans-serif; -fx-font-size: 16.5px; -fx-font-weight: 900; -fx-text-fill: #F59E0B;");
            hotelName.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

            Label codePill = new Label(invDisplayCode);
            codePill.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
            codePill.setStyle(
                    "-fx-background-color: rgba(56, 189, 248, 0.16); -fx-text-fill: #38BDF8; "
                    + "-fx-border-color: rgba(56, 189, 248, 0.5); -fx-border-radius: 6; -fx-background-radius: 6; "
                    + "-fx-padding: 2 9; -fx-font-size: 12px; -fx-font-weight: 800;");
            brandTitleRow.getChildren().addAll(hotelName, codePill);

            String dateText = "Ngày tạo: " + formatDateTime(
                    inv.createdAt != null && !inv.createdAt.isBlank() ? inv.createdAt : inv.issuedDate);
            if (inv.modifiedAt != null && !inv.modifiedAt.isBlank()) {
                dateText += "   •   Cập nhật: " + formatDateTime(inv.modifiedAt);
            }
            Label invDateLbl = new Label(dateText);
            invDateLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #94A3B8; -fx-font-weight: 600;");
            invDateLbl.setWrapText(true);
            brandText.getChildren().addAll(brandTitleRow, invDateLbl);
            HBox.setHgrow(brandText, Priority.ALWAYS);

            Label statusBadge = new Label(inv.paymentStatusLabel().toUpperCase());
            if ("DA_THANH_TOAN".equalsIgnoreCase(inv.paymentStatus)) {
                statusBadge.setStyle(
                        "-fx-background-color: rgba(16, 185, 129, 0.2); -fx-text-fill: #34D399; -fx-border-color: #10B981; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 5 12; -fx-font-weight: 800; -fx-font-size: 11.5px;");
            } else if ("THANH_TOAN_MOT_PHAN".equalsIgnoreCase(inv.paymentStatus)) {
                statusBadge.setStyle(
                        "-fx-background-color: rgba(167, 139, 250, 0.2); -fx-text-fill: #C4B5FD; -fx-border-color: #8B5CF6; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 5 12; -fx-font-weight: 800; -fx-font-size: 11.5px;");
            } else if ("DA_HUY".equalsIgnoreCase(inv.paymentStatus)) {
                statusBadge.setStyle(
                        "-fx-background-color: rgba(239, 68, 68, 0.2); -fx-text-fill: #F87171; -fx-border-color: #EF4444; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 5 12; -fx-font-weight: 800; -fx-font-size: 11.5px;");
            } else {
                statusBadge.setStyle(
                        "-fx-background-color: rgba(245, 158, 11, 0.2); -fx-text-fill: #FBBF24; -fx-border-color: #F59E0B; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 5 12; -fx-font-weight: 800; -fx-font-size: 11.5px;");
            }
            statusBadge.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

            Button maxToggleBtn = new Button("Phóng to");
            maxToggleBtn.setGraphic(IconUtils.icon("grid", 12, javafx.scene.paint.Color.web("#CBD5E1")));
            maxToggleBtn.setGraphicTextGap(6);
            maxToggleBtn.getStyleClass().add("btn-outline");
            maxToggleBtn.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
            maxToggleBtn.setStyle("-fx-padding: 5 12; -fx-font-size: 12px; -fx-font-weight: 700;");

            topBanner.getChildren().addAll(brandText, statusBadge, maxToggleBtn);

            // 2. Dải 4 thẻ KPI tổng quan nhanh
            BigDecimal totalAmt = inv.total != null ? inv.total : BigDecimal.ZERO;
            BigDecimal paidAmt = inv.paidAmount != null ? inv.paidAmount : BigDecimal.ZERO;
            BigDecimal remAmt = inv.remainingAmount != null
                    ? inv.remainingAmount.max(BigDecimal.ZERO)
                    : totalAmt.subtract(paidAmt).max(BigDecimal.ZERO);
            long nights = inv.stayNights != null ? inv.stayNights : 1;

            String remKpiText = remAmt.compareTo(BigDecimal.ZERO) == 0 ? "0 ₫ (Đã tất toán)" : Util.money(remAmt);
            String remKpiColor = remAmt.compareTo(BigDecimal.ZERO) > 0 ? "#F87171" : "#34D399";
            String remKpiBorder = remAmt.compareTo(BigDecimal.ZERO) > 0
                    ? "rgba(239, 68, 68, 0.55)" : "rgba(16, 185, 129, 0.55)";

            HBox kpiStrip = new HBox(10,
                    metricMiniBox("TỔNG HÓA ĐƠN", Util.money(totalAmt), "#F59E0B", "rgba(245, 158, 11, 0.55)"),
                    metricMiniBox("ĐÃ THANH TOÁN", Util.money(paidAmt), "#34D399", "rgba(16, 185, 129, 0.45)"),
                    metricMiniBox("CÒN PHẢI THU", remKpiText, remKpiColor, remKpiBorder),
                    metricMiniBox("THỜI LƯỢNG LƯU TRÚ", nights + " đêm (" + rNum + ")", "#38BDF8", "rgba(56, 189, 248, 0.45)"));

            // 3. Bố cục 2 cột chính (đồng bộ Lập / Sửa hóa đơn)
            VBox leftCol = new VBox(12);
            leftCol.setPrefWidth(455);
            HBox.setHgrow(leftCol, Priority.ALWAYS);

            // Card 1: Thông tin Khách hàng & Nhân sự (Viền Cyan)
            VBox customerCard = Util.createSectionCard("1. THÔNG TIN KHÁCH HÀNG & NHÂN SỰ", "#38BDF8");
            String cPhone = (inv.customer != null && inv.customer.phone != null && !inv.customer.phone.isBlank())
                    ? inv.customer.phone : "Chưa có SĐT";
            String cId = (inv.customer != null && inv.customer.citizenId != null && !inv.customer.citizenId.isBlank())
                    ? inv.customer.citizenId : "—";
            String creatorName = (inv.staffName != null && !inv.staffName.isBlank()) ? inv.staffName : "Chưa ghi nhận";

            customerCard.getChildren().addAll(
                    detailLine("Họ và tên khách:", cName, "#38BDF8", false),
                    detailLine("Số điện thoại:", cPhone, "#F8FAFC", false),
                    detailLine("Số CCCD / Hộ chiếu:", cId, "#F8FAFC", false),
                    detailLine("Nhân viên lập HĐ:", creatorName, "#A78BFA", false));

            // Card 2: Thông tin Phòng & Lưu trú (Viền Gold)
            VBox stayCard = Util.createSectionCard("2. THÔNG TIN PHÒNG & LƯU TRÚ", "#F59E0B");
            VBox.setVgrow(stayCard, Priority.ALWAYS);
            String inDate = inv.booking != null && inv.booking.actualCheckIn != null
                    ? inv.booking.actualCheckIn
                    : (inv.booking != null && inv.booking.checkIn != null ? inv.booking.checkIn : "—");
            String outDate = inv.booking != null && inv.booking.actualCheckOut != null
                    ? inv.booking.actualCheckOut
                    : (inv.booking != null && inv.booking.checkOutPlanned != null ? inv.booking.checkOutPlanned : "—");
            String actualInTxt = (inv.booking != null && inv.booking.actualCheckIn != null && !inv.booking.actualCheckIn.isBlank())
                    ? inv.booking.actualCheckIn : "Chưa nhận";
            String actualOutTxt = (inv.booking != null && inv.booking.actualCheckOut != null && !inv.booking.actualCheckOut.isBlank())
                    ? inv.booking.actualCheckOut : "Chưa trả (theo dự kiến)";

            stayCard.getChildren().addAll(
                    detailLine("Phòng lưu trú:", rNum, "#FCD34D", true),
                    detailLine("Hạng loại phòng:", rType, "#C084FC", false),
                    detailLine("Thời gian lưu trú:", formatDateSafe(inDate) + "  →  " + formatDateSafe(outDate), "#F8FAFC", false),
                    detailLine("Nhận thực tế:", actualInTxt, "#34D399", false),
                    detailLine("Trả thực tế:", actualOutTxt, "#94A3B8", false));

            leftCol.getChildren().addAll(customerCard, stayCard);

            // Cột Phải — Card 3: Chi tiết khoản phí & Tổng kết (Viền Violet)
            VBox rightCol = new VBox(12);
            rightCol.setPrefWidth(485);
            HBox.setHgrow(rightCol, Priority.ALWAYS);

            VBox costSection = Util.createSectionCard("3. CHI TIẾT KHOẢN PHÍ & QUYẾT TOÁN", "#8B5CF6");
            VBox.setVgrow(costSection, Priority.ALWAYS);

            costSection.getChildren().add(chargeRow("Tiền phòng lưu trú (" + nights + " đêm)", Util.money(inv.roomFee), "#FCD34D"));

            if (inv.services != null && !inv.services.isEmpty()) {
                Label svcHeader = new Label("Dịch vụ phát sinh tại phòng:");
                svcHeader.setStyle(
                        "-fx-font-weight: 700; -fx-text-fill: #94A3B8; -fx-font-size: 12px; -fx-padding: 4 0 0 2;");
                costSection.getChildren().add(svcHeader);

                for (BookingServiceDetail s : inv.services) {
                    String sLine = "  • " + (s.serviceName != null ? s.serviceName : "Dịch vụ")
                            + " (SL: " + s.quantity + " × " + Util.money(s.unitPrice) + ")";
                    costSection.getChildren().add(chargeRow(sLine, Util.money(s.totalPrice), "#38BDF8"));
                }
            } else {
                costSection.getChildren()
                        .add(chargeRow("Tiền dịch vụ khách sạn", Util.money(inv.serviceFee), "#38BDF8"));
            }

            if (inv.penaltyFee != null && inv.penaltyFee.compareTo(BigDecimal.ZERO) > 0) {
                costSection.getChildren()
                        .add(chargeRow("Phụ thu / Phạt phát sinh", Util.money(inv.penaltyFee), "#FB923C"));
            }

            if (inv.discountFee != null && inv.discountFee.compareTo(BigDecimal.ZERO) > 0) {
                String promoNote = inv.promotionCode != null ? " (Mã: " + inv.promotionCode + ")" : "";
                costSection.getChildren().add(chargeRow("Giảm giá khuyến mãi" + promoNote,
                        "– " + Util.money(inv.discountFee), "#F87171"));
            }

            VBox summaryBox = new VBox(6);
            summaryBox.setPadding(new Insets(11, 14, 11, 14));
            summaryBox.setStyle(
                    "-fx-background-color: #0B101A; -fx-background-radius: 8; -fx-border-color: rgba(245, 158, 11, 0.65); -fx-border-width: 1.2; -fx-border-radius: 8;");

            BigDecimal subtotal = safeVal(inv.roomFee).add(safeVal(inv.serviceFee)).add(safeVal(inv.penaltyFee));
            BigDecimal discount = safeVal(inv.discountFee);
            summaryBox.getChildren().addAll(
                    chargeRowBold("Tạm tính (Phòng + DV + Phụ thu):", Util.money(subtotal), "#E2E8F0", 13),
                    chargeRowBold("Giảm giá khuyến mãi:", discount.compareTo(BigDecimal.ZERO) > 0 ? "– " + Util.money(discount) : "0 ₫", "#F87171", 13),
                    new Separator(),
                    chargeRowBold("TỔNG TIỀN PHẢI TRẢ:", Util.money(totalAmt), "#F59E0B", 16),
                    chargeRowBold("Đã thanh toán:", Util.money(paidAmt), "#34D399", 13.5),
                    chargeRowBold("Còn lại cần thu:", remKpiText, remKpiColor, 14.5));
            costSection.getChildren().add(summaryBox);
            rightCol.getChildren().add(costSection);

            HBox columnsRow = new HBox(12, leftCol, rightCol);
            columnsRow.setAlignment(Pos.TOP_LEFT);

            // 4. Lịch sử giao dịch thanh toán (Viền Emerald)
            VBox payHistoryBox = Util.createSectionCard("4. LỊCH SỬ GIAO DỊCH THANH TOÁN", "#10B981");

            if (inv.payments != null && !inv.payments.isEmpty()) {
                for (PaymentTransaction pt : inv.payments) {
                    VBox pCard = new VBox(4);
                    pCard.setPadding(new Insets(9, 12, 9, 12));
                    pCard.setStyle(
                            "-fx-background-color: #0B101A; -fx-border-color: rgba(16, 185, 129, 0.28); -fx-border-radius: 7; -fx-background-radius: 7;");

                    HBox pRow = new HBox(10);
                    pRow.setAlignment(Pos.CENTER_LEFT);

                    Label pTime = new Label(formatDateTime(pt.paymentTime != null ? pt.paymentTime : "—"));
                    pTime.setStyle("-fx-font-size: 12px; -fx-text-fill: #94A3B8; -fx-font-weight: 600;");
                    pTime.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

                    Label pMethod = new Label(pt.paymentMethodName != null ? pt.paymentMethodName : "Tiền mặt");
                    pMethod.setStyle(
                            "-fx-font-size: 11.5px; -fx-font-weight: 800; -fx-text-fill: #C4B5FD; -fx-background-color: rgba(167, 139, 250, 0.16); -fx-padding: 3 9; -fx-background-radius: 5;");
                    pMethod.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

                    Label pStaff = new Label(
                            pt.staffName != null && !pt.staffName.isBlank() ? "NV: " + pt.staffName : "");
                    pStaff.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #A78BFA; -fx-font-weight: 600;");

                    Label pCode = new Label(
                            pt.transactionCode != null && !pt.transactionCode.isBlank() ? "Mã GD: " + pt.transactionCode : "");
                    pCode.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748B;");
                    HBox.setHgrow(pCode, Priority.ALWAYS);

                    String stText = pt.statusLabel != null && !pt.statusLabel.isBlank() ? pt.statusLabel
                            : "THANH_CONG".equalsIgnoreCase(pt.status) ? "Thành công"
                                    : "DANG_XU_LY".equalsIgnoreCase(pt.status) ? "Đang xử lý" : "Thất bại";
                    Label pStatus = new Label(stText);
                    pStatus.getStyleClass().addAll("badge", pt.statusBadgeClass());
                    pStatus.setStyle(
                            "-fx-font-size: 11px; -fx-font-weight: 700; -fx-padding: 2 9; -fx-background-radius: 5;");
                    pStatus.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

                    Label pAmt = new Label("+ " + Util.money(pt.amount));
                    pAmt.setStyle("-fx-font-size: 13.5px; -fx-font-weight: 800; -fx-text-fill: #34D399;");
                    pAmt.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

                    pRow.getChildren().addAll(pTime, pMethod, pStaff, pCode, pStatus, pAmt);
                    pCard.getChildren().add(pRow);

                    if (pt.note != null && !pt.note.isBlank()) {
                        Label pNote = new Label("Ghi chú: " + pt.note);
                        pNote.setWrapText(true);
                        pNote.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #94A3B8; -fx-font-style: italic;");
                        pCard.getChildren().add(pNote);
                    }

                    payHistoryBox.getChildren().add(pCard);
                }
            } else {
                Label noPay = new Label("Chưa có giao dịch thanh toán nào được ghi nhận.");
                noPay.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #64748B; -fx-font-style: italic;");
                payHistoryBox.getChildren().add(noPay);
            }

            rootForm.getChildren().addAll(topBanner, kpiStrip, columnsRow, payHistoryBox);

            ScrollPane scrollPane = Util.setScrollableContent(dialog, rootForm, 660);
            double screenW = Screen.getPrimary().getVisualBounds().getWidth();
            double screenH = Screen.getPrimary().getVisualBounds().getHeight();

            maxToggleBtn.setOnAction(ev -> {
                if (dialog.getDialogPane().getScene() != null
                        && dialog.getDialogPane().getScene().getWindow() instanceof javafx.stage.Stage stage) {
                    boolean nextMax = !stage.isMaximized();
                    stage.setMaximized(nextMax);
                    if (nextMax) {
                        scrollPane.setMaxHeight(Double.MAX_VALUE);
                        scrollPane.setPrefHeight(screenH - 120);
                        maxToggleBtn.setText("Thu nhỏ");
                    } else {
                        double normalH = Math.max(400, Math.min(660, screenH - 180));
                        scrollPane.setMaxHeight(normalH);
                        scrollPane.setPrefHeight(normalH);
                        maxToggleBtn.setText("Phóng to");
                    }
                }
            });

            dialog.setOnShown(ev -> {
                if (dialog.getDialogPane().getScene() != null
                        && dialog.getDialogPane().getScene().getWindow() instanceof javafx.stage.Stage stage) {
                    stage.setResizable(true);
                    stage.setMinWidth(Math.min(760, screenW - 60));
                    stage.setMinHeight(520);
                    stage.maximizedProperty().addListener((obs, ov, isMax) -> {
                        if (isMax) {
                            scrollPane.setMaxHeight(Double.MAX_VALUE);
                            scrollPane.setPrefHeight(screenH - 120);
                            maxToggleBtn.setText("Thu nhỏ");
                        } else {
                            double normalH = Math.max(400, Math.min(660, screenH - 180));
                            scrollPane.setMaxHeight(normalH);
                            scrollPane.setPrefHeight(normalH);
                            maxToggleBtn.setText("Phóng to");
                        }
                    });
                }
            });

            ButtonType printBtnType = new ButtonType("In hóa đơn", ButtonBar.ButtonData.LEFT);
            ButtonType payNowBtnType = new ButtonType("Thu tiền ngay", ButtonBar.ButtonData.LEFT);
            ButtonType closeBtnType = new ButtonType("Đóng", ButtonBar.ButtonData.CANCEL_CLOSE);

            boolean canPay = !"DA_HUY".equalsIgnoreCase(inv.paymentStatus) && remAmt.compareTo(BigDecimal.ZERO) > 0;
            if (canPay) {
                dialog.getDialogPane().getButtonTypes().addAll(printBtnType, payNowBtnType, closeBtnType);
            } else {
                dialog.getDialogPane().getButtonTypes().addAll(printBtnType, closeBtnType);
            }

            Button printBtn = (Button) dialog.getDialogPane().lookupButton(printBtnType);
            if (printBtn != null) {
                printBtn.setGraphic(IconUtils.icon("print", 13, javafx.scene.paint.Color.web("#E2E8F0")));
                printBtn.setGraphicTextGap(6);
                printBtn.getStyleClass().add("btn-outline");
                printBtn.setMinWidth(Region.USE_PREF_SIZE);
            }
            Button payNowBtn = (Button) dialog.getDialogPane().lookupButton(payNowBtnType);
            if (payNowBtn != null) {
                payNowBtn.setGraphic(IconUtils.icon("paymentmethods", 13, javafx.scene.paint.Color.web("#0A0D14")));
                payNowBtn.setGraphicTextGap(6);
                payNowBtn.getStyleClass().add("btn-gold");
                payNowBtn.setMinWidth(Region.USE_PREF_SIZE);
            }
            Button closeBtn = (Button) dialog.getDialogPane().lookupButton(closeBtnType);
            if (closeBtn != null) {
                closeBtn.setMinWidth(Region.USE_PREF_SIZE);
            }

            dialog.setResultConverter(bt -> {
                if (bt == printBtnType) {
                    Util.info("Lệnh in hóa đơn thanh toán đã được gửi tới máy in thành công!");
                } else if (bt == payNowBtnType) {
                    openPaymentDialog(inv, () -> {
                        if (onUpdate != null)
                            onUpdate.run();
                        openInvoiceDetailDialog(invoiceId, onUpdate);
                    });
                }
                return null;
            });

            dialog.showAndWait();
        });
    }

    // =========================================================================
    // MODAL 2: THU TIỀN / THANH TOÁN HÓA ĐƠN CHUẨN DOANH NGHIỆP
    // =========================================================================
    private static void openPaymentDialog(Invoice inv, Runnable onUpdate) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Ghi nhận thanh toán lưu trú — "
                + (inv.code != null && !inv.code.isBlank() ? inv.code : "HĐ #" + inv.id));
        dialog.getDialogPane().getStylesheets().add(
                InvoicesView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
        dialog.getDialogPane().setStyle("-fx-background-color: #0A0D14;");

        VBox form = new VBox(12);
        form.setPadding(new Insets(16, 20, 14, 20));
        form.setPrefWidth(560);

        HBox headerRow = new HBox(10);
        headerRow.setAlignment(Pos.CENTER_LEFT);
        Label header = new Label("💳  Thu tiền & Quyết toán hóa đơn");
        header.setStyle("-fx-font-size: 18px; -fx-font-weight: 800; -fx-text-fill: #F59E0B;");
        header.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        String invCode = (inv.code != null && !inv.code.isBlank()) ? inv.code : "#" + inv.id;
        Label codePill = new Label(invCode);
        codePill.setStyle(
                "-fx-background-color: rgba(56, 189, 248, 0.16); -fx-text-fill: #38BDF8; -fx-border-color: rgba(56, 189, 248, 0.5); -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 3 10; -fx-font-size: 12.5px; -fx-font-weight: 800;");
        headerRow.getChildren().addAll(header, codePill);

        String cName = (inv.customer != null && inv.customer.fullName != null && !inv.customer.fullName.isBlank())
                ? inv.customer.fullName
                : "Khách vãng lai";
        String cPhone = (inv.customer != null && inv.customer.phone != null && !inv.customer.phone.isBlank())
                ? " (" + inv.customer.phone + ")"
                : "";
        String rNum = (inv.room != null && inv.room.number != null && !inv.room.number.isBlank())
                ? "Phòng " + inv.room.number
                : "—";

        // Summary Balance Card (viền xanh dương Cyan)
        VBox summaryCard = new VBox(8);
        summaryCard.setStyle(
                "-fx-background-color: #111827; -fx-padding: 12 14; -fx-background-radius: 10; -fx-border-color: rgba(56, 189, 248, 0.55); -fx-border-width: 1.2; -fx-border-radius: 10;");

        Label custLbl = new Label("👤 " + cName + cPhone + "   ·   🏨 " + rNum);
        custLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #FFFFFF;");
        custLbl.setWrapText(true);

        BigDecimal totalAmt = inv.total != null ? inv.total : BigDecimal.ZERO;
        BigDecimal paidAmt = inv.paidAmount != null ? inv.paidAmount : BigDecimal.ZERO;
        BigDecimal remaining = inv.remainingAmount != null ? inv.remainingAmount.max(BigDecimal.ZERO)
                : totalAmt.subtract(paidAmt).max(BigDecimal.ZERO);

        HBox moneyMetrics = new HBox(10,
                metricMiniBox("TỔNG HÓA ĐƠN", Util.money(totalAmt), "#E2E8F0", "rgba(148, 163, 184, 0.35)"),
                metricMiniBox("ĐÃ THANH TOÁN", Util.money(paidAmt), "#34D399", "rgba(16, 185, 129, 0.4)"),
                metricMiniBox("CÒN PHẢI THU", Util.money(remaining), "#F87171", "rgba(239, 68, 68, 0.5)"));
        summaryCard.getChildren().addAll(custLbl, moneyMetrics);

        // Payment Input Card (viền xanh ngọc Emerald)
        VBox inputCard = new VBox(10);
        inputCard.setStyle(
                "-fx-background-color: #111827; -fx-padding: 12 14; -fx-background-radius: 10; -fx-border-color: rgba(16, 185, 129, 0.5); -fx-border-width: 1.2; -fx-border-radius: 10;");

        ComboBox<PaymentMethodItem> methodBox = new ComboBox<>();
        methodBox.setPromptText("— Chọn phương thức thanh toán —");
        methodBox.setMaxWidth(Double.MAX_VALUE);
        methodBox.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(PaymentMethodItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null)
                    setText(null);
                else
                    setText(item.name
                            + (item.bankName != null && !item.bankName.isBlank() ? " (" + item.bankName + ")" : ""));
            }
        });
        methodBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(PaymentMethodItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null)
                    setText("— Chọn phương thức thanh toán —");
                else
                    setText(item.name
                            + (item.bankName != null && !item.bankName.isBlank() ? " (" + item.bankName + ")" : ""));
            }
        });

        VBox qrInfoContainer = new VBox();
        qrInfoContainer.setVisible(false);
        qrInfoContainer.setManaged(false);

        TextField amountField = new TextField(remaining.toPlainString());
        amountField.setStyle("-fx-font-size: 15px; -fx-font-weight: 800; -fx-text-fill: #FBBF24;");

        Button btn100 = new Button("Thu đủ 100%");
        Button btn50 = new Button("Thu 50%");
        Button btn30 = new Button("Thu 30%");
        btn100.setStyle(
                "-fx-background-color: rgba(16, 185, 129, 0.16); -fx-text-fill: #34D399; -fx-border-color: rgba(16, 185, 129, 0.55); -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 5 12; -fx-font-size: 12.5px; -fx-font-weight: 700; -fx-cursor: hand;");
        btn50.setStyle(
                "-fx-background-color: rgba(56, 189, 248, 0.14); -fx-text-fill: #38BDF8; -fx-border-color: rgba(56, 189, 248, 0.45); -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 5 12; -fx-font-size: 12.5px; -fx-font-weight: 700; -fx-cursor: hand;");
        btn30.setStyle(
                "-fx-background-color: rgba(245, 158, 11, 0.14); -fx-text-fill: #FBBF24; -fx-border-color: rgba(245, 158, 11, 0.45); -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 5 12; -fx-font-size: 12.5px; -fx-font-weight: 700; -fx-cursor: hand;");

        btn100.setOnAction(e -> amountField.setText(remaining.toPlainString()));
        btn50.setOnAction(e -> amountField.setText(remaining.multiply(BigDecimal.valueOf(50))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP).toPlainString()));
        btn30.setOnAction(e -> amountField.setText(remaining.multiply(BigDecimal.valueOf(30))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP).toPlainString()));

        HBox quickRow = new HBox(8, btn100, btn50, btn30);
        quickRow.setAlignment(Pos.CENTER_LEFT);

        Label liveStatusLbl = new Label();
        liveStatusLbl.setWrapText(true);
        liveStatusLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 700;");

        TextField transCodeField = new TextField();
        transCodeField.setPromptText("Mã GD ngân hàng / POS...");
        VBox transCodeBox = labeledBox("Mã giao dịch / Tham chiếu", transCodeField);

        TextField noteField = new TextField();
        noteField.setPromptText("VD: Khách trả đủ khi trả phòng, Cọc 50%...");
        VBox noteBox = labeledBox("Ghi chú thu tiền", noteField);

        HBox extraFieldsRow = new HBox(10, transCodeBox, noteBox);

        CheckBox autoCheckOutBox = new CheckBox("Đồng thời xác nhận Trả phòng (chuyển phòng sang Đang dọn)");
        boolean isStayingBooking = "DANG_O".equalsIgnoreCase(inv.bookingStatus);
        autoCheckOutBox.setVisible(isStayingBooking);
        autoCheckOutBox.setManaged(isStayingBooking);
        autoCheckOutBox.setSelected(isStayingBooking);
        autoCheckOutBox
                .setStyle("-fx-text-fill: #34D399; -fx-font-weight: 700; -fx-font-size: 13px; -fx-padding: 3 0;");

        Runnable refreshLivePreview = () -> {
            BigDecimal entered = parse(amountField.getText());
            PaymentMethodItem pm = methodBox.getValue();
            boolean isCash = isCashMethod(pm);

            if (entered.compareTo(BigDecimal.ZERO) <= 0) {
                liveStatusLbl.setText("⚠️ Vui lòng nhập số tiền lớn hơn 0 ₫.");
                liveStatusLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #F87171;");
            } else if (entered.compareTo(remaining) < 0) {
                BigDecimal debtAfter = remaining.subtract(entered);
                liveStatusLbl.setText("ℹ️ Sau giao dịch còn nợ: " + Util.money(debtAfter) + " (Thanh toán một phần)");
                liveStatusLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #38BDF8;");
                if (isStayingBooking)
                    autoCheckOutBox.setSelected(false);
            } else if (entered.compareTo(remaining) == 0) {
                liveStatusLbl.setText("✓ Quyết toán đủ 100% — Hóa đơn sẽ chuyển sang 'Đã thanh toán'.");
                liveStatusLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #34D399;");
                if (isStayingBooking)
                    autoCheckOutBox.setSelected(true);
            } else {
                if (isCash) {
                    BigDecimal change = entered.subtract(remaining);
                    liveStatusLbl.setText("💵 Tiền mặt đưa dư — Thối lại khách: " + Util.money(change)
                            + " (Ghi nhận thu: " + Util.money(remaining) + ")");
                    liveStatusLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #FBBF24;");
                } else {
                    liveStatusLbl.setText(
                            "⚠️ Số tiền chuyển khoản/ví vượt quá công nợ còn lại (" + Util.money(remaining) + ")!");
                    liveStatusLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #F87171;");
                }
                if (isStayingBooking)
                    autoCheckOutBox.setSelected(true);
            }
        };

        Runnable onMethodChanged = () -> {
            PaymentMethodItem pm = methodBox.getValue();
            boolean isCash = isCashMethod(pm);
            transCodeBox.setVisible(!isCash);
            transCodeBox.setManaged(!isCash);
            if (isCash)
                transCodeField.clear();

            updateQrInfoBox(qrInfoContainer, pm);
            refreshLivePreview.run();
        };

        methodBox.setOnAction(e -> onMethodChanged.run());
        amountField.textProperty().addListener((obs, o, n) -> refreshLivePreview.run());

        Util.runAsync(ApiService::paymentMethods, list -> {
            List<PaymentMethodItem> activeMethods = list.stream()
                    .filter(m -> m.active == null || Boolean.TRUE.equals(m.active))
                    .toList();
            methodBox.getItems().setAll(activeMethods);
            if (!activeMethods.isEmpty()) {
                methodBox.setValue(activeMethods.get(0));
                onMethodChanged.run();
            }
        });

        refreshLivePreview.run();

        inputCard.getChildren().addAll(
                labeledBox("Phương thức thanh toán (*)", methodBox),
                qrInfoContainer,
                labeledBox("Số tiền thanh toán (VNĐ) (*)", new VBox(5, amountField, quickRow, liveStatusLbl)),
                extraFieldsRow,
                autoCheckOutBox);

        form.getChildren().addAll(headerRow, summaryCard, inputCard);

        Util.setScrollableContent(dialog, form, 540);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.setText("Xác nhận thu tiền");
        okBtn.getStyleClass().add("btn-gold");
        Button cancelBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL);
        if (cancelBtn != null)
            cancelBtn.setText("Hủy bỏ");

        okBtn.addEventFilter(ActionEvent.ACTION, ev -> {
            PaymentMethodItem pm = methodBox.getValue();
            if (pm == null) {
                Util.error("Vui lòng chọn phương thức thanh toán.");
                ev.consume();
                return;
            }
            BigDecimal amt = parse(amountField.getText());
            if (amt.compareTo(BigDecimal.ZERO) <= 0) {
                Util.error("Số tiền thanh toán phải lớn hơn 0.");
                ev.consume();
                return;
            }
            boolean isCash = isCashMethod(pm);
            if (!isCash && amt.compareTo(remaining) > 0) {
                Util.error("Với thanh toán chuyển khoản / ví điện tử, số tiền thu không thể lớn hơn số nợ còn lại ("
                        + Util.money(remaining) + ").");
                ev.consume();
                return;
            }

            BigDecimal effectiveAmt = amt.min(remaining);
            String tCode = transCodeField.getText() != null ? transCodeField.getText().trim() : "";
            String note = noteField.getText() != null ? noteField.getText().trim() : "";
            boolean autoCo = isStayingBooking && autoCheckOutBox.isSelected();

            if (isCash && amt.compareTo(remaining) > 0) {
                BigDecimal change = amt.subtract(remaining);
                String changeNote = "Khách đưa " + Util.money(amt) + ", thối lại " + Util.money(change);
                note = note.isBlank() ? changeNote : note + " | " + changeNote;
            }

            final String finalNote = note;
            Util.runAsync(() -> ApiService.payInvoice(inv.id, pm.id, effectiveAmt, tCode, finalNote, autoCo), res -> {
                if (onUpdate != null)
                    onUpdate.run();
            });
        });

        dialog.showAndWait();
    }

    // =========================================================================
    // MODAL 3: TẠO HÓA ĐƠN MỚI — BỐ CỤC 2 CỘT GỌN GÀNG CHUẨN DOANH NGHIỆP
    // =========================================================================
    private static void openCreateInvoiceDialog(Runnable onUpdate) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Lập hóa đơn & Quyết toán lưu trú");
        dialog.getDialogPane().getStylesheets().add(
                InvoicesView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
        dialog.getDialogPane().setStyle("-fx-background-color: #0A0D14;");

        VBox rootForm = new VBox(10);
        rootForm.setPadding(new Insets(12, 16, 10, 16));
        rootForm.setPrefWidth(940);

        // Header Bar gọn đẹp
        HBox topHeader = new HBox(10);
        topHeader.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("🧾  Lập Hóa Đơn & Quyết Toán Lưu Trú");
        title.setStyle("-fx-font-size: 17px; -fx-font-weight: 800; -fx-text-fill: #F59E0B;");
        title.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        Label ruleBadge = new Label("Chỉ áp dụng đơn Đang lưu trú / Đã trả phòng chưa xuất HĐ");
        ruleBadge.setStyle(
                "-fx-background-color: rgba(56, 189, 248, 0.14); -fx-text-fill: #38BDF8; -fx-border-color: rgba(56, 189, 248, 0.45); -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 4 12; -fx-font-size: 12px; -fx-font-weight: 700;");
        topHeader.getChildren().addAll(title, ruleBadge);

        // ── CỘT TRÁI: THÔNG TIN ĐẶT PHÒNG & CHI PHÍ ──────────────────────────
        VBox leftCol = new VBox(10);
        leftCol.setPrefWidth(455);
        HBox.setHgrow(leftCol, Priority.ALWAYS);

        // Card 1: Đơn đặt phòng (Viền Xanh dương Cyan)
        VBox bookingCard = new VBox(7);
        bookingCard.setStyle(
                "-fx-background-color: #111827; -fx-padding: 10 13; -fx-background-radius: 10; -fx-border-color: rgba(56, 189, 248, 0.55); -fx-border-width: 1.2; -fx-border-radius: 10;");

        Label sec1Title = new Label("1. ĐƠN ĐẶT PHÒNG CẦN LẬP HÓA ĐƠN");
        sec1Title.setStyle(
                "-fx-font-size: 12px; -fx-font-weight: 800; -fx-text-fill: #38BDF8; -fx-letter-spacing: 0.3px;");

        ComboBox<Booking> bookingBox = new ComboBox<>();
        bookingBox.setPromptText("— Chọn đơn Đang lưu trú / Đã trả phòng —");
        bookingBox.setMaxWidth(Double.MAX_VALUE);
        bookingBox.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Booking item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
            }
        });
        bookingBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Booking item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "— Chọn đơn Đang lưu trú / Đã trả phòng —" : item.toString());
            }
        });

        Label bookingEmptyHint = new Label();
        bookingEmptyHint.setWrapText(true);
        bookingEmptyHint.setVisible(false);
        bookingEmptyHint.setManaged(false);
        bookingEmptyHint.setStyle("-fx-text-fill: #FBBF24; -fx-font-size: 12.5px; -fx-font-weight: 600;");

        Label bookingSummaryCard = new Label("Chọn đơn đặt phòng để tự động tính số đêm, tiền phòng và dịch vụ.");
        bookingSummaryCard.setWrapText(true);
        bookingSummaryCard.setMaxWidth(Double.MAX_VALUE);
        bookingSummaryCard.setStyle(
                "-fx-background-color: #0B101A; -fx-text-fill: #94A3B8; -fx-padding: 9 12; -fx-background-radius: 6; -fx-border-color: rgba(56, 189, 248, 0.28); -fx-border-radius: 6; -fx-font-size: 13px;");

        bookingCard.getChildren().addAll(sec1Title, bookingBox, bookingEmptyHint, bookingSummaryCard);

        // Card 2: Chi tiết chi phí & Khuyến mãi (Viền Tím Violet)
        VBox feeCard = new VBox(7);
        feeCard.setStyle(
                "-fx-background-color: #111827; -fx-padding: 10 13; -fx-background-radius: 10; -fx-border-color: rgba(139, 92, 246, 0.55); -fx-border-width: 1.2; -fx-border-radius: 10;");

        Label sec2Title = new Label("2. CHI TIẾT CHI PHÍ & KHUYẾN MÃI");
        sec2Title.setStyle(
                "-fx-font-size: 12px; -fx-font-weight: 800; -fx-text-fill: #A78BFA; -fx-letter-spacing: 0.3px;");

        String autoFieldStyle = "-fx-background-color: #0B101A; -fx-border-color: rgba(148, 163, 184, 0.32); -fx-border-radius: 6; -fx-background-radius: 6; -fx-text-fill: #F8FAFC; -fx-font-weight: 800; -fx-font-size: 13.5px;";
        TextField roomFee = new TextField("0");
        roomFee.setEditable(false);
        roomFee.setFocusTraversable(false);
        roomFee.setStyle(autoFieldStyle);
        Label roomFeeHint = new Label("Tự tính: Số đêm × Giá niêm yết");
        roomFeeHint.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #94A3B8;");

        TextField serviceFee = new TextField("0");
        serviceFee.setEditable(false);
        serviceFee.setFocusTraversable(false);
        serviceFee.setStyle(autoFieldStyle);
        Label serviceDetailHint = new Label("Tổng hợp từ chi tiết DV phòng");
        serviceDetailHint.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #94A3B8;");

        TextField penaltyFee = new TextField("0");
        DatePicker date = new DatePicker(LocalDate.now());
        Util.applyVnDateFormat(date);
        date.setDisable(true);
        date.setMaxWidth(Double.MAX_VALUE);
        date.setStyle("-fx-opacity: 0.9;");

        CheckBox earlyCheckoutCalcCheck = new CheckBox("Tính tiền phòng tới hôm nay (khách trả phòng sớm)");
        earlyCheckoutCalcCheck.setStyle("-fx-text-fill: #38BDF8; -fx-font-size: 12px; -fx-font-weight: 600;");
        earlyCheckoutCalcCheck.setVisible(false);
        earlyCheckoutCalcCheck.setManaged(false);

        CheckBox applyTimeSurchargeCheck = new CheckBox("Áp dụng phụ thu nhận sớm / trả muộn (chuẩn KS 14:00 – 12:00)");
        applyTimeSurchargeCheck.setSelected(true);
        applyTimeSurchargeCheck.setStyle("-fx-text-fill: #FBBF24; -fx-font-size: 12px; -fx-font-weight: 600;");

        Label surchargeFormulaLbl = new Label("Chọn đơn đặt phòng để tính tiền phòng & phụ thu chi tiết.");
        surchargeFormulaLbl.setWrapText(true);
        surchargeFormulaLbl.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 11.5px; -fx-padding: 2 0 0 2;");

        ComboBox<Promotion> promoBox = new ComboBox<>();
        promoBox.setPromptText("— Không áp dụng khuyến mãi —");
        promoBox.setMaxWidth(Double.MAX_VALUE);
        promoBox.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Promotion item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
            }
        });
        promoBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Promotion item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "— Không áp dụng khuyến mãi —" : item.toString());
            }
        });

        Promotion noPromo = new Promotion();
        noPromo.id = null;
        noPromo.name = "— Không áp dụng khuyến mãi —";

        feeCard.getChildren().addAll(
                sec2Title,
                new HBox(10,
                        labeledBox("Tiền phòng (VNĐ)", new VBox(2, roomFee, roomFeeHint)),
                        labeledBox("Tiền dịch vụ (VNĐ)", new VBox(2, serviceFee, serviceDetailHint))),
                new HBox(10,
                        labeledBox("Phụ thu / Phạt (VNĐ)", penaltyFee),
                        labeledBox("Ngày lập hóa đơn", date)),
                earlyCheckoutCalcCheck,
                applyTimeSurchargeCheck,
                surchargeFormulaLbl,
                labeledBox("Khuyến mãi áp dụng", promoBox));
        VBox.setVgrow(feeCard, Priority.ALWAYS);
        leftCol.getChildren().addAll(bookingCard, feeCard);

        // ── CỘT PHẢI: TỔNG KẾT & THANH TOÁN ───────────────────────────────────
        VBox rightCol = new VBox(10);
        rightCol.setPrefWidth(450);
        HBox.setHgrow(rightCol, Priority.ALWAYS);

        // Card 3: Tổng kết hóa đơn (Viền Vàng Gold)
        VBox folioSummaryBox = new VBox(5);
        folioSummaryBox.setStyle(
                "-fx-background-color: #111827; -fx-padding: 10 13; -fx-background-radius: 10; -fx-border-color: rgba(245, 158, 11, 0.72); -fx-border-width: 1.4; -fx-border-radius: 10;");

        Label sec3Title = new Label("3. TỔNG KẾT HÓA ĐƠN");
        sec3Title.setStyle(
                "-fx-font-size: 12px; -fx-font-weight: 800; -fx-text-fill: #F59E0B; -fx-letter-spacing: 0.3px;");

        Label subtotalValLbl = new Label("0 ₫");
        Label discountValLbl = new Label("-0 ₫");
        Label grandTotalValLbl = new Label("0 ₫");
        folioSummaryBox.getChildren().addAll(
                sec3Title,
                summaryLine("Tạm tính (Phòng + DV + Phụ thu):", subtotalValLbl, "#E2E8F0", 14),
                summaryLine("Giảm giá khuyến mãi:", discountValLbl, "#F87171", 14),
                new Separator(),
                summaryLine("TỔNG TIỀN HÓA ĐƠN:", grandTotalValLbl, "#10B981", 17.5));

        // Card 4: Hình thức thu tiền & Trả phòng (Viền Xanh ngọc Emerald)
        VBox payCard = new VBox(8);
        payCard.setStyle(
                "-fx-background-color: #111827; -fx-padding: 10 13; -fx-background-radius: 10; -fx-border-color: rgba(16, 185, 129, 0.55); -fx-border-width: 1.2; -fx-border-radius: 10;");
        VBox.setVgrow(payCard, Priority.ALWAYS);

        Label sec4Title = new Label("4. THANH TOÁN & TRẢ PHÒNG");
        sec4Title.setStyle(
                "-fx-font-size: 12px; -fx-font-weight: 800; -fx-text-fill: #34D399; -fx-letter-spacing: 0.3px;");

        RadioButton rbPayFull = new RadioButton("Thu đủ 100%");
        RadioButton rbPayPartial = new RadioButton("Thu một phần");
        RadioButton rbPayLater = new RadioButton("Ghi công nợ");
        ToggleGroup payModeGroup = new ToggleGroup();
        rbPayFull.setToggleGroup(payModeGroup);
        rbPayPartial.setToggleGroup(payModeGroup);
        rbPayLater.setToggleGroup(payModeGroup);
        rbPayFull.setSelected(true);

        String rbStyle = "-fx-text-fill: #E2E8F0; -fx-font-weight: 700; -fx-font-size: 13.5px;";
        rbPayFull.setStyle(rbStyle);
        rbPayPartial.setStyle(rbStyle);
        rbPayLater.setStyle(rbStyle);
        rbPayFull.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        rbPayPartial.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        rbPayLater.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        HBox payModeRow = new HBox(14, rbPayFull, rbPayPartial, rbPayLater);
        payModeRow.setAlignment(Pos.CENTER_LEFT);

        ComboBox<PaymentMethodItem> methodBox = new ComboBox<>();
        methodBox.setPromptText("— Chọn phương thức thanh toán —");
        methodBox.setMaxWidth(Double.MAX_VALUE);
        methodBox.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(PaymentMethodItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null)
                    setText(null);
                else
                    setText(item.name
                            + (item.bankName != null && !item.bankName.isBlank() ? " (" + item.bankName + ")" : ""));
            }
        });
        methodBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(PaymentMethodItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null)
                    setText("— Chọn phương thức thanh toán —");
                else
                    setText(item.name
                            + (item.bankName != null && !item.bankName.isBlank() ? " (" + item.bankName + ")" : ""));
            }
        });

        VBox qrInfoContainer = new VBox();
        qrInfoContainer.setVisible(false);
        qrInfoContainer.setManaged(false);

        TextField paidAmountField = new TextField("0");
        paidAmountField.setStyle("-fx-font-size: 15px; -fx-font-weight: 800; -fx-text-fill: #FBBF24;");
        TextField transCodeField = new TextField();
        transCodeField.setPromptText("Mã GD ngân hàng / POS...");
        VBox transCodeBox = labeledBox("Mã giao dịch", transCodeField);

        TextField payNoteField = new TextField();
        payNoteField.setPromptText("Ghi chú thanh toán (VD: Quyết toán trả phòng...)");

        Label payPreviewLbl = new Label();
        payPreviewLbl.setWrapText(true);
        payPreviewLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 700;");

        VBox paymentDetailsBox = new VBox(8,
                labeledBox("Phương thức thanh toán (*)", methodBox),
                qrInfoContainer,
                new HBox(10, labeledBox("Số tiền thu ngay (VNĐ) (*)", paidAmountField), transCodeBox),
                labeledBox("Ghi chú thanh toán", payNoteField),
                payPreviewLbl);

        CheckBox autoCheckoutCheck = new CheckBox("Đồng thời Trả phòng (chuyển phòng sang Đang dọn)");
        autoCheckoutCheck.setSelected(true);
        autoCheckoutCheck
                .setStyle("-fx-text-fill: #34D399; -fx-font-weight: 700; -fx-font-size: 13px; -fx-padding: 4 0 0 0;");

        payCard.getChildren().addAll(sec4Title, payModeRow, paymentDetailsBox, autoCheckoutCheck);
        rightCol.getChildren().addAll(folioSummaryBox, payCard);

        HBox columnsRow = new HBox(14, leftCol, rightCol);
        columnsRow.setAlignment(Pos.TOP_LEFT);

        rootForm.getChildren().addAll(topHeader, columnsRow);

        final BigDecimal[] currentTotalHolder = new BigDecimal[] { BigDecimal.ZERO };
        final BigDecimal[] currentDiscountHolder = new BigDecimal[] { BigDecimal.ZERO };
        final boolean[] programmaticAmountUpdate = new boolean[] { false };

        Runnable recalcTotals = () -> {
            BigDecimal r = parse(roomFee.getText()).max(BigDecimal.ZERO);
            BigDecimal s = parse(serviceFee.getText()).max(BigDecimal.ZERO);
            BigDecimal p = parse(penaltyFee.getText()).max(BigDecimal.ZERO);
            BigDecimal sub = r.add(s).add(p);

            BigDecimal disc = BigDecimal.ZERO;
            Promotion pr = promoBox.getValue();
            if (pr != null && pr.id != null) {
                if ("PHAN_TRAM".equalsIgnoreCase(pr.discountType) && pr.discountValue != null) {
                    disc = r.add(s).multiply(pr.discountValue).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
                } else if (pr.discountValue != null) {
                    disc = pr.discountValue;
                }
            }
            disc = disc.min(sub).max(BigDecimal.ZERO);
            BigDecimal grandTotal = sub.subtract(disc).max(BigDecimal.ZERO);

            currentDiscountHolder[0] = disc;
            currentTotalHolder[0] = grandTotal;

            subtotalValLbl.setText(Util.money(sub));
            discountValLbl.setText("-" + Util.money(disc));
            grandTotalValLbl.setText(Util.money(grandTotal));

            if (rbPayFull.isSelected()) {
                programmaticAmountUpdate[0] = true;
                paidAmountField.setText(grandTotal.toPlainString());
                paidAmountField.setEditable(false);
                programmaticAmountUpdate[0] = false;
            } else if (rbPayPartial.isSelected()) {
                paidAmountField.setEditable(true);
            }

            if (rbPayLater.isSelected()) {
                paymentDetailsBox.setVisible(false);
                paymentDetailsBox.setManaged(false);
            } else {
                paymentDetailsBox.setVisible(true);
                paymentDetailsBox.setManaged(true);
                BigDecimal enteredPay = parse(paidAmountField.getText());
                PaymentMethodItem pm = methodBox.getValue();
                boolean isCash = isCashMethod(pm);
                transCodeBox.setVisible(!isCash);
                transCodeBox.setManaged(!isCash);

                if (grandTotal.compareTo(BigDecimal.ZERO) == 0) {
                    payPreviewLbl.setText("✓ Tổng hóa đơn bằng 0 ₫ — Trạng thái: Đã thanh toán.");
                    payPreviewLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #34D399;");
                } else if (enteredPay.compareTo(BigDecimal.ZERO) <= 0) {
                    payPreviewLbl.setText("⚠️ Nhập số tiền thu lớn hơn 0 ₫ (hoặc chọn 'Ghi công nợ').");
                    payPreviewLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #F87171;");
                } else if (enteredPay.compareTo(grandTotal) < 0) {
                    BigDecimal rem = grandTotal.subtract(enteredPay);
                    payPreviewLbl.setText("ℹ️ Thu trước " + Util.money(enteredPay) + " · Còn nợ: " + Util.money(rem));
                    payPreviewLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #38BDF8;");
                } else if (enteredPay.compareTo(grandTotal) == 0) {
                    payPreviewLbl.setText("✓ Thu đủ 100% — Trạng thái: Đã thanh toán.");
                    payPreviewLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #34D399;");
                } else {
                    if (isCash) {
                        BigDecimal change = enteredPay.subtract(grandTotal);
                        payPreviewLbl.setText("💵 Tiền mặt đưa dư — Thối lại: " + Util.money(change)
                                + " (Ghi nhận thu: " + Util.money(grandTotal) + ")");
                        payPreviewLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #FBBF24;");
                    } else {
                        payPreviewLbl.setText(
                                "⚠️ Số tiền chuyển khoản vượt quá tổng hóa đơn (" + Util.money(grandTotal) + ")!");
                        payPreviewLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #F87171;");
                    }
                }
            }
        };

        roomFee.textProperty().addListener((obs, o, n) -> recalcTotals.run());
        serviceFee.textProperty().addListener((obs, o, n) -> recalcTotals.run());
        penaltyFee.textProperty().addListener((obs, o, n) -> recalcTotals.run());
        paidAmountField.textProperty().addListener((obs, o, n) -> {
            if (!programmaticAmountUpdate[0])
                recalcTotals.run();
        });
        promoBox.setOnAction(e -> recalcTotals.run());
        payModeGroup.selectedToggleProperty().addListener((obs, o, n) -> recalcTotals.run());
        methodBox.setOnAction(e -> {
            updateQrInfoBox(qrInfoContainer, methodBox.getValue());
            recalcTotals.run();
        });

        // Khi chọn một đơn đặt phòng hoặc thay đổi tùy chọn tính tiền PMS
        Runnable applyPmsBookingPricing = () -> {
            Booking b = bookingBox.getValue();
            if (b == null) {
                return;
            }
            boolean isStaying = "DANG_O".equalsIgnoreCase(b.status) || "DANG_SU_DUNG".equalsIgnoreCase(b.status);
            LocalDate plannedOut = Util.parseFlexibleDate(b.checkOutPlanned);
            boolean canEarlyCheckout = isStaying && (b.actualCheckOut == null || b.actualCheckOut.isBlank())
                    && plannedOut != null && LocalDate.now().isBefore(plannedOut);
            earlyCheckoutCalcCheck.setVisible(canEarlyCheckout);
            earlyCheckoutCalcCheck.setManaged(canEarlyCheckout);
            if (!canEarlyCheckout) {
                earlyCheckoutCalcCheck.setSelected(false);
            }

            boolean calcAsToday = canEarlyCheckout && earlyCheckoutCalcCheck.isSelected();
            boolean useSurcharge = applyTimeSurchargeCheck.isSelected();
            Util.PmsBilling pms = Util.computePmsBilling(b, calcAsToday, useSurcharge);

            roomFee.setText(pms.roomFee.toPlainString());
            roomFeeHint.setText(pms.nights + " đêm × " + Util.money(pms.nightlyRate));
            penaltyFee.setText(pms.surchargeFee.toPlainString());
            surchargeFormulaLbl.setText("• Tiền phòng: " + pms.stayFormulaText + "\n• Phụ thu giờ: " + pms.surchargeDetailText);

            String custName = (b.customer != null && b.customer.fullName != null) ? b.customer.fullName
                    : "Khách vãng lai";
            String custPhone = (b.customer != null && b.customer.phone != null && !b.customer.phone.isBlank())
                    ? " · " + b.customer.phone
                    : "";
            String rName = (b.room != null && b.room.number != null) ? "Phòng " + b.room.number : "—";
            String rtName = (b.room != null && b.room.roomType != null && b.room.roomType.name != null)
                    ? " (" + b.room.roomType.name + ")"
                    : "";
            String actualInInfo = (b.actualCheckIn != null && !b.actualCheckIn.isBlank()) ? b.actualCheckIn : formatDateSafe(b.checkIn);
            String actualOutInfo = (b.actualCheckOut != null && !b.actualCheckOut.isBlank())
                    ? b.actualCheckOut
                    : (calcAsToday ? "Hôm nay (" + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ")"
                            : "Dự kiến " + formatDateSafe(b.checkOutPlanned));
            bookingSummaryCard.setText(
                    "Khách: " + custName + custPhone + "   |   " + rName + rtName + "\n"
                            + "Nhận thực tế: " + actualInInfo + " → Trả: " + actualOutInfo
                            + " (" + pms.nights + " đêm × " + Util.money(pms.nightlyRate) + ") · " + b.statusLabel());
            bookingSummaryCard.setStyle(
                    "-fx-background-color: #0B101A; -fx-text-fill: #E2E8F0; -fx-padding: 9 12; -fx-background-radius: 6; -fx-border-color: #38BDF8; -fx-border-radius: 6; -fx-font-size: 13px;");
            recalcTotals.run();
        };

        earlyCheckoutCalcCheck.setOnAction(e -> applyPmsBookingPricing.run());
        applyTimeSurchargeCheck.setOnAction(e -> applyPmsBookingPricing.run());

        bookingBox.setOnAction(e -> {
            Booking b = bookingBox.getValue();
            if (b != null) {
                applyPmsBookingPricing.run();

                if ("DA_TRA".equalsIgnoreCase(b.status) || "DA_TRA_PHONG".equalsIgnoreCase(b.status)) {
                    autoCheckoutCheck.setSelected(false);
                    autoCheckoutCheck.setDisable(true);
                    autoCheckoutCheck.setText("Đơn đặt phòng này đã ở trạng thái 'Đã trả phòng'");
                } else {
                    autoCheckoutCheck.setDisable(false);
                    autoCheckoutCheck.setSelected(true);
                    autoCheckoutCheck.setText("Đồng thời Trả phòng (chuyển phòng sang Đang dọn)");
                }

                if (b.id != null) {
                    Util.runAsync(() -> ApiService.bookingServiceDetailsByBooking(b.id), details -> {
                        BigDecimal svTotal = details.stream()
                                .map(d -> d.totalPrice != null ? d.totalPrice : BigDecimal.ZERO)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
                        serviceFee.setText(svTotal.toPlainString());
                        serviceDetailHint.setText(details.isEmpty()
                                ? "Chưa dùng thêm dịch vụ"
                                : "Tổng hợp từ " + details.size() + " dịch vụ đã dùng");
                        recalcTotals.run();
                    });
                } else {
                    recalcTotals.run();
                }
            }
        });

        // Chỉ lấy đơn ĐANG_O (Đang lưu trú) và DA_TRA (Đã trả phòng) chưa có hóa đơn
        // hiệu lực!
        Util.runAsync(() -> {
            List<Booking> allBookings = ApiService.bookings();
            List<Invoice> allInvoices = ApiService.invoices();
            Set<Long> invoicedBookingIds = new HashSet<>();
            for (Invoice inv : allInvoices) {
                if (inv.booking != null && inv.booking.id != null && !"DA_HUY".equalsIgnoreCase(inv.paymentStatus)) {
                    invoicedBookingIds.add(inv.booking.id);
                }
            }
            return allBookings.stream()
                    .filter(b -> b.id != null)
                    .filter(b -> {
                        String st = b.status != null ? b.status.toUpperCase() : "";
                        return "DANG_O".equals(st) || "DANG_SU_DUNG".equals(st)
                                || "DA_TRA".equals(st) || "DA_TRA_PHONG".equals(st);
                    })
                    .filter(b -> !invoicedBookingIds.contains(b.id))
                    .sorted((a, b) -> {
                        int pa = bookingPriority(a.status);
                        int pb = bookingPriority(b.status);
                        if (pa != pb)
                            return Integer.compare(pa, pb);
                        return Long.compare(b.id, a.id);
                    })
                    .toList();
        }, eligible -> {
            bookingBox.getItems().setAll(eligible);
            if (eligible.isEmpty()) {
                bookingEmptyHint
                        .setText("ℹ️ Hiện không có đơn 'Đang lưu trú' hoặc 'Đã trả phòng' nào chưa lập hóa đơn.");
                bookingEmptyHint.setVisible(true);
                bookingEmptyHint.setManaged(true);
            } else {
                bookingEmptyHint.setVisible(false);
                bookingEmptyHint.setManaged(false);
                bookingBox.setValue(eligible.get(0));
            }
        });

        // Load active promotions only
        Util.runAsync(ApiService::promotions, list -> {
            List<Promotion> validPromos = new ArrayList<>();
            validPromos.add(noPromo);
            list.stream()
                    .filter(p -> (p.active == null || Boolean.TRUE.equals(p.active)) && !p.isExpired()
                            && !p.isUpcoming())
                    .forEach(validPromos::add);
            promoBox.getItems().setAll(validPromos);
            promoBox.setValue(noPromo);
        });

        // Load active payment methods only
        Util.runAsync(ApiService::paymentMethods, list -> {
            List<PaymentMethodItem> activeMethods = list.stream()
                    .filter(m -> m.active == null || Boolean.TRUE.equals(m.active))
                    .toList();
            methodBox.getItems().setAll(activeMethods);
            if (!activeMethods.isEmpty()) {
                methodBox.setValue(activeMethods.get(0));
                updateQrInfoBox(qrInfoContainer, activeMethods.get(0));
            }
            recalcTotals.run();
        });

        Util.setScrollableContent(dialog, rootForm, 650);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.setText("Lập hóa đơn");
        okBtn.getStyleClass().add("btn-gold");
        Button cancelBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL);
        if (cancelBtn != null)
            cancelBtn.setText("Hủy bỏ");

        recalcTotals.run();

        okBtn.addEventFilter(ActionEvent.ACTION, ev -> {
            Booking b = bookingBox.getValue();
            if (b == null || b.id == null) {
                Util.error("Vui lòng chọn đơn đặt phòng (Đang lưu trú hoặc Đã trả phòng) cần lập hóa đơn.");
                ev.consume();
                return;
            }

            BigDecimal rFee = parse(roomFee.getText());
            BigDecimal sFee = parse(serviceFee.getText());
            BigDecimal pFee = parse(penaltyFee.getText());
            if (rFee.compareTo(BigDecimal.ZERO) < 0 || sFee.compareTo(BigDecimal.ZERO) < 0
                    || pFee.compareTo(BigDecimal.ZERO) < 0) {
                Util.error("Các khoản tiền không được âm.");
                ev.consume();
                return;
            }

            Promotion promo = promoBox.getValue();
            Long promoId = (promo != null && promo.id != null) ? promo.id : null;
            String promoCode = (promo != null && promo.id != null) ? promo.code : null;
            BigDecimal discountAmt = currentDiscountHolder[0];
            BigDecimal grandTotal = currentTotalHolder[0];

            Long pmId = null;
            BigDecimal paidAmt = null;
            String tCode = null;
            String note = null;

            if (!rbPayLater.isSelected() && grandTotal.compareTo(BigDecimal.ZERO) > 0) {
                PaymentMethodItem pm = methodBox.getValue();
                if (pm == null) {
                    Util.error("Vui lòng chọn phương thức thanh toán.");
                    ev.consume();
                    return;
                }
                BigDecimal enteredPay = parse(paidAmountField.getText());
                if (enteredPay.compareTo(BigDecimal.ZERO) <= 0) {
                    Util.error("Số tiền thu ngay phải lớn hơn 0 (hoặc chọn 'Ghi công nợ').");
                    ev.consume();
                    return;
                }
                boolean isCash = isCashMethod(pm);
                if (!isCash && enteredPay.compareTo(grandTotal) > 0) {
                    Util.error("Với thanh toán chuyển khoản / ví điện tử, số tiền thu không thể lớn hơn tổng hóa đơn ("
                            + Util.money(grandTotal) + ").");
                    ev.consume();
                    return;
                }
                pmId = pm.id;
                paidAmt = enteredPay.min(grandTotal);
                tCode = transCodeField.getText() != null ? transCodeField.getText().trim() : null;
                note = payNoteField.getText() != null ? payNoteField.getText().trim() : "";
                if (isCash && enteredPay.compareTo(grandTotal) > 0) {
                    BigDecimal change = enteredPay.subtract(grandTotal);
                    String changeMsg = "Khách đưa " + Util.money(enteredPay) + ", thối lại " + Util.money(change);
                    note = note.isBlank() ? changeMsg : note + " | " + changeMsg;
                }
            }

            String dateStr = date.getValue() != null ? date.getValue().toString() : LocalDate.now().toString();
            boolean autoCo = !autoCheckoutCheck.isDisable() && autoCheckoutCheck.isSelected();

            final Long fPmId = pmId;
            final BigDecimal fPaidAmt = paidAmt;
            final String fTCode = tCode;
            final String fNote = note;

            Util.runAsync(() -> ApiService.createInvoice(
                    b.id, rFee, sFee, pFee, discountAmt, promoId, promoCode,
                    fPmId, fPaidAmt, fTCode, fNote, dateStr, autoCo), res -> {
                        if (onUpdate != null)
                            onUpdate.run();
                    });
        });

        dialog.showAndWait();
    }

    private static int bookingPriority(String status) {
        if (status == null)
            return 3;
        return switch (status.toUpperCase()) {
            case "DANG_O", "DANG_SU_DUNG" -> 0;
            case "DA_TRA", "DA_TRA_PHONG" -> 1;
            case "DAT_TRUOC", "CHO_XAC_NHAN" -> 2;
            default -> 3;
        };
    }

    private static long computeStayNights(String checkInStr, String checkOutStr) {
        try {
            LocalDate in = parseFlexibleDate(checkInStr);
            LocalDate out = parseFlexibleDate(checkOutStr);
            if (in != null && out != null) {
                return Math.max(1L, ChronoUnit.DAYS.between(in, out));
            }
        } catch (Exception ignored) {
        }
        return 1L;
    }

    private static LocalDate parseFlexibleDate(String s) {
        if (s == null || s.isBlank() || "—".equals(s))
            return null;
        String clean = s.trim();
        if (clean.contains(" "))
            clean = clean.substring(0, clean.indexOf(' '));
        if (clean.contains("T"))
            clean = clean.substring(0, clean.indexOf('T'));
        if (clean.contains("/")) {
            String[] p = clean.split("/");
            if (p.length == 3) {
                return LocalDate.of(Integer.parseInt(p[2]), Integer.parseInt(p[1]), Integer.parseInt(p[0]));
            }
        }
        return LocalDate.parse(clean);
    }

    private static boolean isCashMethod(PaymentMethodItem pm) {
        if (pm == null || pm.name == null)
            return true;
        String n = pm.name.trim().toLowerCase();
        return n.contains("tiền mặt") || n.contains("tien mat") || n.equals("cash");
    }

    private static void updateQrInfoBox(VBox container, PaymentMethodItem pm) {
        container.getChildren().clear();
        if (pm == null || isCashMethod(pm)) {
            container.setVisible(false);
            container.setManaged(false);
            return;
        }
        boolean hasBank = (pm.bankName != null && !pm.bankName.isBlank())
                || (pm.accountNumber != null && !pm.accountNumber.isBlank());
        boolean hasQr = pm.qrImage != null && !pm.qrImage.isBlank();
        if (!hasBank && !hasQr) {
            container.setVisible(false);
            container.setManaged(false);
            return;
        }

        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle(
                "-fx-background-color: #0F172A; -fx-padding: 10 12; -fx-background-radius: 8; -fx-border-color: rgba(56, 189, 248, 0.35); -fx-border-radius: 8;");

        if (hasQr) {
            try {
                String fullUrl = pm.qrImage.trim();
                if (!fullUrl.startsWith("http://") && !fullUrl.startsWith("https://")) {
                    if (fullUrl.startsWith("/"))
                        fullUrl = ApiClient.BASE_URL + fullUrl;
                    else {
                        File f = new File(fullUrl);
                        fullUrl = f.exists() ? f.toURI().toString() : ApiClient.BASE_URL + "/" + fullUrl;
                    }
                }
                Image img = new Image(fullUrl, 120, 120, true, true, true);
                ImageView iv = new ImageView(img);
                iv.setFitWidth(76);
                iv.setFitHeight(76);
                iv.setPreserveRatio(true);

                StackPane qrFrame = new StackPane(iv);
                qrFrame.setStyle("-fx-background-color: #FFFFFF; -fx-padding: 4; -fx-background-radius: 6;");
                qrFrame.setMinSize(84, 84);
                qrFrame.setMaxSize(84, 84);
                img.errorProperty().addListener((obs, oldVal, isError) -> {
                    if (Boolean.TRUE.equals(isError)) {
                        Platform.runLater(() -> {
                            qrFrame.setStyle(
                                    "-fx-background-color: #1E293B; -fx-border-color: #334155; -fx-border-radius: 6; -fx-background-radius: 6;");
                            Label errLbl = new Label("QR");
                            errLbl.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 12px; -fx-font-weight: 800;");
                            qrFrame.getChildren().setAll(errLbl);
                        });
                    }
                });
                row.getChildren().add(qrFrame);
            } catch (Exception ignored) {
            }
        }

        VBox details = new VBox(3);
        Label bankLbl = new Label((pm.bankName != null && !pm.bankName.isBlank() ? pm.bankName : pm.name));
        bankLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: #38BDF8;");
        details.getChildren().add(bankLbl);

        if (pm.accountNumber != null && !pm.accountNumber.isBlank()) {
            Label stkLbl = new Label("STK: " + pm.accountNumber);
            stkLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: #F59E0B;");
            details.getChildren().add(stkLbl);
        }
        if (pm.accountHolderName != null && !pm.accountHolderName.isBlank()) {
            Label holderLbl = new Label("Chủ TK: " + pm.accountHolderName);
            holderLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #E2E8F0;");
            details.getChildren().add(holderLbl);
        }
        if (pm.note != null && !pm.note.isBlank()) {
            Label noteLbl = new Label(pm.note);
            noteLbl.setWrapText(true);
            noteLbl.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #94A3B8;");
            details.getChildren().add(noteLbl);
        }

        HBox.setHgrow(details, Priority.ALWAYS);
        row.getChildren().add(details);
        container.getChildren().add(row);
        container.setVisible(true);
        container.setManaged(true);
    }

    private static VBox metricMiniBox(String title, String val, String colorHex, String borderColorHex) {
        VBox b = new VBox(3);
        String border = (borderColorHex != null && !borderColorHex.isBlank()) ? borderColorHex : "#1E293B";
        b.setStyle("-fx-background-color: #0B101A; -fx-padding: 9 11; -fx-background-radius: 7; -fx-border-color: "
                + border + "; -fx-border-width: 1.2; -fx-border-radius: 7;");
        HBox.setHgrow(b, Priority.ALWAYS);
        Label l = new Label(title);
        l.setStyle("-fx-font-size: 11.5px; -fx-font-weight: 700; -fx-text-fill: #94A3B8;");
        Label v = new Label(val);
        v.setStyle("-fx-font-size: 15px; -fx-font-weight: 800; -fx-text-fill: " + colorHex + ";");
        b.getChildren().addAll(l, v);
        return b;
    }

    private static HBox summaryLine(String label, Label valueLabel, String colorHex, double fontSize) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        Label l = new Label(label);
        l.setStyle(
                "-fx-font-size: " + Math.max(13.0, fontSize - 1) + "px; -fx-font-weight: 700; -fx-text-fill: #CBD5E1;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        valueLabel
                .setStyle("-fx-font-size: " + fontSize + "px; -fx-font-weight: 800; -fx-text-fill: " + colorHex + ";");
        row.getChildren().addAll(l, sp, valueLabel);
        return row;
    }

    // =========================================================================
    // EXPORT CSV
    // =========================================================================
    private static void exportCsv(List<Invoice> list) {
        if (list == null || list.isEmpty()) {
            Util.info("Không có dữ liệu hóa đơn để xuất.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Lưu file danh sách hóa đơn");
        fileChooser.setInitialFileName("DanhSachHoaDon_LotusStay_" + LocalDate.now() + ".csv");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files (*.csv)", "*.csv"));

        File file = fileChooser.showSaveDialog(null);
        if (file != null) {
            try (PrintWriter writer = new PrintWriter(file, StandardCharsets.UTF_8)) {
                // BOM UTF-8 for Excel
                writer.write('\ufeff');
                writer.println(
                        "STT đặt phòng,Khách hàng,Số điện thoại,Số phòng,Tiền phòng,Tiền dịch vụ,Phụ thu,Giảm giá,Tổng cộng,Đã thu,Còn lại,Trạng thái,Nhân viên,Ngày tạo,Ngày sửa");
                for (Invoice inv : list) {
                    String bCode = inv.booking != null && inv.booking.id != null ? String.valueOf(inv.booking.id) : "";
                    String cName = inv.customer != null && inv.customer.fullName != null
                            ? escapeCsv(inv.customer.fullName)
                            : "Khách vãng lai";
                    String cPhone = inv.customer != null && inv.customer.phone != null ? inv.customer.phone : "";
                    String room = inv.room != null && inv.room.number != null ? "P" + inv.room.number : "";
                    String rFee = inv.roomFee != null ? inv.roomFee.toPlainString() : "0";
                    String sFee = inv.serviceFee != null ? inv.serviceFee.toPlainString() : "0";
                    String penFee = inv.penaltyFee != null ? inv.penaltyFee.toPlainString() : "0";
                    String discFee = inv.discountFee != null ? inv.discountFee.toPlainString() : "0";
                    String total = inv.total != null ? inv.total.toPlainString() : "0";
                    String paid = inv.paidAmount != null ? inv.paidAmount.toPlainString() : "0";
                    String rem = inv.remainingAmount != null ? inv.remainingAmount.toPlainString() : "0";
                    String status = inv.paymentStatusLabel();
                    String staffName = inv.staffName != null && !inv.staffName.isBlank() ? escapeCsv(inv.staffName)
                            : "";
                    String created = formatDateTime(
                            inv.createdAt != null && !inv.createdAt.isBlank() ? inv.createdAt : inv.issuedDate);
                    String modified = formatDateTime(inv.modifiedAt);

                    writer.println(String.join(",",
                            bCode, cName, cPhone, room, rFee, sFee, penFee, discFee, total, paid, rem, status,
                            staffName, created, modified));
                }
                Util.info("Xuất file CSV thành công tại: " + file.getAbsolutePath());
            } catch (Exception ex) {
                Util.info("Lỗi khi xuất file: " + ex.getMessage());
            }
        }
    }

    private static String escapeCsv(String val) {
        if (val == null)
            return "";
        if (val.contains(",") || val.contains("\"") || val.contains("\n")) {
            return "\"" + val.replace("\"", "\"\"") + "\"";
        }
        return val;
    }

    // =========================================================================
    // HELPERS
    // =========================================================================
    private static HBox detailLine(String label, String value, String valColor, boolean highlight) {
        HBox box = new HBox(10);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(1, 0, 1, 0));

        Label l = new Label(label);
        l.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #94A3B8; -fx-font-weight: 600;");
        l.setMinWidth(Region.USE_PREF_SIZE);
        l.setPrefWidth(158);
        l.setWrapText(false);

        Label v = new Label(value != null && !value.isBlank() ? value : "—");
        if (highlight) {
            v.setStyle("-fx-font-size: 13px; -fx-font-weight: 800; -fx-text-fill: " + valColor
                    + "; -fx-background-color: rgba(252, 211, 77, 0.14); -fx-padding: 3 10; -fx-background-radius: 6; -fx-border-color: rgba(252, 211, 77, 0.4); -fx-border-radius: 6;");
        } else {
            v.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: " + valColor + ";");
        }
        v.setWrapText(true);
        HBox.setHgrow(v, Priority.ALWAYS);

        box.getChildren().addAll(l, v);
        return box;
    }

    private static BigDecimal safeVal(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    private static HBox infoLine(String label, String value) {
        return infoLine(label, value, "#FFFFFF", false);
    }

    private static HBox infoLine(String label, String value, String valColor) {
        return infoLine(label, value, valColor, false);
    }

    private static HBox infoLine(String label, String value, String valColor, boolean highlight) {
        HBox box = new HBox(12);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(2, 0, 2, 0));

        Label l = new Label(label);
        l.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #94A3B8; -fx-font-weight: 600;");
        l.setMinWidth(210);
        l.setPrefWidth(210);
        l.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        l.setWrapText(false);

        Label v = new Label(value);
        if (highlight) {
            v.setStyle("-fx-font-size: 13.5px; -fx-font-weight: 800; -fx-text-fill: " + valColor
                    + "; -fx-background-color: rgba(252, 211, 77, 0.12); -fx-padding: 3 10; -fx-background-radius: 6; -fx-border-color: rgba(252, 211, 77, 0.35); -fx-border-radius: 6;");
        } else {
            v.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: " + valColor + ";");
        }
        v.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        v.setWrapText(false);

        box.getChildren().addAll(l, v);
        return box;
    }

    private static String formatDateSafe(String isoOrSlash) {
        if (isoOrSlash == null || isoOrSlash.isBlank() || "—".equals(isoOrSlash))
            return "—";
        try {
            if (isoOrSlash.contains("-")) {
                String[] p = isoOrSlash.trim().split("T")[0].split("-");
                if (p.length == 3)
                    return p[2] + "/" + p[1] + "/" + p[0];
            }
        } catch (Exception ignored) {
        }
        return isoOrSlash;
    }

    private static HBox chargeRow(String name, String amount) {
        return chargeRow(name, amount, "#FFFFFF");
    }

    private static HBox chargeRow(String name, String amount, String amtColor) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(6, 12, 6, 12));
        row.setStyle("-fx-background-color: rgba(255, 255, 255, 0.03); -fx-background-radius: 6;");

        Label n = new Label(name);
        n.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #E2E8F0;");
        n.setWrapText(true);

        Region s = new Region();
        HBox.setHgrow(s, Priority.ALWAYS);

        Label a = new Label(amount);
        a.setStyle("-fx-font-size: 13.5px; -fx-font-weight: 800; -fx-text-fill: " + amtColor + ";");
        a.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        row.getChildren().addAll(n, s, a);
        return row;
    }

    private static HBox chargeRowBold(String name, String amount, String color, double fontSize) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(3, 0, 3, 0));

        Label n = new Label(name);
        n.setStyle("-fx-font-size: " + (fontSize - 1.5) + "px; -fx-font-weight: 700; -fx-text-fill: #E2E8F0;");
        n.setWrapText(true);

        Region s = new Region();
        HBox.setHgrow(s, Priority.ALWAYS);

        Label a = new Label(amount);
        a.setStyle("-fx-font-size: " + fontSize + "px; -fx-font-weight: 900; -fx-text-fill: " + color + ";");
        a.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        row.getChildren().addAll(n, s, a);
        return row;
    }

    private static BigDecimal parse(String s) {
        try {
            return new BigDecimal(s.trim().isEmpty() ? "0" : s.trim().replaceAll("[,.]", ""));
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private static VBox labeledBox(String label, Node field) {
        Label l = new Label(label);
        l.getStyleClass().add("form-label");
        l.setStyle(
                "-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 13.5px; -fx-font-weight: 700; -fx-text-fill: #E2E8F0; -fx-padding: 0 0 2 0;");
        l.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        l.setWrapText(false);
        VBox box = new VBox(5, l, field);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private static String formatDateTime(String raw) {
        if (raw == null || raw.isBlank() || "—".equals(raw))
            return "—";
        try {
            int dot = raw.indexOf('.');
            String clean = dot > 0 ? raw.substring(0, dot) : raw;
            LocalDateTime ldt = LocalDateTime.parse(clean);
            return ldt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        } catch (Exception e1) {
            try {
                LocalDate ld = LocalDate.parse(raw);
                return ld.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            } catch (Exception ignored) {
            }
        }
        return raw;
    }
}
