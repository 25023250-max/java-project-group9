package com.biddingapp.common.domain.product;

public class Vehicle extends Item {
    private int year;

    public Vehicle(String id, String name, String description,
                   double startPrice, int year) {
        super(id, name, description, startPrice);
        this.year = year;
    }

    @Override
    public String getCategory() {
        return "Vehicle";
    }

    @Override
    public void displayInfo() {
        System.out.println("Xe: " + getName()
                + " | Năm SX: " + year
                + " | Giá hiện tại: " + getCurrentPrice());
    }
}