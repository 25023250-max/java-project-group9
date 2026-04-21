package com.biddingapp.common.domain.product;

public class Art extends Item {
    private String artist;

    public Art(String id, String name, String description,
               double startPrice, String artist) {
        super(id, name, description, startPrice);
        this.artist = artist;
    }

    @Override
    public String getCategory() {
        return "Art";
    }

    @Override
    public void displayInfo() {
        System.out.println("Tranh: " + getName()
                + " | Artist: " + artist
                + " | Giá hiện tại: " + getCurrentPrice());
    }
}