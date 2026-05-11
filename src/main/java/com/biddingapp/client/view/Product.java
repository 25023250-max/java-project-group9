package com.biddingapp.client.view;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class Product {
    private final StringProperty name;
    private final StringProperty price;
    private final StringProperty time;
    private final StringProperty imagePath;
    private int remainingSeconds;

    // THÊM: Trạng thái duyệt của sản phẩm
    private boolean approved = false;

    public Product(String name, String imagePath, String price, String timeInput) {
        this.name = new SimpleStringProperty(name);
        this.imagePath = new SimpleStringProperty(imagePath);
        this.price = new SimpleStringProperty(price);

        this.remainingSeconds = parseTimeInput(timeInput);

        // MẶC ĐỊNH: Khi mới tạo sẽ hiện ĐANG CHỜ DUYỆT
        this.time = new SimpleStringProperty("ĐANG CHỜ DUYỆT");
    }

    // --- CẬP NHẬT TRẠNG THÁI DUYỆT ---
    public void setApproved(boolean approved) {
        this.approved = approved;
        if (approved) {
            // Nếu được duyệt, hiển thị con số thời gian ngay
            this.time.set(formatTime(remainingSeconds));
        } else {
            this.time.set("ĐANG CHỜ DUYỆT");
        }
    }

    public boolean isApproved() {
        return approved;
    }

    // --- XỬ LÝ THỜI GIAN ---
    private int parseTimeInput(String input) {
        if (input == null || input.isEmpty()) return 0;
        String cleanInput = input.trim().toLowerCase();
        try {
            if (cleanInput.contains(":")) {
                String[] parts = cleanInput.split(":");
                int m = Integer.parseInt(parts[0]);
                int s = (parts.length > 1) ? Integer.parseInt(parts[1]) : 0;
                return m * 60 + s;
            }
            else if (cleanInput.endsWith("p") || cleanInput.endsWith("m")) {
                String val = cleanInput.replaceAll("[^0-9]", "");
                return Integer.parseInt(val) * 60;
            }
            return Integer.parseInt(cleanInput.replaceAll("[^0-9]", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    private String formatTime(int totalSeconds) {
        if (totalSeconds <= 0) return "KẾT THÚC";
        int mins = totalSeconds / 60;
        int secs = totalSeconds % 60;
        return String.format("%02d:%02d", mins, secs);
    }

    // CHỈNH SỬA: Chỉ đếm ngược khi đã được duyệt
    public void tick() {
        if (approved && remainingSeconds > 0) {
            remainingSeconds--;
            this.time.set(formatTime(remainingSeconds));
        }
    }

    public void setCurrentPrice(String newPrice) {
        this.price.set(newPrice);
    }

    public void setRemainingSeconds(int seconds) {
        this.remainingSeconds = seconds;
        // Nếu đã duyệt thì mới cập nhật số giây lên màn hình,
        // còn chưa duyệt thì cứ giữ chữ "ĐANG CHỜ DUYỆT"
        if (approved) {
            this.time.set(formatTime(seconds));
        }
    }

    public String getName() { return name.get(); }
    public String getPrice() { return price.get(); }
    public int getRemainingSeconds() { return remainingSeconds; }

    public StringProperty nameProperty() { return name; }
    public StringProperty priceProperty() { return price; }
    public StringProperty timeProperty() { return time; }
    public StringProperty imagePathProperty() { return imagePath; }
}