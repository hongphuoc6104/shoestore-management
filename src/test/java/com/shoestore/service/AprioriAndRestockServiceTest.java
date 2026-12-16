package com.shoestore.service;

import com.shoestore.model.Product;
import com.shoestore.service.AprioriService.AssociationRule;
import com.shoestore.service.RestockService.RestockSuggestion;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AprioriAndRestockServiceTest {

    @Test
    void aprioriMinesExactHandComputedSupportConfidenceAndLiftOnTenTransactions() {
        // N = 10: counts: 1->7, 2->6, 3->5, 4->3, 5->2 (pruned at minSupport=0.30).
        // Pairs >= 3: {1,2}=5, {1,3}=3, {2,3}=3.
        List<Set<Integer>> tx = List.of(
                Set.of(1, 2, 3),
                Set.of(1, 2),
                Set.of(1, 2, 4),
                Set.of(1, 2),
                Set.of(1, 3),
                Set.of(2, 3),
                Set.of(1, 5),
                Set.of(3, 4),
                Set.of(4, 5),
                Set.of(1, 2, 3)
        );

        List<AssociationRule> rules = AprioriService.mine(tx, 0.30, 0.60);
        assertEquals(4, rules.size());

        // 1) 2 -> 1: count=5, sup=0.5, conf=5/6, lift=(5/6)/0.7 = 25/21
        AssociationRule r0 = rules.get(0);
        assertEquals(2, r0.antecedent());
        assertEquals(1, r0.consequent());
        assertEquals(5, r0.count());
        assertEquals(0.50, r0.support(), 1e-9);
        assertEquals(5.0 / 6.0, r0.confidence(), 1e-9);
        assertEquals(25.0 / 21.0, r0.lift(), 1e-9);

        // 2) 1 -> 2: count=5, sup=0.5, conf=5/7, lift=(5/7)/0.6 = 25/21
        AssociationRule r1 = rules.get(1);
        assertEquals(1, r1.antecedent());
        assertEquals(2, r1.consequent());
        assertEquals(5, r1.count());
        assertEquals(0.50, r1.support(), 1e-9);
        assertEquals(5.0 / 7.0, r1.confidence(), 1e-9);
        assertEquals(25.0 / 21.0, r1.lift(), 1e-9);

        // 3) 3 -> 2: count=3, sup=0.3, conf=3/5=0.6, lift=0.6/0.6 = 1.0
        AssociationRule r2 = rules.get(2);
        assertEquals(3, r2.antecedent());
        assertEquals(2, r2.consequent());
        assertEquals(3, r2.count());
        assertEquals(0.30, r2.support(), 1e-9);
        assertEquals(0.60, r2.confidence(), 1e-9);
        assertEquals(1.0, r2.lift(), 1e-9);

        // 4) 3 -> 1: count=3, sup=0.3, conf=3/5=0.6, lift=0.6/0.7 = 6/7
        AssociationRule r3 = rules.get(3);
        assertEquals(3, r3.antecedent());
        assertEquals(1, r3.consequent());
        assertEquals(3, r3.count());
        assertEquals(0.30, r3.support(), 1e-9);
        assertEquals(0.60, r3.confidence(), 1e-9);
        assertEquals(6.0 / 7.0, r3.lift(), 1e-9);
    }

    @Test
    void suggestForCartOrdersByLiftDeduplicatesAndExcludesCartAndOutOfStock() {
        List<AssociationRule> rules = List.of(
                new AssociationRule(1, 2, 5, 0.50, 0.70, 1.40),
                new AssociationRule(1, 3, 6, 0.60, 0.85, 2.10),
                new AssociationRule(4, 3, 4, 0.40, 0.80, 2.00),
                new AssociationRule(4, 5, 3, 0.30, 0.60, 1.80),
                new AssociationRule(1, 6, 3, 0.30, 0.50, 1.20)
        );

        // Cart has {1, 4}; item 5 is out of stock (excluded); item 3 matched twice -> deduplicated, highest lift first
        List<Integer> suggested = AprioriService.suggestForCart(rules, List.of(1, 4), Set.of(5), 2);
        assertEquals(List.of(3, 2), suggested);

        assertTrue(AprioriService.suggestForCart(rules, List.of(), Set.of(), 5).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> AprioriService.mine(List.of(), -0.1, 0.5));
        assertThrows(IllegalArgumentException.class, () -> AprioriService.mine(List.of(), 0.1, 1.5));
    }

    @Test
    void restockComputesVelocityDaysOfCoverThresholdFloorSkipsDiscontinuedAndSorts() {
        Product fastSeller = product(1, "SP001", 6, 5, "Đang kinh doanh");
        Product zeroSalesBelowReorder = product(2, "SP002", 2, 5, "Đang kinh doanh");
        Product zeroSalesAtReorder = product(3, "SP003", 5, 5, "Đang kinh doanh");
        Product healthyStock = product(4, "SP004", 40, 5, "Đang kinh doanh");
        Product discontinued = product(5, "SP005", 0, 5, "Ngừng kinh doanh");

        Map<Integer, Integer> soldIn30Days = Map.of(
                1, 60, // v = 2.0/day, cover = 6/2 = 3.0d, ceil(2*14)+5-6 = 27
                4, 15  // v = 0.5/day, ceil(7)+5-40 = -28 -> skipped
        );

        List<RestockSuggestion> list = RestockService.suggest(
                List.of(healthyStock, zeroSalesAtReorder, fastSeller, discontinued, zeroSalesBelowReorder),
                soldIn30Days, 30, 14
        );

        assertEquals(3, list.size());

        // 1st: lowest days of cover (3.0 days)
        assertEquals(1, list.get(0).product().getId());
        assertEquals(2.0, list.get(0).avgDailySales(), 1e-9);
        assertEquals(3.0, list.get(0).daysOfCover(), 1e-9);
        assertEquals(27, list.get(0).suggestedQty());

        // 2nd & 3rd: both have infinite days of cover -> sorted by suggestedQty desc (8 then 5)
        assertEquals(2, list.get(1).product().getId());
        assertTrue(Double.isInfinite(list.get(1).daysOfCover()));
        assertEquals(8, list.get(1).suggestedQty()); // 2*5 - 2 = 8

        assertEquals(3, list.get(2).product().getId());
        assertEquals(5, list.get(2).suggestedQty()); // 2*5 - 5 = 5
    }

    private static Product product(int id, String code, int stock, int reorder, String status) {
        Product p = new Product(id, code, "Shoe " + code, 1, "Sneaker", "Nike", 42, "Trắng", 500_000L, 900_000L, stock, status);
        p.setReorderLevel(reorder);
        return p;
    }
}
