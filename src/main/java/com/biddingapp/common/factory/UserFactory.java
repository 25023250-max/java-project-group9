package com.biddingapp.common.factory;

import com.biddingapp.common.domain.account.*;

public class UserFactory {

    public static User createUser(
            User.Role role,
            String username,
            String password,
            double balance
    ) {

        switch (role) {

            case BIDDER:

                return new Bidder(
                        username,
                        password,
                        balance,
                        ""
                );

            case SELLER:

                return new Seller(
                        username,
                        password,
                        balance,
                        "",
                        0
                );

            default:

                return null;
        }
    }
}