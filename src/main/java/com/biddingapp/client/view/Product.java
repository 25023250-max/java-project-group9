package com.biddingapp.client.view;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class Product {
    private final StringProperty name;
    private final StringProperty price;
    private final StringProperty time;       // Hiển thị: "23:15 → 23:45" hoặc "CHỜ DUYỆT"
    private final StringProperty imagePath;
    private final StringProperty status;     // CHỜ DUYỆT / ĐANG ĐẤU GIÁ / KẾT THÚC
    private final StringProperty seller;     // Tên người bán

    private int remainingSeconds;
    private boolean approved = false;
    private long bidStep = 0;
    private String startTime = "--:--";
    private String endTime = "--:--";

    public Product(String name, String imagePath, String price, String timeInput) {
        this.name = new SimpleStringProperty(name);
        this.imagePath = new SimpleStringProperty(imagePath);
        this.price = new SimpleStringProperty(price);
        this.status = new SimpleStringProperty("CHỜ DUYỆT");
        this.seller = new SimpleStringProperty("--");

        this.remainingSeconds = parseTimeInput(timeInput);
        this.time = new SimpleStringProperty("CHỜ DUYỆT");
    }

    // --- TRẠNG THÁI DUYỆT ---
    public void setApproved(boolean approved) {
        this.approved = approved;
        if (approved) {
            this.status.set("ĐANG ĐẤU GIÁ");
            updateTimeDisplay();
        } else {
            this.status.set("CHỜ DUYỆT");
            this.time.set("CHỜ DUYỆT");
        }
    }

    public boolean isApproved() { return approved; }

    // --- THỜI GIAN BẮT ĐẦU / KẾT THÚC ---
    public void setStartTime(String startTime) { this.startTime = startTime; updateTimeDisplay(); }
    public void setEndTime(String endTime) { this.endTime = endTime; updateTimeDisplay(); }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }

    private void updateTimeDisplay() {
        if (approved && remainingSeconds > 0) {
            this.time.set(startTime + " → " + endTime + "  (" + formatTime(remainingSeconds) + ")");
        } else if (approved && remainingSeconds <= 0) {
            this.time.set(startTime + " → " + endTime + "  (KẾT THÚC)");
            this.status.set("KẾT THÚC");
        } else {
            this.time.set("CHỜ DUYỆT");
        }
    }

    // --- BƯỚC GIÁ ---
    public void setBidStep(long bidStep) { this.bidStep = bidStep; }
    public long getBidStep() { return bidStep; }

    // --- NGƯỜI BÁN ---
    public void setSeller(String seller) { this.seller.set(seller); }
    public String getSeller() { return seller.get(); }
    public StringProperty sellerProperty() { return seller; }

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
            } else if (cleanInput.endsWith("p") || cleanInput.endsWith("m")) {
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

    // Chỉ đếm ngược khi đã được duyệt
    public void tick() {
        if (approved && remainingSeconds > 0) {
            remainingSeconds--;
            updateTimeDisplay();
        }
    }

    public void setCurrentPrice(String newPrice) { this.price.set(newPrice); }
    public void setStatus(String status) { this.status.set(status); }

    public void setRemainingSeconds(int seconds) {
        this.remainingSeconds = seconds;
        if (approved) {
            updateTimeDisplay();
        }
    }

    // --- GETTERS ---
    public String getName() { return name.get(); }
    public String getPrice() { return price.get(); }
    public int getRemainingSeconds() { return remainingSeconds; }

    // --- PROPERTY BINDINGS ---
    public StringProperty nameProperty() { return name; }
    public StringProperty priceProperty() { return price; }
    public StringProperty timeProperty() { return time; }
    public StringProperty imagePathProperty() { return imagePath; }
    public StringProperty statusProperty() { return status; }
}