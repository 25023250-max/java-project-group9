package com.biddingapp.common.domain.product;

public class Art extends Item {
    private String artistName;
    private int creationYear;

    public Art() {}

    public Art(String name, double startingPrice, String artistName, int creationYear) {
        super(name, startingPrice);
        this.artistName = artistName;
        this.creationYear = creationYear;
    }

    @Override
    public String getCategory() {
        return "Tac pham nghe thuat";
    }

    @Override
    public void displayInfo() {
        System.out.println("--- THONG TIN TAC PHAM NGHE THUAT ---");
        System.out.println("Ten: " + getName());
        System.out.println("Hoa si: " + artistName);
        System.out.println("Nam sang tac: " + creationYear);
        System.out.println("Gia khoi diem: " + getStartingPrice());
    }

    // Getter/Setter rieng
    public String getArtistName() { return artistName; }
    public void setArtistName(String artistName) { this.artistName = artistName; }
    public int getCreationYear() { return creationYear; }
    public void setCreationYear(int creationYear) { this.creationYear = creationYear; }
}