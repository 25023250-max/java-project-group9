package com.biddingapp.database;

import com.biddingapp.database.dao.AdminLogDao;
import com.biddingapp.database.dao.AuctionModelDao;
import com.biddingapp.database.dao.BidDao;
import com.biddingapp.database.dao.CategoryDao;
import com.biddingapp.database.dao.NotificationDao;
import com.biddingapp.database.dao.OrderDao;
import com.biddingapp.database.dao.ProductDao;
import com.biddingapp.database.dao.UserDao;
import com.biddingapp.database.dao.WalletDao;
import com.biddingapp.database.dao.WalletTransactionDao;

public final class DatabaseStore {
    private static final DatabaseStore INSTANCE = new DatabaseStore();

    private final UserDao users = new UserDao();
    private final CategoryDao categories = new CategoryDao();
    private final ProductDao products = new ProductDao();
    private final AuctionModelDao auctions = new AuctionModelDao();
    private final BidDao bids = new BidDao();
    private final WalletDao wallets = new WalletDao();
    private final WalletTransactionDao walletTransactions = new WalletTransactionDao();
    private final OrderDao orders = new OrderDao();
    private final NotificationDao notifications = new NotificationDao();
    private final AdminLogDao adminLogs = new AdminLogDao();

    private DatabaseStore() {
    }

    public static DatabaseStore getInstance() {
        return INSTANCE;
    }

    public UserDao users() { return users; }
    public CategoryDao categories() { return categories; }
    public ProductDao products() { return products; }
    public AuctionModelDao auctions() { return auctions; }
    public BidDao bids() { return bids; }
    public WalletDao wallets() { return wallets; }
    public WalletTransactionDao walletTransactions() { return walletTransactions; }
    public OrderDao orders() { return orders; }
    public NotificationDao notifications() { return notifications; }
    public AdminLogDao adminLogs() { return adminLogs; }
}
