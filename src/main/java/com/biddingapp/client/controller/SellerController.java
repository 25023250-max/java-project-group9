package com.biddingapp.client.controller;

import com.biddingapp.client.helper.ModernUI;
import com.biddingapp.client.ImageUploadClient;
import com.biddingapp.client.view.Launcher;

import com.biddingapp.model.Auction;
import com.biddingapp.model.Bid;
import com.biddingapp.model.Category;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.Notification;
import com.biddingapp.model.Order;
import com.biddingapp.model.User;
import com.biddingapp.model.Wallet;
import com.biddingapp.model.WalletTransaction;
import com.biddingapp.service.AuctionService;
import com.biddingapp.client.state.ClientStateStore;
import com.biddingapp.service.DomainMapper;
import com.biddingapp.service.NotificationService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class SellerController {
    @FXML private BorderPane root;

    private final ClientStateStore store = ClientStateStore.getInstance();
    private final AuctionService auctionService = new AuctionService();
    private final NotificationService notificationService = new NotificationService();

    private final Button btnDashboard = new Button("Tổng quan");
    private final Button btnPostProduct = new Button("Đăng sản phẩm");
    private final Button btnMyProducts = new Button("Sản phẩm của tôi");
    private final Button btnWinner = new Button("Người thắng");
    private final Button btnWallet = new Button("Ví tiền");
    private final Button btnNotifications = new Button("Thông báo");
    private TextField txtName;
    private ComboBox<String> cbCategory;
    private TextField txtCustomCategory;
    private ComboBox<String> cbCondition;
    private TextArea txtDescription;
    private TextField txtStartPrice;
    private TextField txtMinStep;
    private TextField txtBuyNowPrice;
    private DatePicker dpStartDate;
    private DatePicker dpEndDate;
    private TextField txtStartTime;
    private TextField txtEndTime;
    private TextField txtShipping;
    private TextArea txtBuyerNote;
    private Label imagePreviewLabel;
    private ImageView imagePreview;
    private String selectedImageToken;
    private static final String CUSTOM_CATEGORY = "Khác";

    private TableView<Auction> myProductsTable;
    private TilePane myProductsGrid;
    private VBox productDetail;
    private String selectedProductAuctionId;
    private TableView<Order> orderTable;
    private TableView<WalletTransaction> walletTable;
    private TilePane orderGrid;
    private VBox orderDetail;
    private String selectedSellerOrderId;
    private Timeline timer;
    private boolean dashboardVisible;

    @FXML
    public void initialize() {
        root.setLeft(ModernUI.sidebar("AUCTION PRO SELLER", displayName("seller"), "Người bán",
                btnDashboard, btnPostProduct, btnMyProducts, btnWinner, btnWallet, btnNotifications));

        btnDashboard.setOnAction(event -> showDashboard());
        btnPostProduct.setOnAction(event -> showPostProduct());
        btnMyProducts.setOnAction(event -> showMyProducts());
        btnWinner.setOnAction(event -> showWinnerManagement());
        btnWallet.setOnAction(event -> showWallet());
        btnNotifications.setOnAction(event -> showNotificationsModern());

        if (Launcher.socketClient != null) {
            Launcher.socketClient.setController(this);
        }

        showDashboard();
        timer = new Timeline(new KeyFrame(Duration.seconds(1), event -> refreshRealtimeTick()));
        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }

    private void showDashboard() {
        dashboardVisible = true;
        walletTable = null;
        ModernUI.setActive(btnDashboard, btnDashboard, btnPostProduct, btnMyProducts, btnWinner, btnWallet, btnNotifications);
        auctionService.refreshAuctionStatuses();

        List<Auction> sellerAuctions = sellerAuctions();
        long active = sellerAuctions.stream().filter(a -> a.getStatus() == DomainEnums.AuctionStatus.ACTIVE).count();
        long pending = sellerAuctions.stream().filter(a -> a.getStatus() == DomainEnums.AuctionStatus.PENDING_APPROVAL).count();
        long sold = store.orders().stream().filter(o -> o.getSellerId().equals(currentUserId())).count();
        long bids = sellerAuctions.stream().mapToLong(a -> store.bidCount(a.getId())).sum();
        long awaiting = sellerOrders().stream().filter(o -> o.getOrderStatus() == DomainEnums.OrderStatus.AWAITING_PAYMENT).count();
        long revenue = sellerOrders().stream()
                .filter(o -> o.getOrderStatus() == DomainEnums.OrderStatus.COMPLETED || o.getPaymentStatus() == DomainEnums.PaymentStatus.PAID)
                .mapToLong(Order::getFinalPrice).sum();
        long completed = sellerOrders().stream().filter(o -> o.getOrderStatus() == DomainEnums.OrderStatus.COMPLETED).count();
        long successRate = sellerOrders().isEmpty() ? 0 : completed * 100 / sellerOrders().size();

        HBox stats1 = new HBox(14,
                ModernUI.statCard("R", "Tổng doanh thu", ModernUI.money(revenue), "+18% tháng này", "tone-green"),
                ModernUI.statCard("A", "Đang đấu giá", String.valueOf(active), "Cập nhật realtime", "tone-blue"),
                ModernUI.statCard("P", "Chờ duyệt", String.valueOf(pending), "Admin cần xử lý", "tone-amber"),
                ModernUI.statCard("S", "Đã bán", String.valueOf(sold), "Tất cả giao dịch", "tone-purple"));
        HBox stats2 = new HBox(14,
                ModernUI.statCard("B", "Tổng lượt bid", String.valueOf(bids), "Cập nhật theo sản phẩm", "tone-cyan"),
                ModernUI.statCard("T", "Chờ thanh toán", String.valueOf(awaiting), "Người mua cần xử lý", "tone-amber"),
                ModernUI.statCard("%", "Tỷ lệ thành công", successRate + "%", "Giao dịch hoàn tất", "tone-green"));

        LineChart<String, Number> revenueChart = new LineChart<>(ModernUI.categoryAxis(), ModernUI.numberAxis());
        revenueChart.setLegendVisible(true);
        revenueChart.setAnimated(false);
        revenueChart.setPrefHeight(260);
        revenueChart.getData().add(priceByAuctionSeries(sellerAuctions));

        BarChart<String, Number> bidChart = new BarChart<>(ModernUI.categoryAxis(), ModernUI.numberAxis());
        bidChart.setLegendVisible(true);
        bidChart.setAnimated(false);
        bidChart.setPrefHeight(260);
        bidChart.getData().add(bidsByAuctionSeries(sellerAuctions));

        HBox charts = new HBox(14, ModernUI.section("Giá hiện tại theo phiên", revenueChart),
                ModernUI.section("Lượt bid theo phiên", bidChart));
        HBox.setHgrow(charts.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(charts.getChildren().get(1), Priority.ALWAYS);

        TableView<Auction> endingTable = new TableView<>();
        ModernUI.setupTable(endingTable, "Chưa có phiên gần kết thúc", "Sản phẩm sắp hết giờ sẽ hiển thị tại đây.");
        endingTable.getColumns().addAll(
                ModernUI.column("Sản phẩm", 230, this::productName),
                ModernUI.column("Giá hiện tại", 150, a -> ModernUI.money(a.getCurrentPrice())),
                ModernUI.column("Người dẫn đầu", 160, this::leaderName),
                ModernUI.column("Còn lại", 130, ModernUI::auctionTimeLeft),
                ModernUI.badgeColumn("Trạng thái", 120, a -> ModernUI.statusText(a.getStatus())));
        endingTable.setItems(FXCollections.observableArrayList(sellerAuctions.stream()
                .filter(a -> a.getStatus() == DomainEnums.AuctionStatus.ACTIVE)
                .sorted(Comparator.comparing(Auction::getEndTime))
                .limit(5)
                .toList()));

        TableView<Bid> recentBidTable = new TableView<>();
        ModernUI.setupTable(recentBidTable, "Chưa có bid mới", "Khi có người đặt giá, lịch sử sẽ cập nhật tại đây.");
        recentBidTable.getColumns().addAll(
                ModernUI.column("Sản phẩm", 230, b -> productName(store.auctionById(b.getAuctionId()).orElse(null))),
                ModernUI.column("Bidder", 160, b -> userName(b.getBidderId())),
                ModernUI.column("Số tiền", 140, b -> ModernUI.money(b.getAmount())),
                ModernUI.column("Thời gian", 130, b -> ModernUI.dateTime(b.getCreatedAt())));
        recentBidTable.setItems(FXCollections.observableArrayList(store.bids().stream()
                .filter(b -> store.auctionById(b.getAuctionId()).map(a -> isSellerProduct(a.getProductId())).orElse(false))
                .sorted(Comparator.comparing(Bid::getCreatedAt).reversed())
                .limit(6)
                .toList()));

        HBox tables = new HBox(14, ModernUI.section("Phiên gần kết thúc", endingTable),
                ModernUI.section("Sản phẩm vừa có người bid", recentBidTable));
        HBox.setHgrow(tables.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(tables.getChildren().get(1), Priority.ALWAYS);

        VBox content = new VBox(16, stats1, stats2, charts, tables);
        root.setCenter(wrap(ModernUI.page("Thống kê kinh doanh", "Theo dõi doanh thu, bid và giao dịch của người bán.", content)));
    }

    private void showPostProduct() {
        dashboardVisible = false;
        walletTable = null;
        ModernUI.setActive(btnPostProduct, btnDashboard, btnPostProduct, btnMyProducts, btnWinner, btnWallet, btnNotifications);

        txtName = new TextField();
        txtName.setPromptText("Ví dụ: Leica M6 Classic");
        cbCategory = new ComboBox<>(FXCollections.observableArrayList(
                store.categories().stream().map(Category::getName).toList()));
        cbCategory.getItems().add(CUSTOM_CATEGORY);
        if (!cbCategory.getItems().isEmpty()) {
            cbCategory.getSelectionModel().select(0);
        }
        txtCustomCategory = new TextField();
        txtCustomCategory.setPromptText("Nhập danh mục mới");
        txtCustomCategory.setVisible(false);
        txtCustomCategory.setManaged(false);
        cbCategory.valueProperty().addListener((observable, oldValue, newValue) -> {
            boolean custom = CUSTOM_CATEGORY.equals(newValue);
            txtCustomCategory.setVisible(custom);
            txtCustomCategory.setManaged(custom);
        });
        cbCondition = new ComboBox<>(FXCollections.observableArrayList("Mới", "Như mới", "Đã sử dụng - tốt", "Cần bảo dưỡng"));
        cbCondition.getSelectionModel().select(1);
        txtDescription = new TextArea();
        txtDescription.setPromptText("Mô tả nguồn gốc, tình trạng, phụ kiện, bảo hành...");
        txtDescription.setPrefRowCount(5);
        txtStartPrice = new TextField();
        txtStartPrice.setPromptText("Ví dụ: 12000000");
        txtMinStep = new TextField();
        txtMinStep.setPromptText("Ví dụ: 500000");
        txtBuyNowPrice = new TextField();
        txtBuyNowPrice.setPromptText("Tùy chọn");
        dpStartDate = new DatePicker(LocalDate.now());
        dpEndDate = new DatePicker(LocalDate.now().plusDays(2));
        txtStartTime = new TextField("09:00");
        txtEndTime = new TextField("22:00");
        txtShipping = new TextField("Giao hàng bảo hiểm toàn quốc");
        txtBuyerNote = new TextArea("Vui lòng thanh toán trong 24h sau khi thắng đấu giá.");
        txtBuyerNote.setPrefRowCount(3);

        GridPane form = new GridPane();
        form.setHgap(14);
        form.setVgap(12);
        addField(form, 0, "Tên sản phẩm", txtName);
        addField(form, 1, "Danh mục", cbCategory);
        addField(form, 2, "Danh mục khác", txtCustomCategory);
        addField(form, 3, "Tình trạng", cbCondition);
        addField(form, 4, "Giá khởi điểm", txtStartPrice);
        addField(form, 5, "Bước giá tối thiểu", txtMinStep);
        addField(form, 6, "Giá mua ngay", txtBuyNowPrice);
        addField(form, 7, "Ngày bắt đầu", dpStartDate);
        addField(form, 8, "Giờ bắt đầu HH:mm", txtStartTime);
        addField(form, 9, "Ngày kết thúc", dpEndDate);
        addField(form, 10, "Giờ kết thúc HH:mm", txtEndTime);
        addField(form, 11, "Vận chuyển", txtShipping);

        imagePreview = new ImageView();
        imagePreview.setFitWidth(220);
        imagePreview.setFitHeight(160);
        imagePreview.setPreserveRatio(true);
        imagePreviewLabel = new Label("Chưa chọn ảnh");
        StackPane imageBox = ModernUI.imageBox("Xem trước");
        imageBox.getChildren().addAll(imagePreview, imagePreviewLabel);
        Button chooseImage = ModernUI.secondaryButton("Chọn ảnh sản phẩm");
        chooseImage.setOnAction(event -> chooseImage());

        VBox imagePanel = new VBox(12, imageBox, chooseImage);
        imagePanel.setAlignment(Pos.TOP_CENTER);

        VBox descriptionBox = new VBox(8, new Label("Mô tả sản phẩm"), txtDescription,
                new Label("Ghi chú cho người mua"), txtBuyerNote);
        descriptionBox.getStyleClass().add("card");

        Button submit = ModernUI.primaryButton("Gửi sản phẩm cho admin duyệt");
        submit.setOnAction(event -> submitProduct());

        HBox top = new HBox(18, ModernUI.section("Thông tin đấu giá", form), imagePanel);
        HBox.setHgrow(top.getChildren().get(0), Priority.ALWAYS);
        VBox content = new VBox(16, top, descriptionBox, submit);
        root.setCenter(wrap(ModernUI.page("Đăng sản phẩm đấu giá", "Sản phẩm mới sẽ ở trạng thái chờ admin duyệt.", content)));
    }

    private void showMyProducts() {
        dashboardVisible = false;
        walletTable = null;
        ModernUI.setActive(btnMyProducts, btnDashboard, btnPostProduct, btnMyProducts, btnWinner, btnWallet, btnNotifications);

        myProductsTable = null;
        myProductsGrid = new TilePane();
        myProductsGrid.getStyleClass().add("auction-grid");
        myProductsGrid.setHgap(18);
        myProductsGrid.setVgap(18);
        myProductsGrid.setPrefColumns(3);
        myProductsGrid.setTileAlignment(Pos.TOP_LEFT);
        ScrollPane gridScroll = ModernUI.scroll(myProductsGrid);
        gridScroll.setFitToHeight(true);

        productDetail = new VBox(12);
        productDetail.getStyleClass().add("card");
        productDetail.setMinWidth(430);
        productDetail.setPrefWidth(460);
        updateProductDetail(null);
        refreshMyProductCards();

        ScrollPane detailScroll = ModernUI.scroll(productDetail);
        detailScroll.setFitToHeight(false);
        detailScroll.setMinWidth(450);
        detailScroll.setPrefWidth(480);

        HBox layout = new HBox(14, gridScroll, detailScroll);
        HBox.setHgrow(layout.getChildren().get(0), Priority.ALWAYS);
        root.setCenter(wrap(ModernUI.page("Sản phẩm của tôi", "Quản lý sản phẩm, trạng thái duyệt và lượt bid.", layout)));
    }

    private void showWinnerManagement() {
        dashboardVisible = false;
        walletTable = null;
        ModernUI.setActive(btnWinner, btnDashboard, btnPostProduct, btnMyProducts, btnWinner, btnWallet, btnNotifications);

        orderTable = null;
        orderGrid = new TilePane();
        orderGrid.getStyleClass().add("auction-grid");
        orderGrid.setHgap(18);
        orderGrid.setVgap(18);
        orderGrid.setPrefColumns(3);
        orderGrid.setTileAlignment(Pos.TOP_LEFT);
        ScrollPane gridScroll = ModernUI.scroll(orderGrid);
        gridScroll.setFitToHeight(true);

        orderDetail = new VBox(12);
        orderDetail.getStyleClass().add("card");
        orderDetail.setPrefWidth(380);
        updateOrderDetail(null);
        refreshOrderTable();

        ScrollPane detailScroll = ModernUI.scroll(orderDetail);
        detailScroll.setFitToHeight(false);
        detailScroll.setMinWidth(400);
        detailScroll.setPrefWidth(430);

        HBox layout = new HBox(14, gridScroll, detailScroll);
        HBox.setHgrow(layout.getChildren().get(0), Priority.ALWAYS);
        root.setCenter(wrap(ModernUI.page("Người thắng & giao dịch", "Xem thông tin người thắng, xác nhận thanh toán, giao hàng và xử lý sự cố.", layout)));
    }

    private void showWallet() {
        dashboardVisible = false;
        orderGrid = null;
        orderTable = null;
        myProductsGrid = null;
        myProductsTable = null;
        ModernUI.setActive(btnWallet, btnDashboard, btnPostProduct, btnMyProducts, btnWinner, btnWallet, btnNotifications);

        Wallet wallet = wallet();
        long paidRevenue = sellerOrders().stream()
                .filter(order -> order.getPaymentStatus() == DomainEnums.PaymentStatus.PAID
                        || order.getOrderStatus() == DomainEnums.OrderStatus.COMPLETED)
                .mapToLong(Order::getFinalPrice)
                .sum();
        HBox stats = new HBox(14,
                ModernUI.statCard("B", "Số dư ví", ModernUI.money(wallet.getBalance()), "Tiền đã nhận từ buyer", "tone-green"),
                ModernUI.statCard("R", "Đã nhận", ModernUI.money(paidRevenue), "Đơn đã thanh toán", "tone-blue"),
                ModernUI.statCard("W", "Có thể rút", ModernUI.money(wallet.getBalance()), "Số dư hiện tại", "tone-purple"));

        walletTable = new TableView<>();
        ModernUI.setupTable(walletTable, "Chưa có giao dịch ví", "Khi buyer thanh toán, tiền sẽ vào ví seller tại đây.");
        walletTable.getColumns().addAll(
                ModernUI.column("Loại", 170, tx -> ModernUI.walletTypeText(tx.getType())),
                ModernUI.column("Số tiền", 150, tx -> ModernUI.money(tx.getAmount())),
                ModernUI.column("Mô tả", 360, WalletTransaction::getDescription),
                ModernUI.column("Thời gian", 150, tx -> ModernUI.dateTime(tx.getCreatedAt())));
        refreshWallet();

        VBox content = new VBox(16, stats, ModernUI.section("Lịch sử ví seller", walletTable));
        root.setCenter(wrap(ModernUI.page("Ví tiền seller", "Tiền thanh toán từ bidder sẽ được cộng vào ví người bán.", content)));
    }

    private void showNotifications() {
        dashboardVisible = false;
        walletTable = null;
        ModernUI.setActive(btnNotifications, btnDashboard, btnPostProduct, btnMyProducts, btnWinner, btnWallet, btnNotifications);
        ListView<String> notifications = new ListView<>();
        notifications.getItems().setAll(notificationService.forUser(currentUserId()).stream()
                .map(n -> ModernUI.dateTime(n.getCreatedAt()) + " - " + n.getTitle() + ": " + n.getContent())
                .toList());
        root.setCenter(wrap(ModernUI.page("Thông báo", "Theo dõi bid, duyệt sản phẩm và giao dịch.",
                ModernUI.section("Hộp thư người bán", notifications))));
    }

    private void showNotificationsModern() {
        dashboardVisible = false;
        walletTable = null;
        ModernUI.setActive(btnNotifications, btnDashboard, btnPostProduct, btnMyProducts, btnWinner, btnWallet, btnNotifications);
        List<Notification> notifications = notificationService.forUser(currentUserId());
        VBox cards = new VBox(10);
        if (notifications.isEmpty()) {
            cards.getChildren().add(notificationCard("SYSTEM", "Chua co thong bao",
                    "Cac cap nhat ve san pham va don hang se xuat hien tai day.", "Cap nhat he thong"));
        } else {
            notifications.forEach(notification -> cards.getChildren().add(notificationCard(notification)));
        }
        HBox summary = new HBox(14,
                ModernUI.statCard("S", "Thanh cong", String.valueOf(countNotifications(notifications, DomainEnums.NotificationType.AUCTION)), "Phien / don hang", "tone-green"),
                ModernUI.statCard("B", "Bid", String.valueOf(countNotifications(notifications, DomainEnums.NotificationType.BID)), "Cap nhat dau gia", "tone-amber"),
                ModernUI.statCard("U", "He thong", String.valueOf(countNotifications(notifications, DomainEnums.NotificationType.SYSTEM)), "Admin / san pham", "tone-blue"));
        root.setCenter(wrap(ModernUI.page("Thong bao", "Phan loai theo thanh cong, canh bao va cap nhat he thong.",
                new VBox(14, summary, ModernUI.section("Hop thu realtime", cards)))));
    }

    private long countNotifications(List<Notification> notifications, DomainEnums.NotificationType type) {
        return notifications.stream().filter(notification -> notification.getType() == type).count();
    }

    private VBox notificationCard(Notification notification) {
        String category = switch (notification.getType()) {
            case BID -> "Canh bao";
            case AUCTION, PAYMENT, SHIPPING -> "Thanh cong";
            default -> "Cap nhat he thong";
        };
        return notificationCard(notification.getType().name(), notification.getTitle(), notification.getContent(), category);
    }

    private VBox notificationCard(String icon, String title, String content, String category) {
        VBox card = new VBox(6);
        card.getStyleClass().add("auction-card");
        Label header = new Label(icon + "  " + category);
        header.getStyleClass().add("muted");
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("auction-card-title");
        titleLabel.setWrapText(true);
        Label contentLabel = new Label(content);
        contentLabel.setWrapText(true);
        card.getChildren().addAll(header, titleLabel, contentLabel);
        return card;
    }

    private void updateOrderDetail(Order order) {
        orderDetail.getChildren().clear();
        Label title = new Label("Chi tiết người thắng");
        title.getStyleClass().add("section-title");
        if (order == null) {
            orderDetail.getChildren().addAll(title, ModernUI.imageBox("Chưa có dữ liệu"),
                    new Label("Chưa có giao dịch cần xử lý."));
            return;
        }
        User buyer = user(order.getBuyerId()).orElse(null);
        User seller = user(order.getSellerId()).orElse(null);
        ListView<String> bidHistory = bidHistoryList(order.getAuctionId(), 220);
        Button confirmPayment = ModernUI.primaryButton("Xác nhận giao dịch");
        confirmPayment.setOnAction(event -> showInfo("Giao dịch", "Trạng thái hiện tại: " + ModernUI.statusText(order.getPaymentStatus())));
        Button ship = ModernUI.primaryButton("Xác nhận đã giao hàng");
        ship.setDisable(order.getPaymentStatus() != DomainEnums.PaymentStatus.PAID);
        ship.setOnAction(event -> {
            requestOrderAction(order, "SHIP");
        });
        orderDetail.getChildren().addAll(title,
                ModernUI.imageBox(imageToken(store.auctionById(order.getAuctionId()).orElse(null))),
                new Label("Sản phẩm: " + orderProductName(order)),
                new Label("Người thắng: " + (buyer == null ? "--" : buyer.getFullName())),
                new Label("Email người thắng: " + (buyer == null ? "--" : buyer.getEmail())),
                new Label("Điện thoại: " + (buyer == null ? "--" : buyer.getPhone())),
                new Label("Địa chỉ: " + (buyer == null ? "--" : buyer.getAddress())),
                new Label("Người bán: " + (seller == null ? "--" : seller.getFullName())),
                new Label("SĐT người bán: " + (seller == null ? "--" : seller.getPhone())),
                new Label("Địa chỉ người bán: " + (seller == null ? "--" : seller.getAddress())),
                new Label("Giá thắng: " + ModernUI.money(order.getFinalPrice())),
                new Label("Thanh toán: " + ModernUI.statusText(order.getPaymentStatus())),
                new Label("Giao hàng: " + ModernUI.statusText(order.getShippingStatus())),
                new Label("Giao dịch: " + ModernUI.statusText(order.getOrderStatus())),
                new Label("Lịch sử bid gần nhất"), bidHistory,
                confirmPayment, ship);
    }

    private void updateProductDetail(Auction auction) {
        productDetail.getChildren().clear();
        Label title = new Label("Chi tiết sản phẩm");
        title.getStyleClass().add("section-title");
        if (auction == null) {
            productDetail.getChildren().addAll(title, ModernUI.imageBox("Chưa có dữ liệu"),
                    new Label("Chọn một sản phẩm để xem trạng thái, bid và thời gian."));
            return;
        }

        com.biddingapp.model.Product product = product(auction);
        ListView<String> bidHistory = bidHistoryList(auction.getId(), 240);
        ListView<String> bidders = new ListView<>();
        bidders.setPrefHeight(90);
        bidders.getItems().setAll(store.bids().stream()
                .filter(b -> b.getAuctionId().equals(auction.getId()))
                .sorted(Comparator.comparing(Bid::getCreatedAt).reversed())
                .map(b -> userName(b.getBidderId()))
                .distinct()
                .toList());

        Label chartLabel = new Label("Biểu đồ bid của sản phẩm");
        chartLabel.getStyleClass().add("section-title");
        Button deleteProduct = ModernUI.dangerButton("Xóa sản phẩm");
        deleteProduct.setDisable(auction.getStatus() == DomainEnums.AuctionStatus.AWAITING_PAYMENT
                || auction.getStatus() == DomainEnums.AuctionStatus.COMPLETED);
        deleteProduct.setOnAction(event -> deleteProduct(auction));
        productDetail.getChildren().addAll(title, ModernUI.imageBox(product.getImage()),
                new Label("Sản phẩm: " + product.getName()),
                new Label("Mô tả: " + product.getDescription()),
                new Label("Loại domain: " + domainItemCategory(product, auction)),
                new Label("Tình trạng: " + product.getCondition()),
                new Label("Giá khởi điểm: " + ModernUI.money(auction.getStartPrice())),
                new Label("Giá hiện tại: " + ModernUI.money(auction.getCurrentPrice())),
                new Label("Bước giá: " + ModernUI.money(auction.getMinStep())),
                new Label("Người đang dẫn đầu: " + leaderName(auction)),
                new Label("Tổng lượt bid: " + store.bidCount(auction.getId())),
                new Label("Trạng thái: " + ModernUI.statusText(auction.getStatus())),
                new Label("Bắt đầu: " + ModernUI.dateTime(auction.getStartTime())),
                new Label("Kết thúc: " + ModernUI.dateTime(auction.getEndTime())),
                chartLabel, bidTrendChart(auction),
                new Label("Lịch sử bid gần nhất"), bidHistory,
                deleteProduct);
    }

    private void deleteProduct(Auction auction) {
        if (Launcher.socketClient == null || !Launcher.socketClient.isConnected()) {
            showError("Chua ket noi server dau gia.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xóa sản phẩm");
        confirm.setHeaderText("Bạn có chắc muốn xóa sản phẩm này?");
        confirm.setContentText("Sản phẩm sẽ bị xóa khỏi trang seller, bidder và admin.");
        confirm.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK) {
                Launcher.socketClient.sendCommand("DELETE_PRODUCT", "auctionId", auction.getId());
            }
        });
    }

    private ListView<String> bidHistoryList(String auctionId, double height) {
        ListView<String> bidHistory = new ListView<>();
        bidHistory.setMinHeight(Math.max(170, height - 40));
        bidHistory.setPrefHeight(height);
        List<String> rows = store.bids().stream()
                .filter(b -> b.getAuctionId().equals(auctionId))
                .sorted(Comparator.comparing(Bid::getCreatedAt).reversed())
                .map(b -> userName(b.getBidderId()) + " - " + ModernUI.money(b.getAmount()) + " - " + ModernUI.dateTime(b.getCreatedAt()))
                .toList();
        bidHistory.getItems().setAll(rows.isEmpty() ? List.of("Chưa có lượt bid") : rows);
        return bidHistory;
    }

    private void requestOrderAction(Order order, String action) {
        if (Launcher.socketClient == null || !Launcher.socketClient.isConnected()) {
            showError("Chua ket noi server dau gia.");
            return;
        }
        Launcher.socketClient.sendCommand("ORDER_ACTION", "orderId", order.getId(), "action", action);
        showInfo("Da gui yeu cau", "May chu dang xu ly don hang.");
    }

    private void submitProduct() {
        try {
            long startPrice = parseMoney(txtStartPrice.getText());
            long minStep = parseMoney(txtMinStep.getText());
            Long buyNow = txtBuyNowPrice.getText().isBlank() ? null : parseMoney(txtBuyNowPrice.getText());
            LocalDateTime start = toDateTime(dpStartDate.getValue(), txtStartTime.getText());
            LocalDateTime end = toDateTime(dpEndDate.getValue(), txtEndTime.getText());
            Category category = selectedCategory();
            String productName = txtName.getText().trim();
            if (Launcher.socketClient == null || !Launcher.socketClient.isConnected()) {
                throw new IllegalStateException("Chua ket noi duoc may chu dau gia. Hay kiem tra IP server va port 1234.");
            }
            long durationMinutes = Math.max(java.time.Duration.between(start, end).toMinutes(), 1);
            boolean sent = Launcher.socketClient.sendCommand("POST_PRODUCT", "productName", productName,
                    "price", startPrice, "bidStep", minStep, "durationMinutes", durationMinutes,
                    "imageUrl", selectedImageToken, "buyNowPrice", buyNow == null ? "" : buyNow,
                    "categoryId", category.getId(), "categoryName", category.getName(), "description", txtDescription.getText(),
                    "condition", cbCondition.getValue(), "shippingInfo", txtShipping.getText(),
                    "buyerNote", txtBuyerNote.getText());
            if (!sent) {
                throw new IllegalStateException("Khong gui duoc san pham len may chu dau gia.");
            }
            showInfo("Thành công", "Sản phẩm đã gửi cho Admin duyệt.");
            clearForm();
            showMyProducts();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private Category selectedCategory() {
        String selected = cbCategory.getValue();
        if (selected == null || selected.isBlank()) {
            throw new IllegalArgumentException("Vui lòng chọn danh mục sản phẩm.");
        }

        if (CUSTOM_CATEGORY.equals(selected)) {
            String customName = txtCustomCategory.getText().trim();
            if (customName.isEmpty()) {
                throw new IllegalArgumentException("Vui lòng nhập tên danh mục mới.");
            }
            return store.categories().stream()
                    .filter(category -> category.getName().equalsIgnoreCase(customName))
                    .findFirst()
                    .orElseGet(() -> {
                        Category category = new Category(store.nextId("c"), customName,
                                "Danh mục do người bán tự nhập", LocalDateTime.now());
                        store.categories().add(category);
                        return category;
                    });
        }

        return store.categories().stream()
                .filter(category -> category.getName().equals(selected))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Danh mục không hợp lệ."));
    }
    private void chooseImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Chọn ảnh sản phẩm");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Image", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        File file = chooser.showOpenDialog(root.getScene().getWindow());
        if (file != null) {
            try {
                selectedImageToken = ImageUploadClient.upload(file);
            } catch (IOException | InterruptedException e) {
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                showError("Khong doc duoc anh san pham: " + e.getMessage());
                return;
            }
            imagePreviewLabel.setText(file.getName());
            try {
                imagePreview.setImage(new Image(file.toURI().toString()));
            } catch (Exception ignored) {
                imagePreview.setImage(null);
            }
        }
    }

    private void addField(GridPane form, int row, String label, Node input) {
        Label labelNode = new Label(label);
        labelNode.getStyleClass().add("muted");
        form.add(labelNode, 0, row);
        form.add(input, 1, row);
        GridPane.setHgrow(input, Priority.ALWAYS);
    }

    private void clearForm() {
        txtName.clear();
        txtDescription.clear();
        txtStartPrice.clear();
        txtMinStep.clear();
        txtBuyNowPrice.clear();
        cbCategory.getSelectionModel().select(0);
        txtCustomCategory.clear();
        selectedImageToken = null;
        imagePreview.setImage(null);
        imagePreviewLabel.setText("Chưa chọn ảnh");
    }

    private void refreshVisibleTables() {
        auctionService.refreshAuctionStatuses();
        if (dashboardVisible) {
            double scroll = currentScrollValue();
            showDashboard();
            restoreScrollValue(scroll);
            return;
        }
        if (myProductsTable != null) {
            refreshMyProductsTable();
        }
        if (myProductsGrid != null) {
            refreshMyProductCards();
        }
        if (orderTable != null) {
            refreshOrderTable();
        }
        if (orderGrid != null) {
            refreshOrderTable();
        }
        if (walletTable != null) {
            refreshWallet();
        }
    }

    private void refreshRealtimeTick() {
        auctionService.refreshAuctionStatuses();
        if (dashboardVisible) {
            double scroll = currentScrollValue();
            showDashboard();
            restoreScrollValue(scroll);
            return;
        }
        if (myProductsGrid != null) {
            refreshMyProductCards();
        }
        if (orderGrid != null) {
            refreshOrderTable();
        }
        if (myProductsTable != null) {
            myProductsTable.refresh();
        }
        if (orderTable != null) {
            orderTable.refresh();
        }
        if (walletTable != null) {
            walletTable.refresh();
        }
    }

    private void refreshWallet() {
        if (walletTable == null) {
            return;
        }
        walletTable.setItems(FXCollections.observableArrayList(store.walletTransactions().stream()
                .filter(tx -> tx.getUserId().equals(currentUserId()))
                .sorted(Comparator.comparing(WalletTransaction::getCreatedAt).reversed())
                .toList()));
    }

    private void refreshMyProductsTable() {
        myProductsTable.setItems(FXCollections.observableArrayList(sellerAuctions()));
    }

    private void refreshMyProductCards() {
        if (myProductsGrid == null) {
            return;
        }
        List<Auction> auctions = sellerAuctions();
        Auction selected = selectedProductAuctionId == null ? null : auctions.stream()
                .filter(a -> a.getId().equals(selectedProductAuctionId))
                .findFirst()
                .orElse(null);
        if (selected == null) {
            selectedProductAuctionId = auctions.isEmpty() ? null : auctions.get(0).getId();
            selected = auctions.isEmpty() ? null : auctions.get(0);
        }

        myProductsGrid.getChildren().clear();
        if (auctions.isEmpty()) {
            VBox empty = new VBox(8);
            empty.getStyleClass().add("empty-state");
            empty.setAlignment(Pos.CENTER);
            empty.setPrefWidth(760);
            Label title = new Label("Chưa có sản phẩm nào");
            title.getStyleClass().add("empty-title");
            Label description = new Label("Hãy đăng sản phẩm đầu tiên để bắt đầu đấu giá.");
            description.getStyleClass().add("muted");
            empty.getChildren().addAll(title, description);
            myProductsGrid.getChildren().add(empty);
        } else {
            for (Auction auction : auctions) {
                myProductsGrid.getChildren().add(sellerProductCard(auction));
            }
        }
        updateProductDetail(selected);
    }

    private VBox sellerProductCard(Auction auction) {
        com.biddingapp.model.Product product = product(auction);
        VBox card = new VBox(10);
        card.getStyleClass().add("auction-card");
        if (auction.getId().equals(selectedProductAuctionId)) {
            card.getStyleClass().add("auction-card-selected");
        }
        card.setPrefWidth(300);
        card.setMinHeight(342);
        card.setOnMouseClicked(event -> {
            selectedProductAuctionId = auction.getId();
            refreshMyProductCards();
        });

        StackPane image = ModernUI.imageBox(product.getImage());
        image.setPrefSize(270, 170);
        image.setMinSize(270, 170);

        Label name = new Label(product.getName());
        name.getStyleClass().add("auction-card-title");
        name.setWrapText(true);
        name.setMinHeight(42);

        Label status = new Label(product.getStatus() == DomainEnums.ProductStatus.UNSOLD
                ? "Khong ban duoc"
                : ModernUI.statusText(auction.getStatus()));
        status.getStyleClass().addAll("badge", sellerStatusTone(auction.getStatus()));

        HBox priceRow = new HBox(10,
                productMetric("Giá hiện tại", ModernUI.money(auction.getCurrentPrice())),
                productMetric("Lượt bid", String.valueOf(store.bidCount(auction.getId()))));
        HBox.setHgrow(priceRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(priceRow.getChildren().get(1), Priority.ALWAYS);

        HBox metaRow = new HBox(10,
                productMetric("Bước giá", ModernUI.money(auction.getMinStep())),
                productMetric("Còn lại", ModernUI.auctionTimeLeft(auction)));
        HBox.setHgrow(metaRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(metaRow.getChildren().get(1), Priority.ALWAYS);

        card.getChildren().addAll(image, name, status, priceRow, metaRow);
        return card;
    }

    private String sellerStatusTone(DomainEnums.AuctionStatus status) {
        return switch (status) {
            case ACTIVE -> "badge-success";
            case PENDING_APPROVAL, APPROVED, AWAITING_PAYMENT -> "badge-warning";
            case CANCELLED, REJECTED, DISPUTED -> "badge-danger";
            default -> "badge-muted";
        };
    }

    private VBox productMetric(String label, String value) {
        VBox box = new VBox(3);
        box.getStyleClass().add("auction-metric");
        Label labelNode = new Label(label);
        labelNode.getStyleClass().add("muted");
        Label valueNode = new Label(value);
        valueNode.getStyleClass().add("auction-metric-value");
        valueNode.setWrapText(true);
        box.getChildren().addAll(labelNode, valueNode);
        return box;
    }

    private void refreshOrderTable() {
        if (orderTable != null) {
            orderTable.setItems(FXCollections.observableArrayList(sellerOrders()));
            return;
        }
        if (orderGrid == null) {
            return;
        }
        List<Order> orders = sellerOrders();
        Order selected = selectedSellerOrderId == null ? null : orders.stream()
                .filter(order -> order.getId().equals(selectedSellerOrderId))
                .findFirst()
                .orElse(null);
        if (selected == null) {
            selectedSellerOrderId = orders.isEmpty() ? null : orders.get(0).getId();
            selected = orders.isEmpty() ? null : orders.get(0);
        }

        orderGrid.getChildren().clear();
        if (orders.isEmpty()) {
            VBox empty = new VBox(8);
            empty.getStyleClass().add("empty-state");
            empty.setAlignment(Pos.CENTER);
            empty.setPrefWidth(760);
            Label title = new Label("Chưa có người thắng");
            title.getStyleClass().add("empty-title");
            Label description = new Label("Các giao dịch sau đấu giá sẽ hiển thị tại đây.");
            description.getStyleClass().add("muted");
            empty.getChildren().addAll(title, description);
            orderGrid.getChildren().add(empty);
        } else {
            orders.forEach(order -> orderGrid.getChildren().add(sellerOrderCard(order)));
        }
        updateOrderDetail(selected);
    }

    private VBox sellerOrderCard(Order order) {
        VBox card = new VBox(10);
        card.getStyleClass().add("auction-card");
        if (order.getId().equals(selectedSellerOrderId)) {
            card.getStyleClass().add("auction-card-selected");
        }
        card.setPrefWidth(300);
        card.setMinHeight(342);
        card.setOnMouseClicked(event -> {
            selectedSellerOrderId = order.getId();
            refreshOrderTable();
        });

        StackPane image = ModernUI.imageBox(imageToken(store.auctionById(order.getAuctionId()).orElse(null)));
        image.setPrefSize(270, 170);
        image.setMinSize(270, 170);

        Label name = new Label(orderProductName(order));
        name.getStyleClass().add("auction-card-title");
        name.setWrapText(true);
        name.setMinHeight(42);

        Label status = new Label(ModernUI.statusText(order.getOrderStatus()));
        status.getStyleClass().addAll("badge", order.getOrderStatus() == DomainEnums.OrderStatus.COMPLETED ? "badge-success" : "badge-warning");

        HBox priceRow = new HBox(10,
                productMetric("Giá chốt", ModernUI.money(order.getFinalPrice())),
                productMetric("Thanh toán", ModernUI.statusText(order.getPaymentStatus())));
        HBox.setHgrow(priceRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(priceRow.getChildren().get(1), Priority.ALWAYS);

        HBox metaRow = new HBox(10,
                productMetric("Người thắng", userName(order.getBuyerId())),
                productMetric("Giao hàng", ModernUI.statusText(order.getShippingStatus())));
        HBox.setHgrow(metaRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(metaRow.getChildren().get(1), Priority.ALWAYS);

        card.getChildren().addAll(image, name, status, priceRow, metaRow);
        return card;
    }

    private List<Auction> sellerAuctions() {
        return store.auctions().stream()
                .filter(a -> isSellerProduct(a.getProductId()))
                .sorted(Comparator.comparing(Auction::getCreatedAt).reversed())
                .toList();
    }

    private List<Order> sellerOrders() {
        return store.orders().stream()
                .filter(order -> order.getSellerId().equals(currentUserId()))
                .sorted(Comparator.comparing(Order::getCreatedAt).reversed())
                .toList();
    }

    private Wallet wallet() {
        return store.walletByUserId(currentUserId()).orElseThrow();
    }

    private boolean isSellerProduct(String productId) {
        return store.productById(productId)
                .map(product -> product.getSellerId().equals(currentUserId())
                        || userName(product.getSellerId()).equalsIgnoreCase(currentSellerName()))
                .orElse(false);
    }

    private String currentSellerName() {
        return Launcher.currentUsername == null || Launcher.currentUsername.isBlank()
                ? userName(currentUserId())
                : Launcher.currentUsername;
    }

    private com.biddingapp.model.Product product(Auction auction) {
        return auction == null ? null : store.productById(auction.getProductId()).orElse(null);
    }

    private String productName(Auction auction) {
        com.biddingapp.model.Product product = product(auction);
        return product == null ? "--" : product.getName();
    }

    private String categoryName(com.biddingapp.model.Product product) {
        return product == null ? "--" : store.categoryById(product.getCategoryId()).map(Category::getName).orElse("--");
    }

    private String domainItemCategory(com.biddingapp.model.Product product, Auction auction) {
        if (product == null || auction == null) {
            return "--";
        }
        return DomainMapper.domainItemCategory(product, auction, categoryName(product));
    }

    private String leaderName(Auction auction) {
        return auction == null || auction.getLeadingBidderId() == null ? "--" : userName(auction.getLeadingBidderId());
    }

    private String imageToken(Auction auction) {
        com.biddingapp.model.Product product = product(auction);
        return product == null ? "--" : product.getImage();
    }

    private XYChart.Series<String, Number> priceByAuctionSeries(List<Auction> auctions) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Giá hiện tại");
        List<Auction> visibleAuctions = auctions.stream()
                .filter(auction -> auction.getStatus() == DomainEnums.AuctionStatus.ACTIVE
                        || auction.getStatus() == DomainEnums.AuctionStatus.APPROVED
                        || auction.getStatus() == DomainEnums.AuctionStatus.AWAITING_PAYMENT)
                .sorted(Comparator.comparingLong((Auction auction) -> store.bidCount(auction.getId())).reversed())
                .limit(8)
                .toList();
        if (visibleAuctions.isEmpty()) {
            series.getData().add(new XYChart.Data<>("Chưa có phiên", 0));
            return series;
        }
        visibleAuctions.forEach(auction ->
                series.getData().add(new XYChart.Data<>(shortChartLabel(productName(auction)), auction.getCurrentPrice())));
        return series;
    }

    private XYChart.Series<String, Number> bidsByAuctionSeries(List<Auction> auctions) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Lượt bid");
        List<Auction> visibleAuctions = auctions.stream()
                .filter(auction -> auction.getStatus() == DomainEnums.AuctionStatus.ACTIVE
                        || auction.getStatus() == DomainEnums.AuctionStatus.APPROVED
                        || auction.getStatus() == DomainEnums.AuctionStatus.AWAITING_PAYMENT)
                .sorted(Comparator.comparingLong((Auction auction) -> store.bidCount(auction.getId())).reversed())
                .limit(8)
                .toList();
        if (visibleAuctions.isEmpty()) {
            series.getData().add(new XYChart.Data<>("Chưa có phiên", 0));
            return series;
        }
        visibleAuctions.forEach(auction ->
                series.getData().add(new XYChart.Data<>(shortChartLabel(productName(auction)), store.bidCount(auction.getId()))));
        return series;
    }

    private LineChart<String, Number> bidTrendChart(Auction auction) {
        LineChart<String, Number> chart = new LineChart<>(ModernUI.categoryAxis(), ModernUI.numberAxis());
        chart.setAnimated(false);
        chart.setLegendVisible(false);
        chart.setCreateSymbols(true);
        chart.setPrefHeight(220);
        chart.setMinHeight(200);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Giá bid");
        series.getData().add(new XYChart.Data<>("Mở đầu", auction.getStartPrice()));
        List<Bid> auctionBids = store.bids().stream()
                .filter(bid -> bid.getAuctionId().equals(auction.getId()))
                .sorted(Comparator.comparing(Bid::getCreatedAt))
                .toList();
        for (int i = 0; i < auctionBids.size(); i++) {
            Bid bid = auctionBids.get(i);
            series.getData().add(new XYChart.Data<>("#" + (i + 1), bid.getAmount()));
        }
        if (auctionBids.isEmpty()) {
            series.getData().add(new XYChart.Data<>("Hiện tại", auction.getCurrentPrice()));
        }
        chart.getData().add(series);
        return chart;
    }

    private String shortChartLabel(String value) {
        if (value == null || value.isBlank()) {
            return "--";
        }
        return value.length() <= 16 ? value : value.substring(0, 13) + "...";
    }

    private double currentScrollValue() {
        return root.getCenter() instanceof ScrollPane scrollPane ? scrollPane.getVvalue() : 0;
    }

    private void restoreScrollValue(double value) {
        Platform.runLater(() -> {
            if (root.getCenter() instanceof ScrollPane scrollPane) {
                scrollPane.setVvalue(value);
            }
        });
    }

    private String actionText(Auction auction) {
        return switch (auction.getStatus()) {
            case PENDING_APPROVAL -> "Xem / Sửa / Hủy";
            case ACTIVE -> "Xem bid / Người dẫn đầu";
            default -> "Xem chi tiết";
        };
    }

    private String orderProductName(Order order) {
        return store.auctionById(order.getAuctionId()).map(this::productName).orElse("--");
    }

    private String userName(String userId) {
        return user(userId).map(User::getFullName).orElse("--");
    }

    private java.util.Optional<User> user(String userId) {
        return store.userById(userId);
    }

    private long parseMoney(String value) {
        return Long.parseLong(value.replaceAll("[^0-9]", ""));
    }

    private LocalDateTime toDateTime(LocalDate date, String time) {
        return LocalDateTime.of(Objects.requireNonNull(date), LocalTime.parse(time.trim()));
    }

    private ScrollPane wrap(Node content) {
        return ModernUI.scroll(content);
    }

    private String displayName(String fallback) {
        return Launcher.currentUsername == null || Launcher.currentUsername.isBlank()
                ? fallback
                : Launcher.currentUsername;
    }

    private void runAction(Runnable runnable) {
        try {
            runnable.run();
            showInfo("Thành công", "Đã cập nhật trạng thái.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void showInfo(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void showAuctionNotice(String title, String content, String iconText) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);

        Label icon = new Label(iconText);
        icon.setStyle("-fx-font-size: 34px;");
        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 17px; -fx-font-weight: 900; -fx-text-fill: #111827;");
        Label contentLabel = new Label(content);
        contentLabel.setWrapText(true);
        contentLabel.setMaxWidth(360);
        contentLabel.setStyle("-fx-text-fill: #475569;");
        Button action = ModernUI.primaryButton("Về danh sách");
        action.setOnAction(event -> alert.close());

        VBox box = new VBox(12, icon, titleLabel, contentLabel, action);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(18));
        alert.getDialogPane().setContent(box);
        alert.getDialogPane().setPrefWidth(420);
        alert.show();
    }

    private void showError(String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Lỗi dữ liệu");
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    public void onAuctionFinished(String prodName, String winner, String phone, String address, long amount, String img,
                                  String orderId) {
        Platform.runLater(() -> {
            if (hasNoWinner(winner)) {
                store.recordAuctionNoSale(prodName);
                notificationService.notifyUser(currentUserId(), "Phien ket thuc khong co bid",
                        prodName + " da ket thuc, khong co ai tra gia. San pham khong ban duoc.",
                        DomainEnums.NotificationType.AUCTION);
                showAuctionNotice("PHIÊN ĐẤU GIÁ KẾT THÚC",
                        prodName + " đã kết thúc nhưng chưa có người thắng.",
                        "⬢");
                refreshVisibleTables();
                return;
            }
            store.recordAuctionFinished(prodName, winner, phone, address, amount, orderId);
            notificationService.notifyUser(currentUserId(), "Phiên đã kết thúc",
                    prodName + " có người thắng " + winner + " với giá " + ModernUI.money(amount),
                    DomainEnums.NotificationType.AUCTION);
            showAuctionNotice("PHIÊN ĐẤU GIÁ KẾT THÚC",
                    prodName + " đã thuộc về " + winner + " ở mức giá " + ModernUI.money(amount) + ".",
                    "⬢");
            refreshVisibleTables();
        });
    }

    public void onProductAdded(String productId, String auctionId, String name, String price, String time,
                               String imagePath, boolean approved,
                               String startTime, String endTime, long bidStep, String seller, String status,
                               long buyNowPrice, String categoryId, String categoryName, String description, String condition,
                               String shippingInfo, String buyerNote) {
        Platform.runLater(() -> {
            store.upsertSocketAuction(productId, auctionId, name, parseMoneySafe(price), (int) parseMoneySafe(time), imagePath,
                    approved, bidStep, seller, status, buyNowPrice, categoryId, categoryName, description, condition,
                    shippingInfo, buyerNote);
            refreshVisibleTables();
        });
    }

    public void onPriceUpdated(String prod, long price, String bidder) {
        onPriceUpdated(prod, price, bidder, prod);
    }

    public void onPriceUpdated(String prod, long price, String bidder, String productKey) {
        Platform.runLater(() -> {
            store.recordSocketBid(productKey, price, bidder, null);
            refreshVisibleTables();
        });
    }

    public void onOrderUpdated(String productName, String paymentStatus, String shippingStatus, String orderStatus) {
        Platform.runLater(() -> {
            store.updateOrderStatusByProductName(productName,
                    parseEnum(DomainEnums.PaymentStatus.class, paymentStatus, DomainEnums.PaymentStatus.HELD),
                    parseEnum(DomainEnums.ShippingStatus.class, shippingStatus, DomainEnums.ShippingStatus.WAITING),
                    parseEnum(DomainEnums.OrderStatus.class, orderStatus, DomainEnums.OrderStatus.AWAITING_PAYMENT));
            refreshVisibleTables();
        });
    }

    public void onOrderSynced(String orderId, String auctionId, String productName, String sellerId, String seller,
                              String buyerId, String buyer, long finalPrice, String paymentStatus,
                              String shippingStatus, String orderStatus) {
        Platform.runLater(() -> {
            store.upsertSocketOrder(orderId, auctionId, productName, sellerId, seller, buyerId, buyer, finalPrice,
                    parseEnum(DomainEnums.PaymentStatus.class, paymentStatus, DomainEnums.PaymentStatus.HELD),
                    parseEnum(DomainEnums.ShippingStatus.class, shippingStatus, DomainEnums.ShippingStatus.WAITING),
                    parseEnum(DomainEnums.OrderStatus.class, orderStatus, DomainEnums.OrderStatus.AWAITING_PAYMENT));
            refreshVisibleTables();
        });
    }

    public void updateSellerStats(int active, long revenue) {
        Platform.runLater(this::showDashboard);
    }

    public void onProductApproved(String name) {
        Platform.runLater(() -> {
            store.approveByProductName(name);
            refreshVisibleTables();
        });
    }

    public void onTimeUpdate(String name, int remainingSeconds) {
        onTimeUpdate(name, name, remainingSeconds);
    }

    public void onTimeUpdate(String key, String name, int remainingSeconds) {
        Platform.runLater(() -> {
            store.updateRemainingSecondsByProductName(key, remainingSeconds);
            refreshRealtimeTick();
        });
    }

    public void onProductRemoved(String name) {
        Platform.runLater(() -> {
            store.removeByProductName(name);
            refreshVisibleTables();
        });
    }

    public void onServerNotice(String title, String message) {
        Platform.runLater(() -> showInfo(title, message));
    }

    public void onServerError(String message) {
        Platform.runLater(() -> showError(message));
    }

    public void updateBalanceFromServer(long balance) {
        Platform.runLater(() -> {
            store.walletByUserId(currentUserId()).ifPresent(wallet -> {
                long delta = balance - wallet.getBalance();
                wallet.setBalance(balance);
                if (delta != 0) {
                    store.walletTransactions().add(new WalletTransaction(store.nextId("tx"), currentUserId(),
                            delta > 0 ? DomainEnums.WalletTransactionType.DEPOSIT : DomainEnums.WalletTransactionType.ORDER_REFUND,
                            Math.abs(delta),
                            delta > 0 ? "Nhan thanh toan tu bidder" : "Hoan tien don hang",
                            LocalDateTime.now()));
                }
            });
            if (walletTable != null) {
                showWallet();
            }
        });
    }

    private boolean hasNoWinner(String winner) {
        return winner == null || winner.isBlank()
                || winner.equalsIgnoreCase("Khong co ai")
                || winner.equalsIgnoreCase("Không có ai");
    }

    private long parseMoneySafe(String value) {
        try {
            return parseMoney(value);
        } catch (Exception ignored) {
            return 0;
        }
    }

    private <T extends Enum<T>> T parseEnum(Class<T> enumType, String value, T fallback) {
        try {
            return Enum.valueOf(enumType, value);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private String currentUserId() {
        return Launcher.currentUserId == null || Launcher.currentUserId.isBlank()
                ? ModernUI.SELLER_ID
                : Launcher.currentUserId;
    }
}
