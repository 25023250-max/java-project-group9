package com.biddingapp.common.domain.product;

import com.biddingapp.common.domain.BaseEntity;

public abstract class Item extends BaseEntity {
    private String name;
    private double startingPrice;

    public Item() {}

    public Item(String name, double startingPrice) {
        super();
        this.name = name;
        this.startingPrice = startingPrice;
    }

    public abstract String getCategory();
    public abstract void displayInfo();
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getStartingPrice() { return startingPrice; }
    public void setStartingPrice(double startingPrice) { this.startingPrice = startingPrice; }
}
