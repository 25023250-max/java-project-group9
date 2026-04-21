package com.biddingapp.common.domain.product;

public abstract class Item {
    private String id;
    private String name;
    private String description;
    private double startPrice;
    private double currentPrice;

    public Item(String id, String name, String description, double startPrice) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.startPrice = startPrice;
        this.currentPrice = startPrice;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public double getStartPrice() {
        return startPrice;
    }

    public double getCurrentPrice() {
        return currentPrice;
    }

    public void setCurrentPrice(double currentPrice) {
        this.currentPrice = currentPrice;
    }

    public String getDescription() {
        return description;
    }

    public abstract String getCategory();

    public abstract void displayInfo();
}