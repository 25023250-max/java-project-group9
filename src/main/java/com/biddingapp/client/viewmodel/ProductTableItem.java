package com.biddingapp.client.viewmodel;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class ProductTableItem {
    private final StringProperty name;
    private final StringProperty price;
    private final StringProperty time;
    private final StringProperty imagePath;
    private final StringProperty status;
    private final StringProperty seller;

    private int remainingSeconds;
    private boolean approved = false;
    private long bidStep = 0;
    private String startTime = "--:--";
    private String endTime = "--:--";

    public ProductTableItem(String name, String imagePath, String price, String timeInput) {
        this.name = new SimpleStringProperty(name);
        this.imagePath = new SimpleStringProperty(imagePath);
        this.price = new SimpleStringProperty(price);
        this.status = new SimpleStringProperty("CHO DUYET");
        this.seller = new SimpleStringProperty("--");

        this.remainingSeconds = parseTimeInput(timeInput);
        this.time = new SimpleStringProperty("CHO DUYET");
    }

    public void setApproved(boolean approved) {
        this.approved = approved;
        if (approved) {
            this.status.set("DANG DAU GIA");
            updateTimeDisplay();
        } else {
            this.status.set("CHO DUYET");
            this.time.set("CHO DUYET");
        }
    }

    public boolean isApproved() { return approved; }

    public void setStartTime(String startTime) { this.startTime = startTime; updateTimeDisplay(); }
    public void setEndTime(String endTime) { this.endTime = endTime; updateTimeDisplay(); }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }

    private void updateTimeDisplay() {
        if (approved && remainingSeconds > 0) {
            this.time.set(startTime + " -> " + endTime + "  (" + formatTime(remainingSeconds) + ")");
        } else if (approved && remainingSeconds <= 0) {
            this.time.set(startTime + " -> " + endTime + "  (KET THUC)");
            this.status.set("KET THUC");
        } else {
            this.time.set("CHO DUYET");
        }
    }

    public void setBidStep(long bidStep) { this.bidStep = bidStep; }
    public long getBidStep() { return bidStep; }

    public void setSeller(String seller) { this.seller.set(seller); }
    public String getSeller() { return seller.get(); }
    public StringProperty sellerProperty() { return seller; }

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
        if (totalSeconds <= 0) return "KET THUC";
        int mins = totalSeconds / 60;
        int secs = totalSeconds % 60;
        return String.format("%02d:%02d", mins, secs);
    }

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

    public String getName() { return name.get(); }
    public String getPrice() { return price.get(); }
    public int getRemainingSeconds() { return remainingSeconds; }

    public StringProperty nameProperty() { return name; }
    public StringProperty priceProperty() { return price; }
    public StringProperty timeProperty() { return time; }
    public StringProperty imagePathProperty() { return imagePath; }
    public StringProperty statusProperty() { return status; }
}
