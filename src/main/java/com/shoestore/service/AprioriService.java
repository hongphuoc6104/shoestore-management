package com.shoestore.service;

import com.shoestore.dao.AnalyticsDao;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Level-2 Apriori (Agrawal &amp; Srikant, 1994) for cross-selling: frequent 1-itemsets → candidate pairs built only
 * from frequent items (Apriori property) → frequent pairs → rules A → B.
 * <ul>
 *     <li>support(A→B) = count(A∪B) / N</li>
 *     <li>confidence(A→B) = count(A∪B) / count(A)</li>
 *     <li>lift(A→B) = confidence / (count(B) / N)</li>
 * </ul>
 */
public final class AprioriService {
    public static final int DEFAULT_DAYS = 90;
    public static final double DEFAULT_MIN_SUPPORT = 0.05;
    public static final double DEFAULT_MIN_CONFIDENCE = 0.30;

    /** Rule order: lift desc, confidence desc, support desc, then ids asc (deterministic). */
    public static final Comparator<AssociationRule> RULE_ORDER = Comparator
            .comparingDouble(AssociationRule::lift).reversed()
            .thenComparing(Comparator.comparingDouble(AssociationRule::confidence).reversed())
            .thenComparing(Comparator.comparingDouble(AssociationRule::support).reversed())
            .thenComparingInt(AssociationRule::antecedent)
            .thenComparingInt(AssociationRule::consequent);

    private AprioriService() {
    }

    /** Rule "customers who buy {@code antecedent} also buy {@code consequent}"; count = invoices containing both. */
    public record AssociationRule(int antecedent, int consequent, int count, double support, double confidence,
                                  double lift) {
    }

    /**
     * Mines rules between single products.
     *
     * @param transactions  one set of product ids per invoice
     * @param minSupport    0..1, applied to items and pairs
     * @param minConfidence 0..1
     * @return rules sorted by {@link #RULE_ORDER}
     */
    public static List<AssociationRule> mine(List<Set<Integer>> transactions, double minSupport, double minConfidence) {
        if (minSupport < 0 || minSupport > 1 || minConfidence < 0 || minConfidence > 1) {
            throw new IllegalArgumentException("Ngưỡng support/confidence phải nằm trong khoảng 0..1.");
        }
        List<AssociationRule> rules = new ArrayList<>();
        if (transactions == null || transactions.isEmpty()) {
            return rules;
        }
        int n = transactions.size();
        double minCount = minSupport * n - 1e-9;

        // Pass 1: frequent single items.
        Map<Integer, Integer> itemCounts = new HashMap<>();
        for (Set<Integer> tx : transactions) {
            if (tx == null) {
                continue;
            }
            for (Integer item : tx) {
                if (item != null) {
                    itemCounts.merge(item, 1, Integer::sum);
                }
            }
        }
        Set<Integer> frequentItems = new TreeSet<>();
        for (Map.Entry<Integer, Integer> e : itemCounts.entrySet()) {
            if (e.getValue() >= minCount && e.getValue() > 0) {
                frequentItems.add(e.getKey());
            }
        }

        // Pass 2: count pairs of frequent items only.
        Map<Long, Integer> pairCounts = new HashMap<>();
        for (Set<Integer> tx : transactions) {
            if (tx == null || tx.size() < 2) {
                continue;
            }
            List<Integer> items = new ArrayList<>();
            for (Integer item : new TreeSet<>(tx)) {
                if (frequentItems.contains(item)) {
                    items.add(item);
                }
            }
            for (int i = 0; i < items.size(); i++) {
                for (int j = i + 1; j < items.size(); j++) {
                    pairCounts.merge(pairKey(items.get(i), items.get(j)), 1, Integer::sum);
                }
            }
        }

        for (Map.Entry<Long, Integer> e : pairCounts.entrySet()) {
            int count = e.getValue();
            if (count < minCount) {
                continue;
            }
            int a = (int) (e.getKey() >> 32);
            int b = (int) (long) e.getKey();
            double support = (double) count / n;
            addRuleIfConfident(rules, a, b, count, support, itemCounts, n, minConfidence);
            addRuleIfConfident(rules, b, a, count, support, itemCounts, n, minConfidence);
        }
        rules.sort(RULE_ORDER);
        return rules;
    }

    private static void addRuleIfConfident(List<AssociationRule> rules, int from, int to, int count, double support,
                                           Map<Integer, Integer> itemCounts, int n, double minConfidence) {
        double confidence = (double) count / itemCounts.get(from);
        if (confidence + 1e-12 < minConfidence) {
            return;
        }
        double consequentSupport = (double) itemCounts.get(to) / n;
        double lift = confidence / consequentSupport;
        rules.add(new AssociationRule(from, to, count, support, confidence, lift));
    }

    private static long pairKey(int a, int b) {
        return ((long) a << 32) | (b & 0xFFFFFFFFL);
    }

    /**
     * Products to suggest for the current cart: consequents of rules whose antecedent is in the cart, in rule order
     * (best lift first), skipping products already in the cart or in {@code excludeIds} (e.g. out of stock).
     */
    public static List<Integer> suggestForCart(List<AssociationRule> rules, Collection<Integer> cartIds,
                                               Collection<Integer> excludeIds, int max) {
        List<Integer> result = new ArrayList<>();
        if (rules == null || cartIds == null || cartIds.isEmpty() || max <= 0) {
            return result;
        }
        Set<Integer> cart = new HashSet<>(cartIds);
        Set<Integer> excluded = excludeIds == null ? Set.of() : new HashSet<>(excludeIds);
        List<AssociationRule> ordered = new ArrayList<>(rules);
        ordered.sort(RULE_ORDER);
        Set<Integer> picked = new LinkedHashSet<>();
        for (AssociationRule rule : ordered) {
            if (picked.size() >= max) {
                break;
            }
            int target = rule.consequent();
            if (cart.contains(rule.antecedent()) && !cart.contains(target) && !excluded.contains(target)) {
                picked.add(target);
            }
        }
        result.addAll(picked);
        return result;
    }

    /** Mines rules from invoices of the last {@code days} days (today inclusive). STAFF or ADMIN (used at POS). */
    public static List<AssociationRule> rulesFromDatabase(int days, double minSupport, double minConfidence) {
        if (days <= 0) {
            throw new IllegalArgumentException("Số ngày phân tích phải lớn hơn 0.");
        }
        LocalDate today = LocalDate.now();
        return mine(AnalyticsDao.transactionsForPos(today.minusDays(days - 1L), today), minSupport, minConfidence);
    }

    /** {@link #rulesFromDatabase(int, double, double)} with the default 90 days / 5% / 30%. */
    public static List<AssociationRule> rulesFromDatabase() {
        return rulesFromDatabase(DEFAULT_DAYS, DEFAULT_MIN_SUPPORT, DEFAULT_MIN_CONFIDENCE);
    }
}
