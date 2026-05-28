package com.biddingapp.service;

import com.biddingapp.common.domain.account.Admin;
import com.biddingapp.common.domain.account.Bidder;
import com.biddingapp.common.domain.account.Seller;
import com.biddingapp.common.domain.product.Art;
import com.biddingapp.common.domain.product.Electronics;
import com.biddingapp.common.domain.product.GeneralItem;
import com.biddingapp.common.domain.product.Item;
import com.biddingapp.common.domain.product.Vehicle;
import com.biddingapp.model.Auction;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.Product;
import com.biddingapp.model.User;

import java.time.LocalDate;
import java.util.Locale;

public final class DomainMapper {
    private DomainMapper() {
    }

    public static com.biddingapp.common.domain.account.User toDomainAccount(User user, long balance) {
        if (user == null) {
            throw new IllegalArgumentException("User khong duoc null.");
        }
        if (user.getRole() == DomainEnums.Role.ADMIN) {
            return new Admin(user.getUsername(), user.getPassword(), balance, 1);
        }
        if (user.getRole() == DomainEnums.Role.SELLER) {
            return new Seller(user.getUsername(), user.getPassword(), balance, user.getFullName(), 0);
        }
        return new Bidder(user.getUsername(), user.getPassword(), balance, user.getAddress());
    }

    public static String domainRoleText(User user, long balance) {
        return toDomainAccount(user, balance).getRole().name();
    }

    public static Item toDomainItem(Product product, Auction auction, String categoryName) {
        if (product == null || auction == null) {
            throw new IllegalArgumentException("Product va auction khong duoc null.");
        }

        String category = categoryName == null ? "" : categoryName.trim();
        String normalized = category.toLowerCase(Locale.ROOT);
        double startPrice = auction.getStartPrice();
        String condition = product.getCondition() == null || product.getCondition().isBlank()
                ? "Chua cap nhat"
                : product.getCondition();

        if (normalized.contains("nghe") || normalized.contains("art") || normalized.contains("tranh")) {
            return new Art(product.getName(), startPrice, "Chua cap nhat", LocalDate.now().getYear());
        }
        if (normalized.contains("cong") || normalized.contains("dien") || normalized.contains("tech")
                || normalized.contains("laptop") || normalized.contains("camera")) {
            return new Electronics(product.getName(), startPrice, condition, 12);
        }
        if (normalized.contains("xe") || normalized.contains("vehicle") || normalized.contains("phuong tien")) {
            return new Vehicle(product.getName(), startPrice, condition, 0);
        }
        return new GeneralItem(product.getName(), startPrice, category.isBlank() ? "San pham tong hop" : category);
    }

    public static String domainItemCategory(Product product, Auction auction, String categoryName) {
        return toDomainItem(product, auction, categoryName).getCategory();
    }
}
