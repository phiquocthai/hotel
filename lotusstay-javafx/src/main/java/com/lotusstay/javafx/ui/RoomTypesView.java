package com.lotusstay.javafx.ui;

import com.lotusstay.javafx.model.RoomType;
import com.lotusstay.javafx.net.ApiClient;
import com.lotusstay.javafx.net.ApiService;
import com.lotusstay.javafx.net.Session;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.util.List;

public class RoomTypesView {

    public static BorderPane build() {
        final Runnable[] reloadPageRef = new Runnable[1];
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: transparent;");

        VBox card = new VBox(16);
        card.getStyleClass().add("panel");
        VBox.setVgrow(card, Priority.ALWAYS);

        // Header info
        HBox headerRow = new HBox(12);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Quản lý loại phòng");
        title.getStyleClass().add("section-title");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 700;");

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        headerRow.getChildren().addAll(title, topSpacer);

        // Data collection
        ObservableList<RoomType> masterData = FXCollections.observableArrayList();

        // Top Toolbar với bộ lọc đa tiêu chí chuẩn: Tìm tên, Số người, Khoảng giá (Từ - Đến + Slider kéo)
        TextField search = new TextField();
        search.setPromptText("🔍 Tìm theo tên loại phòng...");
        search.setPrefWidth(260);
        search.setMinWidth(200);
        search.setPrefHeight(38);

        ComboBox<String> guestsFilter = new ComboBox<>();
        guestsFilter.getItems().addAll("Tất cả số khách", "1 người", "2 người", "3 người", "4 người", "5+ người");
        guestsFilter.setValue("Tất cả số khách");
        guestsFilter.setMinWidth(150);
        guestsFilter.setPrefWidth(150);
        guestsFilter.setPrefHeight(38);

        TextField minPrice = new TextField();
        minPrice.setPromptText("Giá từ (đ)");
        minPrice.setPrefWidth(140);
        minPrice.setMinWidth(130);
        minPrice.setPrefHeight(38);

        Label rangeDash = new Label("—");
        rangeDash.setStyle("-fx-text-fill: #94A3B8; -fx-font-weight: 700;");

        TextField maxPrice = new TextField();
        maxPrice.setPromptText("Giá đến (đ)");
        maxPrice.setPrefWidth(140);
        maxPrice.setMinWidth(130);
        maxPrice.setPrefHeight(38);

        // Thanh trượt mức giá trực quan
        Slider priceSlider = new Slider(0, 3000000, 3000000);
        priceSlider.setPrefWidth(160);
        priceSlider.setMinWidth(140);
        priceSlider.setBlockIncrement(50000);
        Label sliderLabel = new Label("Trần giá: Tất cả");
        sliderLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #F59E0B; -fx-font-weight: 700;");

        VBox sliderBox = new VBox(2, sliderLabel, priceSlider);
        sliderBox.setAlignment(Pos.CENTER_LEFT);

        // Kéo thanh trượt chỉ cập nhật hiển thị, không tự động gửi request cho tới khi bấm Tìm kiếm
        priceSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            double v = newVal.doubleValue();
            if (v >= 2950000) {
                sliderLabel.setText("Trần giá: Tất cả");
                maxPrice.clear();
            } else {
                long rounded = Math.round(v / 50000.0) * 50000;
                sliderLabel.setText("Trần: " + Util.money(BigDecimal.valueOf(rounded)));
                maxPrice.setText(String.valueOf(rounded));
            }
        });

        Button searchBtn = new Button("Tìm kiếm");
        searchBtn.getStyleClass().add("btn-outline");
        searchBtn.setGraphic(IconUtils.icon("search", 13, Color.web("#94A3B8")));
        searchBtn.setMinWidth(Region.USE_PREF_SIZE);

        Button refreshBtn = new Button("Làm mới");
        refreshBtn.getStyleClass().add("btn-outline");
        refreshBtn.setGraphic(IconUtils.icon("refresh", 13, Color.web("#94A3B8")));
        refreshBtn.setMinWidth(Region.USE_PREF_SIZE);

        Button addBtn = new Button("Thêm loại phòng");
        addBtn.getStyleClass().add("btn-gold");
        addBtn.setGraphic(IconUtils.icon("plus", 14, Color.web("#0A0D14")));
        addBtn.setMinWidth(Region.USE_PREF_SIZE);
        addBtn.setVisible(Session.canManageRoomTypes());
        addBtn.setManaged(Session.canManageRoomTypes());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        ComboBox<String> sortOrder = new ComboBox<>();
        sortOrder.getItems().addAll("STT tăng dần", "STT giảm dần");
        sortOrder.setValue("STT tăng dần");

        HBox toolbar = new HBox(8, search, guestsFilter, minPrice, rangeDash, maxPrice, sliderBox, searchBtn, refreshBtn, spacer, addBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        // Table
        TableView<RoomType> table = new TableView<>();
        table.getStyleClass().add("table-view");
        table.setItems(masterData);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPlaceholder(new Label("Chưa có loại phòng nào trong hệ thống."));

        TableColumn<RoomType, String> idCol = new TableColumn<>();
        idCol.setMinWidth(82);
        idCol.setPrefWidth(88);
        Label idHeader = new Label("STT ▲");
        idHeader.setStyle("-fx-font-weight: 800; -fx-cursor: hand; -fx-text-fill: #FFFFFF; -fx-font-size: 13px;");
        idCol.setGraphic(idHeader);
        idCol.setSortable(false);
        idCol.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().id)));
        idCol.setStyle("-fx-font-weight: 800; -fx-alignment: CENTER_LEFT; -fx-font-size: 13.5px; -fx-text-fill: #FFFFFF;");

        idHeader.setOnMouseClicked(e -> {
            if ("STT tăng dần".equals(sortOrder.getValue())) {
                sortOrder.setValue("STT giảm dần");
            } else {
                sortOrder.setValue("STT tăng dần");
            }
        });
        sortOrder.valueProperty().addListener((obs, oldV, newV) -> {
            idHeader.setText("STT " + ("STT giảm dần".equals(newV) ? "▼" : "▲"));
            if (reloadPageRef[0] != null) reloadPageRef[0].run();
        });

        TableColumn<RoomType, String> nameCol = new TableColumn<>("Tên loại phòng");
        nameCol.setMinWidth(220);
        nameCol.setPrefWidth(240);
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().name != null ? d.getValue().name : "—"));
        nameCol.setStyle("-fx-font-weight: 800;");

        TableColumn<RoomType, Node> imageCol = new TableColumn<>("Ảnh");
        imageCol.setMinWidth(100);
        imageCol.setPrefWidth(115);
        imageCol.setSortable(false);
        imageCol.setCellValueFactory(d -> {
            RoomType rt = d.getValue();
            boolean hasImg = rt.imagePath != null && !rt.imagePath.isBlank() && !"null".equalsIgnoreCase(rt.imagePath.trim());
            return new SimpleObjectProperty<>(
                    createRoomTypeThumbnail(rt.imagePath, 54, 38, hasImg ? () -> showImagePreviewModal(rt) : null)
            );
        });
        imageCol.setStyle("-fx-alignment: CENTER;");

        TableColumn<RoomType, String> priceCol = new TableColumn<>("Giá cơ bản (VNĐ)");
        priceCol.setMinWidth(170);
        priceCol.setPrefWidth(180);
        priceCol.setCellValueFactory(d -> new SimpleStringProperty(Util.money(d.getValue().basePrice)));
        priceCol.setStyle("-fx-font-weight: 800; -fx-text-fill: #10B981; -fx-font-size: 14px;");

        TableColumn<RoomType, String> guestsCol = new TableColumn<>("Số người tối đa");
        guestsCol.setMinWidth(165);
        guestsCol.setPrefWidth(175);
        guestsCol.setCellValueFactory(d -> new SimpleStringProperty(
                (d.getValue().maxGuests != null ? d.getValue().maxGuests : 2) + " người"));
        guestsCol.setStyle("-fx-alignment: CENTER_LEFT; -fx-font-weight: 600;");

        TableColumn<RoomType, String> statusCol = new TableColumn<>("Trạng thái");
        statusCol.setMinWidth(145);
        statusCol.setPrefWidth(155);
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().active ? "Đang áp dụng" : "Tạm ngưng"));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    boolean act = "Đang áp dụng".equalsIgnoreCase(item);
                    Label badge = new Label(item);
                    badge.getStyleClass().addAll("badge", act ? "badge-trong" : "badge-bao_tri");
                    badge.setStyle("-fx-font-size: 12px; -fx-font-weight: 800; -fx-padding: 4 12;");
                    setGraphic(badge);
                    setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        // ── THANH PHÂN TRANG HIỆN ĐẠI ──────────────────────────────────────────
        HBox paginationBar = new HBox(12);
        paginationBar.setAlignment(Pos.CENTER_LEFT);
        paginationBar.setPadding(new Insets(10, 8, 4, 8));
        paginationBar.setStyle("-fx-background-color: transparent;");

        Label recordInfoLabel = new Label("Hiển thị 0 loại phòng");
        recordInfoLabel.setStyle("-fx-font-family: 'Inter', sans-serif; -fx-font-size: 13px; -fx-text-fill: #94A3B8; -fx-font-weight: 600;");

        Label sizeLabel = new Label("Số bản ghi / trang:");
        sizeLabel.setStyle("-fx-font-family: 'Inter', sans-serif; -fx-font-size: 12.5px; -fx-text-fill: #94A3B8; -fx-font-weight: 500;");

        final int DEFAULT_PAGE_SIZE = 10;
        ComboBox<Integer> pageSizeCombo = new ComboBox<>(FXCollections.observableArrayList(5, 10, 15, 20));
        pageSizeCombo.setValue(DEFAULT_PAGE_SIZE);
        pageSizeCombo.setStyle(
                "-fx-background-color: #1E293B; -fx-border-color: rgba(148, 163, 184, 0.3); " +
                "-fx-border-radius: 6; -fx-background-radius: 6; -fx-pref-height: 28px; -fx-font-size: 12px; -fx-cursor: hand;"
        );

        HBox leftPagingBox = new HBox(16, recordInfoLabel, sizeLabel, pageSizeCombo);
        leftPagingBox.setAlignment(Pos.CENTER_LEFT);

        Region pagSpacer = new Region();
        HBox.setHgrow(pagSpacer, Priority.ALWAYS);

        HBox pageButtonsBox = new HBox(6);
        pageButtonsBox.setAlignment(Pos.CENTER_RIGHT);

        paginationBar.getChildren().addAll(leftPagingBox, pagSpacer, pageButtonsBox);

        int[] currentPage = new int[]{1};
        int[] currentPageSize = new int[]{DEFAULT_PAGE_SIZE};

        @SuppressWarnings("unchecked")
        java.util.function.Consumer<Integer>[] loadPageHolder = new java.util.function.Consumer[1];
        reloadPageRef[0] = () -> loadPageHolder[0].accept(1);
        loadPageHolder[0] = targetPage -> {
            currentPage[0] = Math.max(1, targetPage);
            String q = search.getText() == null ? "" : search.getText().trim();
            String guestVal = guestsFilter.getValue();
            Integer maxGuests = null;
            if (guestVal != null && !"Tất cả số khách".equals(guestVal)) {
                if ("1 người".equals(guestVal)) maxGuests = 1;
                else if ("2 người".equals(guestVal)) maxGuests = 2;
                else if ("3 người".equals(guestVal)) maxGuests = 3;
                else if ("4 người".equals(guestVal)) maxGuests = 4;
                else if ("5+ người".equals(guestVal)) maxGuests = 5;
            }

            BigDecimal minVal = null;
            try {
                if (minPrice.getText() != null && !minPrice.getText().trim().isEmpty()) {
                    minVal = new BigDecimal(minPrice.getText().trim().replaceAll("[^0-9.]", ""));
                }
            } catch (Exception ignored) {}

            BigDecimal maxVal = null;
            try {
                if (maxPrice.getText() != null && !maxPrice.getText().trim().isEmpty()) {
                    maxVal = new BigDecimal(maxPrice.getText().trim().replaceAll("[^0-9.]", ""));
                }
            } catch (Exception ignored) {}

            final BigDecimal fMin = minVal;
            final BigDecimal fMax = maxVal;
            final Integer fMaxG = maxGuests;

            String sDir = "STT giảm dần".equals(sortOrder.getValue()) ? "desc" : "asc";
            Util.runAsync(() -> ApiService.roomTypePage(currentPage[0], currentPageSize[0], q, fMaxG, fMin, fMax, sDir), page -> {
                masterData.setAll(page.getContent() != null ? page.getContent() : List.of());
                table.scrollTo(0);

                int totalPages = Math.max(1, page.totalPages);
                long totalElements = page.totalElements;
                currentPage[0] = page.pageNo;

                if (totalElements == 0) {
                    recordInfoLabel.setText("Hiển thị 0 loại phòng");
                } else {
                    int from = (page.pageNo - 1) * page.pageSize + 1;
                    int to = (int) Math.min((long) page.pageNo * page.pageSize, totalElements);
                    recordInfoLabel.setText("Hiển thị " + from + " – " + to + " trên tổng " + totalElements + " loại phòng");
                }

                renderPageButtons(pageButtonsBox, currentPage[0], totalPages, newPage -> loadPageHolder[0].accept(newPage));
            });
        };

        Runnable loadCurrentPage = () -> loadPageHolder[0].accept(currentPage[0]);
        Runnable doSearch = () -> loadPageHolder[0].accept(1);

        searchBtn.setOnAction(e -> doSearch.run());
        search.setOnAction(e -> doSearch.run());
        minPrice.setOnAction(e -> doSearch.run());
        maxPrice.setOnAction(e -> doSearch.run());

        refreshBtn.setOnAction(e -> {
            search.clear();
            guestsFilter.setValue("Tất cả số khách");
            minPrice.clear();
            maxPrice.clear();
            priceSlider.setValue(3000000);
            sliderLabel.setText("Trần giá: Tất cả");
            sortOrder.setValue("STT tăng dần");
            doSearch.run();
        });

        pageSizeCombo.setOnAction(e -> {
            Integer sz = pageSizeCombo.getValue();
            if (sz != null && sz != currentPageSize[0]) {
                currentPageSize[0] = sz;
                doSearch.run();
            }
        });

        // Column Thao tác: Sửa, Xóa (Wireframe Image 3)
        TableColumn<RoomType, Void> actionCol = new TableColumn<>("Thao tác");
        actionCol.setMinWidth(180);
        actionCol.setPrefWidth(190);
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
                    RoomType rt = getTableView().getItems().get(getIndex());
                    openRoomTypeDialog(rt, loadCurrentPage);
                });

                delBtn.setOnAction(e -> {
                    RoomType rt = getTableView().getItems().get(getIndex());
                    confirmDelete(rt, loadCurrentPage);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        // Thứ tự cột: STT -> Ảnh -> Tên loại phòng -> Giá cơ bản -> Số người tối đa -> Trạng thái -> Thao tác
        table.getColumns().addAll(idCol, imageCol, nameCol, priceCol, guestsCol, statusCol, actionCol);

        // Initial load
        doSearch.run();

        addBtn.setOnAction(e -> openRoomTypeDialog(null, loadCurrentPage));

        card.getChildren().addAll(headerRow, toolbar, table, paginationBar);
        root.setCenter(card);
        return root;
    }

    private static void confirmDelete(RoomType rt, Runnable reload) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Xác nhận xóa loại phòng");
        alert.setHeaderText("Bạn có chắc chắn muốn xóa loại phòng " + rt.name + " (STT: #" + rt.id + ")?");
        alert.setContentText("Lưu ý: Không thể xóa nếu loại phòng này đang được gán cho các phòng trong khách sạn.");
        Util.applyTheme(alert);
        alert.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> {
            Util.runAsyncVoid(() -> ApiService.deleteRoomType(rt.id), reload);
        });
    }

    private static void openRoomTypeDialog(RoomType existing, Runnable reload) {
        boolean isEdit = existing != null;
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Cập nhật loại phòng" : "Thêm mới loại phòng");
        dialog.getDialogPane().getStylesheets().add(
                RoomTypesView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
        dialog.getDialogPane().setStyle("-fx-background-color: #0A0D14;");

        HBox banner = Util.createDialogTopBanner(
                isEdit ? "Cập nhật loại phòng" : "Thêm mới loại phòng",
                "Danh mục Loại phòng",
                "#38BDF8");

        TextField name = new TextField(isEdit ? existing.name : "");
        name.setPromptText("Tên loại phòng (VD: Phòng Deluxe Suite, tối đa 50 ký tự)");

        TextField price = new TextField(isEdit && existing.basePrice != null ? existing.basePrice.stripTrailingZeros().toPlainString() : "500000");
        price.setPromptText("Giá cơ bản theo đêm (VNĐ)");
        price.setStyle("-fx-font-weight: 800; -fx-text-fill: #FBBF24;");

        TextField maxGuests = new TextField(isEdit && existing.maxGuests != null ? String.valueOf(existing.maxGuests) : "2");
        maxGuests.setPromptText("VD: 2, 4");
        maxGuests.setStyle("-fx-font-weight: 800; -fx-text-fill: #38BDF8;");

        Label pricePreviewLbl = new Label();
        pricePreviewLbl.setStyle("-fx-font-size: 12.5px; -fx-font-weight: 700; -fx-text-fill: #34D399;");
        Runnable updatePricePreview = () -> {
            try {
                String raw = price.getText() != null ? price.getText().trim().replaceAll("[^0-9.]", "") : "";
                if (!raw.isEmpty()) {
                    pricePreviewLbl.setText("Giá niêm yết: " + Util.money(new BigDecimal(raw)) + " / đêm");
                    return;
                }
            } catch (Exception ignored) {}
            pricePreviewLbl.setText("Giá niêm yết: — / đêm");
        };
        price.textProperty().addListener((o, ov, nv) -> updatePricePreview.run());
        updatePricePreview.run();

        VBox infoCard = Util.createSectionCard("1. THÔNG TIN CƠ BẢN & ĐỊNH GIÁ", "#38BDF8");
        VBox priceBox = labeledBox("Giá cơ bản / đêm (VNĐ) (*)", price);
        HBox.setHgrow(priceBox, Priority.ALWAYS);
        VBox guestBox = labeledBox("Số người tối đa (*)", maxGuests);
        guestBox.setPrefWidth(155);
        infoCard.getChildren().addAll(
                labeledBox("Tên loại phòng (*)", name),
                new HBox(12, priceBox, guestBox),
                pricePreviewLbl);

        // ── Chọn / Upload ảnh loại phòng ──
        String existingImage = isEdit && existing.imagePath != null && !"null".equalsIgnoreCase(existing.imagePath.trim())
                ? existing.imagePath.trim() : "";
        boolean hasExistingImage = !existingImage.isBlank();

        File[] chosenImageFile = new File[1];
        boolean[] imageRemoved = new boolean[1];

        StackPane imgPreviewBox = new StackPane();
        imgPreviewBox.getChildren().add(createRoomTypeThumbnail(existingImage, 112, 76, null));

        Button chooseImgBtn = new Button(hasExistingImage ? "Đổi ảnh" : "Chọn ảnh");
        chooseImgBtn.getStyleClass().add("btn-outline");
        chooseImgBtn.setStyle("-fx-font-size: 12px; -fx-padding: 6 14;");

        Button removeImgBtn = new Button("Xóa ảnh");
        removeImgBtn.getStyleClass().add("btn-danger");
        removeImgBtn.setStyle("-fx-font-size: 12px; -fx-padding: 6 12;");
        removeImgBtn.setVisible(hasExistingImage);
        removeImgBtn.setManaged(hasExistingImage);

        Label imgHint = new Label("Hỗ trợ PNG, JPG, JPEG, WEBP (tối đa 10MB)");
        imgHint.setStyle("-fx-font-size: 11px; -fx-text-fill: #94A3B8;");

        chooseImgBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Chọn ảnh đại diện cho loại phòng");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                    "File ảnh (*.png, *.jpg, *.jpeg, *.gif, *.webp, *.bmp)",
                    "*.png", "*.jpg", "*.jpeg", "*.gif", "*.webp", "*.bmp",
                    "*.PNG", "*.JPG", "*.JPEG", "*.WEBP"
            ));
            File f = fc.showOpenDialog(dialog.getDialogPane().getScene().getWindow());
            if (f != null) {
                if (f.length() > 10L * 1024 * 1024) {
                    Util.error("Dung lượng ảnh không được vượt quá 10MB.");
                    return;
                }
                chosenImageFile[0] = f;
                imageRemoved[0] = false;
                ImageView iv = new ImageView(new Image(f.toURI().toString(), 224, 152, true, true));
                iv.setFitWidth(112);
                iv.setFitHeight(76);
                iv.setPreserveRatio(false);
                Rectangle clip = new Rectangle(112, 76);
                clip.setArcWidth(10);
                clip.setArcHeight(10);
                iv.setClip(clip);

                StackPane previewWrap = new StackPane(iv);
                previewWrap.setMinSize(112, 76);
                previewWrap.setPrefSize(112, 76);
                previewWrap.setMaxSize(112, 76);
                previewWrap.setStyle("-fx-background-color: #0F172A; -fx-border-color: #475569; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8;");
                imgPreviewBox.getChildren().setAll(previewWrap);

                chooseImgBtn.setText("Đổi ảnh");
                removeImgBtn.setText("Bỏ chọn");
                removeImgBtn.setVisible(true);
                removeImgBtn.setManaged(true);
            }
        });

        removeImgBtn.setOnAction(e -> {
            chosenImageFile[0] = null;
            imageRemoved[0] = true;
            imgPreviewBox.getChildren().setAll(createRoomTypeThumbnail(null, 112, 76, null));
            chooseImgBtn.setText("Chọn ảnh");
            removeImgBtn.setVisible(false);
            removeImgBtn.setManaged(false);
        });

        HBox imgBtnRow = new HBox(8, chooseImgBtn, removeImgBtn);
        imgBtnRow.setAlignment(Pos.CENTER_LEFT);
        VBox imgActionsCol = new VBox(8, imgBtnRow, imgHint);
        imgActionsCol.setAlignment(Pos.CENTER_LEFT);

        HBox imgRow = new HBox(14, imgPreviewBox, imgActionsCol);
        imgRow.setAlignment(Pos.CENTER_LEFT);

        VBox imageCard = Util.createSectionCard("2. HÌNH ẢNH MINH HỌA LOẠI PHÒNG", "#A78BFA");
        imageCard.getChildren().add(imgRow);

        VBox form = new VBox(12, banner, infoCard, imageCard);
        form.setPadding(new Insets(16, 20, 14, 20));
        form.setPrefWidth(520);

        Util.setScrollableContent(dialog, form, 540);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
        Util.styleDialogButtons(dialog, isEdit ? "Lưu thay đổi" : "Thêm loại phòng", "Hủy bỏ");

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        if (okBtn != null) {
            okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
                String nameVal = name.getText().trim();
                if (nameVal.isBlank()) {
                    Util.error("Tên loại phòng không được để trống.");
                    ev.consume();
                    return;
                }
                if (nameVal.length() > 50) {
                    Util.error("Tên loại phòng không được vượt quá 50 ký tự.");
                    ev.consume();
                    return;
                }
                try {
                    BigDecimal priceVal = new BigDecimal(price.getText().trim());
                    if (priceVal.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException();
                } catch (Exception ex) {
                    Util.error("Giá cơ bản phải là số dương lớn hơn 0.");
                    ev.consume();
                    return;
                }
                try {
                    int maxG = Integer.parseInt(maxGuests.getText().trim());
                    if (maxG <= 0) throw new IllegalArgumentException();
                } catch (Exception ex) {
                    Util.error("Số người tối đa phải là số nguyên lớn hơn 0.");
                    ev.consume();
                }
            });
        }

        dialog.setResultConverter(bt -> {
            if (bt == ButtonType.OK) {
                String nameVal = name.getText().trim();
                String codeVal = isEdit ? existing.code : null;
                final BigDecimal finalPrice = new BigDecimal(price.getText().trim());
                final Integer finalMaxGuests = Integer.parseInt(maxGuests.getText().trim());

                Util.runAsync(() -> {
                    String finalImagePath = isEdit ? existingImage : null;
                    if (chosenImageFile[0] != null) {
                        finalImagePath = ApiService.uploadRoomTypeImage(chosenImageFile[0]);
                    } else if (imageRemoved[0]) {
                        finalImagePath = "";
                    }

                    if (isEdit) {
                        return ApiService.updateRoomType(existing.id, codeVal, nameVal, finalPrice, finalMaxGuests, finalImagePath);
                    } else {
                        return ApiService.createRoomType(codeVal, nameVal, finalPrice, finalMaxGuests, finalImagePath);
                    }
                }, rt -> reload.run());
            }
            return null;
        });
        dialog.showAndWait();
    }

    private static String resolveImageUrl(String pathOrUrl) {
        String fullUrl = pathOrUrl.trim();
        if (fullUrl.startsWith("http://") || fullUrl.startsWith("https://")) {
            return fullUrl;
        }
        if (fullUrl.startsWith("/")) {
            return ApiClient.BASE_URL + fullUrl;
        }
        File local = new File(fullUrl);
        if (local.exists()) {
            return local.toURI().toString();
        }
        return ApiClient.BASE_URL + "/" + fullUrl;
    }

    private static Node createRoomTypeThumbnail(String pathOrUrl, double width, double height, Runnable onClick) {
        if (pathOrUrl == null || pathOrUrl.isBlank() || "null".equalsIgnoreCase(pathOrUrl.trim())) {
            StackPane placeholder = new StackPane();
            placeholder.setMinSize(width, height);
            placeholder.setPrefSize(width, height);
            placeholder.setMaxSize(width, height);
            placeholder.setStyle("-fx-background-color: #1E293B; -fx-border-color: #334155; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8;");
            Label lbl = new Label("—");
            lbl.setStyle("-fx-text-fill: #64748B; -fx-font-size: 13px; -fx-font-weight: 700;");
            placeholder.getChildren().add(lbl);
            return placeholder;
        }

        try {
            String fullUrl = resolveImageUrl(pathOrUrl);
            Image img = new Image(fullUrl, width * 2, height * 2, true, true, true);
            ImageView iv = new ImageView(img);
            iv.setFitWidth(width);
            iv.setFitHeight(height);
            iv.setPreserveRatio(false);

            Rectangle clip = new Rectangle(width, height);
            clip.setArcWidth(8);
            clip.setArcHeight(8);
            iv.setClip(clip);

            StackPane container = new StackPane(iv);
            container.setMinSize(width, height);
            container.setPrefSize(width, height);
            container.setMaxSize(width, height);
            container.setStyle("-fx-background-color: #0F172A; -fx-border-color: #475569; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8;"
                    + (onClick != null ? " -fx-cursor: hand;" : ""));

            if (onClick != null) {
                Tooltip.install(container, new Tooltip("Nhấp để xem ảnh loại phòng kích thước lớn"));
                container.setOnMouseClicked(e -> onClick.run());
            }

            img.errorProperty().addListener((obs, oldVal, isError) -> {
                if (Boolean.TRUE.equals(isError)) {
                    javafx.application.Platform.runLater(() -> {
                        container.setStyle("-fx-background-color: #1E293B; -fx-border-color: #334155; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8;");
                        Label errLbl = new Label("Ảnh");
                        errLbl.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 11px; -fx-font-weight: 700;");
                        container.getChildren().setAll(errLbl);
                    });
                }
            });

            return container;
        } catch (Exception e) {
            StackPane placeholder = new StackPane(new Label("—"));
            placeholder.setMinSize(width, height);
            placeholder.setPrefSize(width, height);
            return placeholder;
        }
    }

    private static void showImagePreviewModal(RoomType rt) {
        if (rt == null || rt.imagePath == null || rt.imagePath.isBlank() || "null".equalsIgnoreCase(rt.imagePath.trim())) {
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Ảnh loại phòng — " + (rt.name != null ? rt.name : ""));
        dialog.getDialogPane().getStylesheets().add(
                RoomTypesView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());

        String fullUrl = resolveImageUrl(rt.imagePath);
        Image img = new Image(fullUrl, 760, 500, true, true, true);
        ImageView iv = new ImageView(img);
        iv.setFitWidth(520);
        iv.setFitHeight(340);
        iv.setPreserveRatio(true);

        StackPane imgBox = new StackPane(iv);
        imgBox.setStyle("-fx-background-color: #0F172A; -fx-padding: 12; -fx-background-radius: 12; -fx-border-color: #334155; -fx-border-radius: 12; -fx-border-width: 1.5;");
        imgBox.setAlignment(Pos.CENTER);

        VBox content = new VBox(12);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(18));

        Label title = new Label(rt.name != null ? rt.name : "Loại phòng");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 800; -fx-text-fill: #F59E0B;");

        int maxG = rt.maxGuests != null ? rt.maxGuests : 2;
        Label meta = new Label("Giá cơ bản: " + Util.money(rt.basePrice) + " / đêm  •  Tối đa " + maxG + " người");
        meta.setStyle("-fx-font-size: 13.5px; -fx-font-weight: 700; -fx-text-fill: #38BDF8;");

        content.getChildren().addAll(title, imgBox, meta);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private static VBox labeledBox(String label, javafx.scene.Node field) {
        Label l = new Label(label);
        l.getStyleClass().add("form-label");
        return new VBox(4, l, field);
    }

    private static void renderPageButtons(HBox box, int cur, int total, java.util.function.Consumer<Integer> onSelect) {
        box.getChildren().clear();
        if (total <= 1) return;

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
                for (int i = 1; i <= 5; i++) {
                    box.getChildren().add(createNumBtn(i, i == cur, onSelect));
                }
                box.getChildren().add(createEllipsis());
                box.getChildren().add(createNumBtn(total, false, onSelect));
            } else if (cur >= total - 3) {
                box.getChildren().add(createNumBtn(1, false, onSelect));
                box.getChildren().add(createEllipsis());
                for (int i = total - 4; i <= total; i++) {
                    box.getChildren().add(createNumBtn(i, i == cur, onSelect));
                }
            } else {
                box.getChildren().add(createNumBtn(1, false, onSelect));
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
            if (!active) onSelect.accept(page);
        });
        return b;
    }

    private static Label createEllipsis() {
        Label l = new Label("…");
        l.setStyle("-fx-text-fill: #64748B; -fx-padding: 0 4; -fx-font-weight: 700;");
        return l;
    }

    private static String pageButtonStyle(boolean active) {
        if (active) {
            return "-fx-background-color: #D97706; -fx-text-fill: #FFFFFF; " +
                    "-fx-font-weight: 700; -fx-min-width: 30px; -fx-min-height: 30px; " +
                    "-fx-background-radius: 6; -fx-font-size: 12px; -fx-cursor: hand;";
        }
        return "-fx-background-color: #1E293B; -fx-text-fill: #94A3B8; " +
                "-fx-border-color: rgba(148, 163, 184, 0.25); -fx-border-radius: 6; " +
                "-fx-background-radius: 6; -fx-min-width: 30px; -fx-min-height: 30px; " +
                "-fx-font-size: 12px; -fx-cursor: hand;";
    }
}
