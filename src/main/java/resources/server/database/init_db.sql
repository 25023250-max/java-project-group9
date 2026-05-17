CREATE DATABASE IF NOT EXISTS auction_system;
USE auction_system;

-- USERS
CREATE TABLE users (
                       id INT PRIMARY KEY AUTO_INCREMENT,
                       username VARCHAR(50) NOT NULL UNIQUE,
                       password VARCHAR(255) NOT NULL,
                       role VARCHAR(20) NOT NULL
);

-- ITEMS
CREATE TABLE items (
                       id INT PRIMARY KEY AUTO_INCREMENT,
                       seller_id INT,
                       name VARCHAR(100) NOT NULL,
                       description TEXT,
                       starting_price DOUBLE NOT NULL,
                       category VARCHAR(50),

                       FOREIGN KEY (seller_id)
                           REFERENCES users(id)
);

-- AUCTIONS
CREATE TABLE auctions (
                          id INT PRIMARY KEY AUTO_INCREMENT,
                          item_id INT NOT NULL,
                          seller_id INT,
                          start_price DOUBLE,
                          current_price DOUBLE,
                          min_bid_step DOUBLE,
                          start_time DATETIME,
                          end_time DATETIME,
                          status VARCHAR(20),
                          FOREIGN KEY (item_id)
                              REFERENCES items(id)
);

-- BIDS
CREATE TABLE bids (
                      id INT PRIMARY KEY AUTO_INCREMENT,
                      auction_id INT NOT NULL,
                      bidder_id INT NOT NULL,
                      bid_amount DOUBLE NOT NULL,
                      bid_time DATETIME DEFAULT CURRENT_TIMESTAMP,
                      FOREIGN KEY (auction_id)
                          REFERENCES auctions(id),
                      FOREIGN KEY (bidder_id)
                          REFERENCES users(id)
);