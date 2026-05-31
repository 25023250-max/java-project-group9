package com.biddingapp.client.helper;

import com.biddingapp.model.Auction;
import com.biddingapp.model.DomainEnums;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public final class ModernUI {
    public static final String ADMIN_ID = "u-admin";
    public static final String SELLER_ID = "u-seller";
    public static final String BIDDER_ID = "u-bidder";

    private static final NumberFormat MONEY_FORMAT = NumberFormat.getInstance(new Locale("vi", "VN"));
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static final Map<String, Image> IMAGE_CACHE = new ConcurrentHashMap<>();

    private ModernUI() {
    }

    public static String money(long amount) {
        return MONEY_FORMAT.format(amount) + " VND";
    }

    public static String dateTime(LocalDateTime value) {
        return value == null ? "--" : DATE_TIME.format(value);
    }

    public static String timeLeft(LocalDateTime endTime) {
        if (endTime == null) {
            return "--";
        }
        Duration duration = Duration.between(LocalDateTime.now(), endTime);
        if (duration.isNegative() || duration.isZero()) {
            return "Đã kết thúc";
        }
        long days = duration.toDays();
        long hours = duration.toHoursPart();
        long minutes = duration.toMinutesPart();
        long seconds = duration.toSecondsPart();
        if (days > 0) {
            return days + "d " + hours + "h " + minutes + "m";
        }
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    public static String auctionTimeLeft(Auction auction) {
        if (auction == null) {
            return "--";
        }
        if (auction.getStatus() == DomainEnums.AuctionStatus.PENDING_APPROVAL) {
            return "Chờ duyệt";
        }
        if (auction.getStatus() == DomainEnums.AuctionStatus.APPROVED) {
            return "Đã duyệt";
        }
        return timeLeft(auction.getEndTime());
    }

    public static Button primaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("btn-primary");
        button.setMaxWidth(Double.MAX_VALUE);
        return button;
    }

    public static Button secondaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("btn-secondary");
        button.setMaxWidth(Double.MAX_VALUE);
        return button;
    }

    public static Button dangerButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("btn-danger");
        button.setMaxWidth(Double.MAX_VALUE);
        return button;
    }

    public static VBox sidebar(String title, String userName, String role, Button... menuButtons) {
        VBox sidebar = new VBox(12);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(250);

        Label brand = new Label(title);
        brand.getStyleClass().add("brand");

        HBox identity = new HBox(12);
        identity.setAlignment(Pos.CENTER_LEFT);
        identity.getStyleClass().add("identity-box");
        Label avatar = new Label(initials(userName));
        avatar.getStyleClass().add("avatar");
        VBox userBox = new VBox(3);
        Label name = new Label(userName);
        name.getStyleClass().add("identity-name");
        Label roleLabel = new Label(role + " - Online");
        roleLabel.getStyleClass().add("identity-role");
        userBox.getChildren().addAll(name, roleLabel);
        identity.getChildren().addAll(avatar, userBox);

        VBox menu = new VBox(8);
        menu.getChildren().addAll(menuButtons);
        for (Button button : menuButtons) {
            button.getStyleClass().add("nav-button");
            button.setMaxWidth(Double.MAX_VALUE);
            button.setAlignment(Pos.CENTER_LEFT);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Button logout = dangerButton("Đăng xuất");
        logout.setOnAction(event -> System.exit(0));

        sidebar.getChildren().addAll(brand, identity, menu, spacer, logout);
        return sidebar;
    }

    public static void setActive(Button active, Button... buttons) {
        for (Button button : buttons) {
            button.getStyleClass().remove("nav-active");
        }
        if (!active.getStyleClass().contains("nav-active")) {
            active.getStyleClass().add("nav-active");
        }
    }

    public static VBox statCard(String icon, String title, String value, String note, String toneClass) {
        VBox card = new VBox(7);
        card.getStyleClass().addAll("card", "stat-card");
        HBox top = new HBox(10);
        top.setAlignment(Pos.CENTER_LEFT);
        Label iconLabel = new Label(icon);
        iconLabel.getStyleClass().addAll("stat-icon", toneClass);
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("muted");
        top.getChildren().addAll(iconLabel, titleLabel);

        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("stat-value");
        Label noteLabel = new Label(note);
        noteLabel.getStyleClass().add("stat-note");
        card.getChildren().addAll(top, valueLabel, noteLabel);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    public static VBox section(String title, Node content) {
        VBox box = new VBox(12);
        box.getStyleClass().add("card");
        Label label = new Label(title);
        label.getStyleClass().add("section-title");
        box.getChildren().addAll(label, content);
        VBox.setVgrow(content, Priority.ALWAYS);
        return box;
    }

    public static String statusText(Enum<?> status) {
        if (status == null) {
            return "--";
        }
        return switch (status.name()) {
            case "DRAFT" -> "Bản nháp";
            case "PENDING_APPROVAL" -> "Chờ duyệt";
            case "APPROVED" -> "Đã duyệt";
            case "ACTIVE" -> "Đang đấu giá";
            case "ENDED" -> "Đã kết thúc";
            case "AWAITING_PAYMENT" -> "Chờ thanh toán";
            case "COMPLETED" -> "Hoàn tất";
            case "CANCELLED" -> "Đã hủy";
            case "REJECTED" -> "Từ chối";
            case "DISPUTED" -> "Tranh chấp";
            case "UNPAID" -> "Chưa thanh toán";
            case "HELD" -> "Tạm giữ";
            case "PAID" -> "Đã thanh toán";
            case "REFUNDED" -> "Đã hoàn tiền";
            case "WAITING" -> "Chờ xử lý";
            case "PREPARING" -> "Đang chuẩn bị";
            case "SHIPPING" -> "Đang giao";
            case "DELIVERED" -> "Đã giao";
            case "RECEIVED" -> "Đã nhận";
            case "LOCKED" -> "Đã khóa";
            case "WARNED" -> "Cảnh cáo";
            case "SELLER" -> "Người bán";
            case "BIDDER" -> "Người mua";
            case "ADMIN" -> "Quản trị";
            case "PENDING" -> "Chờ xử lý";
            case "PROCESSING" -> "Đang xử lý";
            case "RESOLVED" -> "Đã xử lý";
            case "UNSOLD" -> "Khong ban duoc";
            default -> status.name();
        };
    }

    public static String walletTypeText(Enum<?> type) {
        if (type == null) {
            return "--";
        }
        return switch (type.name()) {
            case "DEPOSIT" -> "Nạp tiền";
            case "WITHDRAW" -> "Rút tiền";
            case "BID_HOLD" -> "Tạm giữ bid";
            case "OUTBID_REFUND" -> "Hoàn tiền vượt giá";
            case "WIN_PAYMENT" -> "Thanh toán thắng cuộc";
            case "ORDER_REFUND" -> "Hoàn tiền đơn hàng";
            case "ADMIN_ADJUST" -> "Admin điều chỉnh";
            default -> type.name();
        };
    }

    public static <T> TableColumn<T, String> column(String title, int width, Function<T, String> mapper) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(data -> new ReadOnlyStringWrapper(mapper.apply(data.getValue())));
        return column;
    }

    public static <T> TableColumn<T, String> badgeColumn(String title, int width, Function<T, String> mapper) {
        TableColumn<T, String> column = column(title, width, mapper);
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(item);
                badge.getStyleClass().addAll("badge", badgeTone(item));
                setText(null);
                setGraphic(badge);
            }
        });
        return column;
    }

    public static <T> void setupTable(TableView<T> table, String emptyTitle, String emptyDescription) {
        table.getStyleClass().add("modern-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox placeholder = new VBox(6);
        placeholder.setAlignment(Pos.CENTER);
        placeholder.getStyleClass().add("empty-state");
        Label icon = new Label("[ ]");
        icon.getStyleClass().add("empty-icon");
        Label title = new Label(emptyTitle);
        title.getStyleClass().add("empty-title");
        Label description = new Label(emptyDescription);
        description.getStyleClass().add("muted");
        placeholder.getChildren().addAll(icon, title, description);
        table.setPlaceholder(placeholder);
        table.setFixedCellSize(40);
    }

    public static StackPane imageBox(String label) {
        StackPane box = new StackPane();
        box.getStyleClass().add("image-box");
        box.setPrefSize(190, 145);
        box.setMinSize(150, 110);

        ImageView imageView = imageView(label, 180, 135);
        if (imageView.getImage() != null) {
            box.getChildren().add(imageView);
        } else {
            Label imageLabel = new Label(shortImageLabel(label));
            imageLabel.getStyleClass().add("image-label");
            imageLabel.setWrapText(true);
            imageLabel.setMaxWidth(170);
            box.getChildren().add(imageLabel);
        }
        return box;
    }

    private static ImageView imageView(String source, double width, double height) {
        ImageView imageView = new ImageView();
        imageView.setFitWidth(width);
        imageView.setFitHeight(height);
        imageView.setPreserveRatio(true);
        imageView.setSmooth(true);
        imageView.setCache(true);
        if (source == null || source.isBlank()) {
            return imageView;
        }
        try {
            Image embeddedImage = cachedEmbeddedImage(source, width, height);
            if (embeddedImage != null) {
                imageView.setImage(embeddedImage);
                return imageView;
            }

            if (source.startsWith("http://") || source.startsWith("https://")) {
                imageView.setImage(IMAGE_CACHE.computeIfAbsent(cacheKey(source, width, height),
                        key -> new Image(source, width, height, true, true, true)));
                return imageView;
            }

            File file = new File(source);
            if (file.exists()) {
                String uri = file.toURI().toString();
                imageView.setImage(IMAGE_CACHE.computeIfAbsent(cacheKey(uri, width, height),
                        key -> new Image(uri, width, height, true, true)));
            }
        } catch (Exception ignored) {
            imageView.setImage(null);
        }
        return imageView;
    }

    private static Image cachedEmbeddedImage(String source, double width, double height) {
        if (!source.startsWith("image-data:")) {
            return null;
        }
        return IMAGE_CACHE.computeIfAbsent(cacheKey(source, width, height), key -> embeddedImage(source, width, height));
    }

    private static Image embeddedImage(String source, double width, double height) {
        if (!source.startsWith("image-data:")) {
            return null;
        }

        int mimeEnd = source.indexOf(':', "image-data:".length());
        if (mimeEnd < 0 || mimeEnd + 1 >= source.length()) {
            return null;
        }

        try {
            byte[] bytes = Base64.getDecoder().decode(source.substring(mimeEnd + 1));
            return new Image(new ByteArrayInputStream(bytes), width, height, true, true);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String cacheKey(String source, double width, double height) {
        return source + "|" + Math.round(width) + "x" + Math.round(height);
    }

    private static String shortImageLabel(String source) {
        if (source == null || source.isBlank()) {
            return "Chưa có ảnh";
        }
        if (source.startsWith("image-data:")) {
            return "Anh san pham";
        }
        String name = new File(source).getName();
        if (name.length() <= 22) {
            return name;
        }
        return name.substring(0, 19) + "...";
    }

    public static XYChart.Series<String, Number> series(String name, Number... values) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(name);
        for (int i = 0; i < values.length; i++) {
            series.getData().add(new XYChart.Data<>("T" + (i + 1), values[i]));
        }
        return series;
    }

    public static CategoryAxis categoryAxis() {
        CategoryAxis axis = new CategoryAxis();
        axis.setTickLabelFill(javafx.scene.paint.Color.web("#64748b"));
        return axis;
    }

    public static NumberAxis numberAxis() {
        NumberAxis axis = new NumberAxis();
        axis.setTickLabelFill(javafx.scene.paint.Color.web("#64748b"));
        return axis;
    }

    private static String badgeTone(String status) {
        String value = status.toUpperCase(Locale.ROOT);
        if (value.contains("ACTIVE") || value.contains("DANG") || value.contains("PAID") || value.contains("COMPLETED")) {
            return "badge-success";
        }
        if (value.contains("PENDING") || value.contains("AWAITING") || value.contains("CHO") || value.contains("HELD")) {
            return "badge-warning";
        }
        if (value.contains("CANCEL") || value.contains("REJECT") || value.contains("DISPUT") || value.contains("LOCKED")) {
            return "badge-danger";
        }
        if (value.contains("SOLD")) {
            return "badge-purple";
        }
        return "badge-muted";
    }

    private static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }

    public static VBox page(String title, String subtitle, Node content) {
        VBox page = new VBox(18);
        page.setPadding(new Insets(24));
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("page-title");
        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.getStyleClass().add("page-subtitle");
        page.getChildren().addAll(titleLabel, subtitleLabel, content);
        VBox.setVgrow(content, Priority.ALWAYS);
        page.setMaxWidth(Double.MAX_VALUE);
        return page;
    }

    public static ScrollPane scroll(Node content) {
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setPadding(Insets.EMPTY);
        return scrollPane;
    }
}
