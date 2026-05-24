package com.biddingapp.common.domain.product;

public class Electronics extends Item {
    private String brand;
    private int warrantyMonths;

    public Electronics() {}
    public Electronics(String name, double startingPrice, String brand, int warrantyMonths) {
        super(name, startingPrice);
        this.brand = brand;
        this.warrantyMonths = warrantyMonths;
    }

    @Override
    public String getCategory() {
        return "Do dien tu";
    }

    @Override
    public void displayInfo() {
        System.out.println("THONG TIN DO DIEN TU");
        System.out.println("Ten: " + getName());
        System.out.println("Thuong hieu: " + brand);
        System.out.println("Bao hanh: " + warrantyMonths + " thang");
        System.out.println("Gia khoi diem: " + getStartingPrice());
    }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public int getWarrantyMonths() { return warrantyMonths; }
    public void setWarrantyMonths(int warrantyMonths) { this.warrantyMonths = warrantyMonths; }
}
