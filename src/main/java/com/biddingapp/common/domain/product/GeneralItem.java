package com.biddingapp.common.domain.product;

public class GeneralItem extends Item {
    private String category;

    public GeneralItem() {
    }

    public GeneralItem(String name, double startingPrice, String category) {
        super(name, startingPrice);
        this.category = category;
    }

    @Override
    public String getCategory() {
        return category == null || category.isBlank() ? "San pham tong hop" : category;
    }

    @Override
    public void displayInfo() {
        System.out.println("THONG TIN SAN PHAM");
        System.out.println("Ten: " + getName());
        System.out.println("Danh muc: " + getCategory());
        System.out.println("Gia khoi diem: " + getStartingPrice());
    }

    public void setCategory(String category) {
        this.category = category;
    }
}
