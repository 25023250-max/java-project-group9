package com.biddingapp.common.domain.product;

public class Electronics extends Item {
    private String brand;
    private int warrantyMonth;

    public Electronics(String id, String name, String description,
                       double startPrice, String brand, int warrantyMonth) {
        super(id, name, description, startPrice);
        this.brand = brand;
        this.warrantyMonth = warrantyMonth;
    }

    @Override
    public String getCategory() {
        return "Electronics";
    }

    @Override
    public void displayInfo() {
        System.out.println("Điện tử: " + getName()
                + " | Brand: " + brand
                + " | Bảo hành: " + warrantyMonth + " tháng"
                + " | Giá hiện tại: " + getCurrentPrice());
    }
}