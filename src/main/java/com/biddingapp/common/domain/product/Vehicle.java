package com.biddingapp.common.domain.product;

public class Vehicle extends Item {
    private String engineType;
    private double mileage;

    public Vehicle() {}

    public Vehicle(String name, double startingPrice, String engineType, double mileage) {
        super(name, startingPrice);
        this.engineType = engineType;
        this.mileage = mileage;
    }

    @Override
    public String getCategory() {
        return "Phuong tien giao thong";
    }

    @Override
    public void displayInfo() {
        System.out.println("THONG TIN PHUONG TIEN");
        System.out.println("Ten: " + getName());
        System.out.println("Loai dong co: " + engineType);
        System.out.println("So km da di: " + mileage + " km");
        System.out.println("Gia khoi diem: " + getStartingPrice());
    }

    // Getter/Setter rieng
    public String getEngineType() { return engineType; }
    public void setEngineType(String engineType) { this.engineType = engineType; }
    public double getMileage() { return mileage; }
    public void setMileage(double mileage) { this.mileage = mileage; }
}