package com.shoestore.service;

import com.shoestore.model.Customer;
import com.shoestore.model.Promotion;
import com.shoestore.service.DiscountService.CartLine;
import com.shoestore.service.DiscountService.DiscountBreakdown;
import com.shoestore.service.DiscountService.PromotionResult;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LoyaltyAndDiscountServiceTest {

    @Test
    void loyaltyTierThresholdsAndBoundaries() {
        assertEquals(LoyaltyTier.DONG, LoyaltyTier.fromTotalSpent(-100L));
        assertEquals(LoyaltyTier.DONG, LoyaltyTier.fromTotalSpent(0L));
        assertEquals(LoyaltyTier.DONG, LoyaltyTier.fromTotalSpent(4_999_999L));
        assertEquals(1L, LoyaltyTier.DONG.amountToNext(4_999_999L));
        assertEquals(LoyaltyTier.BAC, LoyaltyTier.DONG.next());

        assertEquals(LoyaltyTier.BAC, LoyaltyTier.fromTotalSpent(5_000_000L));
        assertEquals(3, LoyaltyTier.BAC.getDiscountPercent());
        assertEquals(LoyaltyTier.BAC, LoyaltyTier.fromTotalSpent(14_999_999L));
        assertEquals(10_000_000L, LoyaltyTier.BAC.amountToNext(5_000_000L));
        assertEquals(LoyaltyTier.VANG, LoyaltyTier.BAC.next());

        assertEquals(LoyaltyTier.VANG, LoyaltyTier.fromTotalSpent(15_000_000L));
        assertEquals(5, LoyaltyTier.VANG.getDiscountPercent());
        assertEquals(LoyaltyTier.VANG, LoyaltyTier.fromTotalSpent(80_000_000L));
        assertNull(LoyaltyTier.VANG.next());
        assertEquals(0L, LoyaltyTier.VANG.amountToNext(15_000_000L));
    }

    @Test
    void buyXGetYAppliesFloorFormulaAcrossQuantities() {
        // Buy 2 get 1: group size = 3 -> floor(qty / 3) * 1
        assertEquals(0L, DiscountService.buyXGetYFreeUnits(1, 2, 1));
        assertEquals(0L, DiscountService.buyXGetYFreeUnits(2, 2, 1));
        assertEquals(1L, DiscountService.buyXGetYFreeUnits(3, 2, 1));
        assertEquals(1L, DiscountService.buyXGetYFreeUnits(4, 2, 1));
        assertEquals(1L, DiscountService.buyXGetYFreeUnits(5, 2, 1));
        assertEquals(2L, DiscountService.buyXGetYFreeUnits(6, 2, 1));
        assertEquals(2L, DiscountService.buyXGetYFreeUnits(7, 2, 1));

        // Buy 3 get 2: group size = 5 -> floor(qty / 5) * 2
        assertEquals(0L, DiscountService.buyXGetYFreeUnits(4, 3, 2));
        assertEquals(2L, DiscountService.buyXGetYFreeUnits(5, 3, 2));
        assertEquals(2L, DiscountService.buyXGetYFreeUnits(9, 3, 2));
        assertEquals(4L, DiscountService.buyXGetYFreeUnits(10, 3, 2));
    }

    @Test
    void promotionSelectionPicksBestSingleLinePromoAndBestInvoicePromoOnRemaining() {
        LocalDate d = LocalDate.of(2026, 12, 16);
        // Product 1: 4 units x 200,000 = 800,000.
        // Competing promos on product 1:
        // - 15% off = 120,000
        // - Buy 2 Get 1 on qty=4 -> floor(4/3)*1 = 1 free unit = 200,000 (WINNER)
        Promotion p1Pct = Promotion.productPercent("Giảm 15% SP1", 1, 15, d.minusDays(1), d.plusDays(1));
        p1Pct.setId(1);
        Promotion p1B2G1 = Promotion.buyXGetY("Mua 2 tặng 1 SP1", 1, 2, 1, d, d);
        p1B2G1.setId(2);
        // Expired 50% promo on product 1 must be ignored
        Promotion p1Expired = Promotion.productPercent("Hết hạn 50%", 1, 50, d.minusDays(10), d.minusDays(1));
        p1Expired.setId(3);
        // Product 2: 1 unit x 2,200,000 -> gross subtotal = 3,000,000.
        // Invoice promo 10% for min 3,000,000 -> applied to (3,000,000 - 200,000) = 2,800,000 -> 280,000
        Promotion inv10 = Promotion.invoicePercent("Giảm 10% HĐ từ 3tr", 10, 3_000_000L, d, d.plusDays(5));
        inv10.setId(4);
        // Higher invoice promo whose min 5,000,000 is NOT met
        Promotion inv25Unmet = Promotion.invoicePercent("Giảm 25% HĐ từ 5tr", 25, 5_000_000L, d, d.plusDays(5));
        inv25Unmet.setId(5);

        List<CartLine> cart = List.of(
                new CartLine(1, 4, 200_000L),
                new CartLine(2, 1, 2_200_000L)
        );
        PromotionResult res = DiscountService.promotionDiscount(
                cart, List.of(p1Pct, p1B2G1, p1Expired, inv10, inv25Unmet), d);

        assertEquals(1, res.lines().size());
        assertEquals(2, res.lines().get(0).promotionId());
        assertEquals(200_000L, res.lineTotal());
        assertEquals(280_000L, res.invoiceDiscount());
        assertEquals(480_000L, res.total());
    }

    @Test
    void discountOrderAppliesPromoThenTierThenManualThenPointsAndCapsAtZero() {
        // Worked example:
        // subtotal = 3,000,000
        // 1) promo = 300,000 -> remaining 2,700,000
        // 2) tier VANG (5%) = 135,000 -> remaining 2,565,000
        // 3) manual = 65,000 -> remaining 2,500,000
        // 4) points: request 1,200, avail 1,000 -> 1,000 pts = 100,000 -> payable = 2,400,000
        // pointsEarned = floor(2,400,000 / 10,000) = 240
        DiscountBreakdown b = DiscountService.calculate(
                3_000_000L, 300_000L, LoyaltyTier.VANG, 65_000L, 1_200, 1_000);
        assertEquals(3_000_000L, b.subtotal());
        assertEquals(300_000L, b.promoDiscount());
        assertEquals(135_000L, b.tierDiscount());
        assertEquals(65_000L, b.manualDiscount());
        assertEquals(1_000, b.pointsUsed());
        assertEquals(100_000L, b.pointsDiscount());
        assertEquals(600_000L, b.totalDiscount());
        assertEquals(2_400_000L, b.payable());
        assertEquals(240, b.pointsEarned());

        // Capping so payable is never negative even when manual + points exceed remaining
        DiscountBreakdown capped = DiscountService.calculate(
                500_000L, 200_000L, LoyaltyTier.BAC, 290_000L, 500, 500);
        // remaining after promo: 300,000; BAC 3% = 9,000 -> 291,000; manual 290,000 -> 1,000; points capped at 10 (1,000đ)
        assertEquals(9_000L, capped.tierDiscount());
        assertEquals(290_000L, capped.manualDiscount());
        assertEquals(10, capped.pointsUsed());
        assertEquals(1_000L, capped.pointsDiscount());
        assertEquals(0L, capped.payable());
        assertEquals(0, capped.pointsEarned());

        // Walk-in (customer == null): promotions + manual apply, but NO tier discount, NO points used, NO points earned
        Customer walkIn = null;
        DiscountBreakdown walkInQuote = DiscountService.quote(
                List.of(new CartLine(1, 1, 1_000_000L)), List.of(), LocalDate.now(), walkIn, 50_000L, 999);
        assertNull(walkInQuote.tier());
        assertEquals(0L, walkInQuote.tierDiscount());
        assertEquals(50_000L, walkInQuote.manualDiscount());
        assertEquals(0, walkInQuote.pointsUsed());
        assertEquals(950_000L, walkInQuote.payable());
        assertEquals(0, walkInQuote.pointsEarned());
    }
}
