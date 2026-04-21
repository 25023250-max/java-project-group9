package com.biddingapp.common.domain.account;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Seller extends User implements Serializable {

    private static final long serialVersionUID = 1L;

    // Danh sách ID sản phẩm mà seller đã đăng
    private List<Integer> itemIds;

    public Seller() {
        super();
        this.setRole("SELLER");
        this.itemIds = new ArrayList<>();
    }

    public Seller(int id, String username, String password, String fullName) {
        super(id, username, password, fullName, "SELLER");
        this.itemIds = new ArrayList<>();
    }

    public Seller(int id, String username, String password, String fullName, List<Integer> itemIds) {
        super(id, username, password, fullName, "SELLER");
        this.itemIds = itemIds != null ? itemIds : new ArrayList<>();
    }

    public List<Integer> getItemIds() {
        return itemIds;
    }

    public void setItemIds(List<Integer> itemIds) {
        this.itemIds = itemIds;
    }

    // Thêm sản phẩm mới vào danh sách seller quản lý
    public void addItem(int itemId) {
        if (!itemIds.contains(itemId)) {
            itemIds.add(itemId);
        }
    }

    // Xóa sản phẩm khỏi danh sách seller quản lý
    public void removeItem(int itemId) {
        itemIds.remove(Integer.valueOf(itemId));
    }

    // Kiểm tra seller có sở hữu sản phẩm này không
    public boolean ownsItem(int itemId) {
        return itemIds.contains(itemId);
    }

    @Override
    public String toString() {
        return "Seller{" +
                "id=" + getId() +
                ", username='" + getUsername() + '\'' +
                ", fullName='" + getFullName() + '\'' +
                ", role='" + getRole() + '\'' +
                ", itemIds=" + itemIds +
                '}';
    }
}