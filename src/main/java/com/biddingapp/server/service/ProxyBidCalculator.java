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

        String leader = currentLeader == null ? "" : currentLeader.trim();
        long minimum = currentPrice + bidStep;
        List<Candidate> candidates = new ArrayList<>();
        for (Map.Entry<String, Long> entry : limits.entrySet()) {
            String bidder = entry.getKey();
            long effectiveLimit = Math.min(entry.getValue(), balances.getOrDefault(bidder, 0L));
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
