package com.biddingapp.server.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ProxyBidCalculator {
    private ProxyBidCalculator() {
    }

    public record Decision(String bidder, long amount) {
    }

    private record Candidate(String bidder, long limit, boolean currentLeader) {
    }

    public static Optional<Decision> nextBid(long currentPrice, long bidStep, String currentLeader,
                                             Map<String, Long> limits, Map<String, Long> balances) {
        if (bidStep <= 0 || limits == null || limits.isEmpty()) {
            return Optional.empty();
        }

        /*
         * Auto-bid rule:
         * - currentPrice is the visible price after the latest manual bid.
         * - currentLeader is the bidder currently leading at that visible price.
         * - limits contains each user's max auto-bid amount.
         *
         * Example: visible price = 150, step = 5, User 1 max = 200.
         * The minimum counter bid is 155. Since 155 <= 200, User 1 can auto-bid
         * 155 and stay leader. If the challenger effectively goes above 200,
         * User 1 is no longer eligible and the challenger remains leader.
         */
        String leader = currentLeader == null ? "" : currentLeader.trim();
        long minimum = currentPrice + bidStep;
        List<Candidate> candidates = new ArrayList<>();
        for (Map.Entry<String, Long> entry : limits.entrySet()) {
            String bidder = entry.getKey();
            long effectiveLimit = Math.min(entry.getValue(), balances.getOrDefault(bidder, 0L));
            // User can participate only if their max/balance can cover the next required bid.
            // The current leader is kept as a candidate so ties can still prefer the existing leader.
            if (effectiveLimit >= minimum || bidder.equalsIgnoreCase(leader)) {
                candidates.add(new Candidate(bidder, effectiveLimit, bidder.equalsIgnoreCase(leader)));
            }
        }

        if (!leader.isBlank() && candidates.stream().noneMatch(candidate -> candidate.currentLeader())) {
            candidates.add(new Candidate(leader, currentPrice, true));
        }
        if (candidates.isEmpty()) {
            return Optional.empty();
        }

        Comparator<Candidate> ranking = Comparator.comparingLong(Candidate::limit).reversed()
                .thenComparing(candidate -> !candidate.currentLeader())
                .thenComparing(Candidate::bidder, String.CASE_INSENSITIVE_ORDER);
        candidates.sort(ranking);

        Candidate winner = candidates.get(0);
        Candidate runnerUp = candidates.size() > 1 ? candidates.get(1) : null;
        if (winner.currentLeader() && runnerUp == null) {
            return Optional.empty();
        }

        // Winner only needs to beat the next best user by one bid step, capped by winner max.
        long amount = runnerUp == null
                ? minimum
                : Math.min(winner.limit(), runnerUp.limit() + bidStep);
        amount = Math.max(amount, minimum);
        if (amount > winner.limit()) {
            return Optional.empty();
        }
        return Optional.of(new Decision(winner.bidder(), amount));
    }
}
