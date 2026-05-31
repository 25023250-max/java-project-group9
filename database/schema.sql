CREATE DATABASE IF NOT EXISTS duanlon
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE duanlon;

CREATE TABLE IF NOT EXISTS users (
    id VARCHAR(40) PRIMARY KEY,
    username VARCHAR(80) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    phone VARCHAR(30),
    address VARCHAR(255),
    role ENUM('SELLER', 'BIDDER', 'ADMIN') NOT NULL,
    status ENUM('ACTIVE', 'LOCKED', 'WARNED') NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS categories (
    id VARCHAR(40) PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    description VARCHAR(500),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS products (
    id VARCHAR(40) PRIMARY KEY,
    seller_id VARCHAR(40) NOT NULL,
    category_id VARCHAR(40) NOT NULL,
    name VARCHAR(180) NOT NULL,
    description TEXT,
    image MEDIUMTEXT,
    image_url VARCHAR(1000),
    item_condition VARCHAR(120),
    status ENUM('DRAFT', 'PENDING_APPROVAL', 'APPROVED', 'ACTIVE', 'ENDED', 'SOLD', 'UNSOLD', 'CANCELLED', 'REJECTED', 'DISPUTED') NOT NULL,
    buy_now_price BIGINT,
    shipping_info VARCHAR(500),
    buyer_note VARCHAR(500),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_products_seller FOREIGN KEY (seller_id) REFERENCES users(id),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories(id)
);

-- Keep existing development databases compatible with image-data:<mime>:<base64> values.
ALTER TABLE products MODIFY COLUMN image MEDIUMTEXT;

CREATE TABLE IF NOT EXISTS auctions (
    id VARCHAR(40) PRIMARY KEY,
    product_id VARCHAR(40) NOT NULL UNIQUE,
    start_price BIGINT NOT NULL,
    current_price BIGINT NOT NULL,
    min_step BIGINT NOT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    status ENUM('DRAFT', 'PENDING_APPROVAL', 'APPROVED', 'ACTIVE', 'ENDED', 'AWAITING_PAYMENT', 'COMPLETED', 'CANCELLED', 'REJECTED', 'DISPUTED') NOT NULL,
    winner_id VARCHAR(40),
    leading_bidder_id VARCHAR(40),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_auctions_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT fk_auctions_winner FOREIGN KEY (winner_id) REFERENCES users(id),
    CONSTRAINT fk_auctions_leading_bidder FOREIGN KEY (leading_bidder_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS bids (
    id VARCHAR(40) PRIMARY KEY,
    auction_id VARCHAR(40) NOT NULL,
    bidder_id VARCHAR(40) NOT NULL,
    amount BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bids_auction FOREIGN KEY (auction_id) REFERENCES auctions(id) ON DELETE CASCADE,
    CONSTRAINT fk_bids_bidder FOREIGN KEY (bidder_id) REFERENCES users(id)
);

CREATE INDEX idx_bids_auction_amount ON bids (auction_id, amount DESC);
CREATE INDEX idx_bids_bidder_created ON bids (bidder_id, created_at DESC);

CREATE TABLE IF NOT EXISTS wallets (
    id VARCHAR(40) PRIMARY KEY,
    user_id VARCHAR(40) NOT NULL UNIQUE,
    balance BIGINT NOT NULL DEFAULT 0,
    frozen_balance BIGINT NOT NULL DEFAULT 0,
    total_deposit BIGINT NOT NULL DEFAULT 0,
    total_withdraw BIGINT NOT NULL DEFAULT 0,
    total_spent BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_wallets_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS wallet_transactions (
    id VARCHAR(40) PRIMARY KEY,
    user_id VARCHAR(40) NOT NULL,
    type ENUM('DEPOSIT', 'WITHDRAW', 'BID_HOLD', 'OUTBID_REFUND', 'WIN_PAYMENT', 'ORDER_REFUND', 'ADMIN_ADJUST') NOT NULL,
    amount BIGINT NOT NULL,
    description VARCHAR(500),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_wallet_transactions_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS orders (
    id VARCHAR(40) PRIMARY KEY,
    auction_id VARCHAR(40) NOT NULL UNIQUE,
    seller_id VARCHAR(40) NOT NULL,
    buyer_id VARCHAR(40) NOT NULL,
    final_price BIGINT NOT NULL,
    payment_status ENUM('UNPAID', 'HELD', 'PAID', 'REFUNDED') NOT NULL,
    shipping_status ENUM('WAITING', 'PREPARING', 'SHIPPING', 'DELIVERED', 'RECEIVED') NOT NULL,
    order_status ENUM('AWAITING_PAYMENT', 'PAID', 'SHIPPING', 'DELIVERED', 'COMPLETED', 'CANCELLED', 'DISPUTED') NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_orders_auction FOREIGN KEY (auction_id) REFERENCES auctions(id),
    CONSTRAINT fk_orders_seller FOREIGN KEY (seller_id) REFERENCES users(id),
    CONSTRAINT fk_orders_buyer FOREIGN KEY (buyer_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS notifications (
    id VARCHAR(40) PRIMARY KEY,
    user_id VARCHAR(40) NOT NULL,
    title VARCHAR(180) NOT NULL,
    content TEXT,
    type ENUM('PRODUCT', 'BID', 'AUCTION', 'PAYMENT', 'SHIPPING', 'REPORT', 'SYSTEM') NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS reports (
    id VARCHAR(40) PRIMARY KEY,
    reporter_id VARCHAR(40) NOT NULL,
    target_user_id VARCHAR(40),
    product_id VARCHAR(40),
    auction_id VARCHAR(40),
    reason TEXT NOT NULL,
    status ENUM('PENDING', 'PROCESSING', 'RESOLVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reports_reporter FOREIGN KEY (reporter_id) REFERENCES users(id),
    CONSTRAINT fk_reports_target_user FOREIGN KEY (target_user_id) REFERENCES users(id),
    CONSTRAINT fk_reports_product FOREIGN KEY (product_id) REFERENCES products(id),
    CONSTRAINT fk_reports_auction FOREIGN KEY (auction_id) REFERENCES auctions(id)
);

CREATE TABLE IF NOT EXISTS reviews (
    id VARCHAR(40) PRIMARY KEY,
    order_id VARCHAR(40) NOT NULL,
    reviewer_id VARCHAR(40) NOT NULL,
    reviewed_user_id VARCHAR(40) NOT NULL,
    rating INT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reviews_order FOREIGN KEY (order_id) REFERENCES orders(id),
    CONSTRAINT fk_reviews_reviewer FOREIGN KEY (reviewer_id) REFERENCES users(id),
    CONSTRAINT fk_reviews_reviewed_user FOREIGN KEY (reviewed_user_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS admin_logs (
    id VARCHAR(40) PRIMARY KEY,
    admin_id VARCHAR(40) NOT NULL,
    action VARCHAR(120) NOT NULL,
    description TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_admin_logs_admin FOREIGN KEY (admin_id) REFERENCES users(id)
);

INSERT IGNORE INTO users (id, username, full_name, email, password, phone, address, role, status, created_at) VALUES
('u-admin', 'admin', 'admin', 'admin@auctionpro.vn', '123', '0900000001', 'Ha Noi', 'ADMIN', 'ACTIVE', NOW()),
('u-seller', 'seller', 'seller', 'seller@auctionpro.vn', '123', '0912000000', '12 Nguyen Hue, HCM', 'SELLER', 'ACTIVE', NOW()),
('u-bidder', 'bidder', 'bidder', 'bidder@auctionpro.vn', '123', '0988000000', '34 Le Loi, HCM', 'BIDDER', 'ACTIVE', NOW());

INSERT IGNORE INTO categories (id, name, description, created_at) VALUES
('c-tech', 'Cong nghe', 'Laptop, camera, thiet bi so', NOW()),
('c-art', 'Nghe thuat', 'Tranh, tuong, do trang tri', NOW()),
('c-fashion', 'Thoi trang', 'Tui xach, giay, phu kien', NOW());

INSERT IGNORE INTO wallets (id, user_id, balance, frozen_balance, total_deposit, total_withdraw, total_spent, created_at) VALUES
('w-admin', 'u-admin', 0, 0, 0, 0, 0, NOW()),
('w-seller', 'u-seller', 150000000, 0, 0, 0, 0, NOW()),
('w-bidder', 'u-bidder', 10000000, 0, 10000000, 0, 0, NOW());

INSERT IGNORE INTO notifications (id, user_id, title, content, type, is_read, created_at) VALUES
('nt-system-ready', 'u-admin', 'He thong san sang', 'Cho nguoi ban dang san pham dau tien.', 'SYSTEM', FALSE, NOW());

INSERT IGNORE INTO admin_logs (id, admin_id, action, description, created_at) VALUES
('log-seed', 'u-admin', 'SEED', 'Khoi tao he thong Auction Pro', NOW());
