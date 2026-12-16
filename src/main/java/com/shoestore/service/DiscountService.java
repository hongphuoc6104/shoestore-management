package com.shoestore.service;

import com.shoestore.model.Customer;
import com.shoestore.model.Promotion;
import com.shoestore.model.PromotionType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure discount calculation (no database access).
 * <p>Fixed order: promotions → membership tier (% of remaining) → manual discount → loyalty points.
 * Every step is capped by the remaining amount so the payable amount is never negative. All amounts are
 * VND and rounded down (floor).</p>
 */
public final class DiscountService {
    /** Redemption value of one loyalty point (1 điểm = 100 đ). */
    public static final long POINT_VALUE_VND = 100L;
    /** Spending needed to earn one point: points earned = floor(payable / 10,000). */
    public static final long VND_PER_POINT = 10_000L;

    private DiscountService() {
    }

    /** One cart line as seen by the discount engine. */
    public record CartLine(int productId, int quantity, long unitPrice) {
        public CartLine {
            if (quantity <= 0) {
                throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");
            }
            if (unitPrice < 0) {
                throw new IllegalArgumentException("Đơn giá không được âm.");
            }
        }

        public long subtotal() {
            return Math.multiplyExact(unitPrice, (long) quantity);
        }
    }

    /** Discount granted on one product by one promotion. */
    public record LineDiscount(int productId, int promotionId, String description, long amount) {
    }

    /** Result of applying promotions to a cart. */
    public record PromotionResult(List<LineDiscount> lines, long lineTotal, Promotion invoicePromotion,
                                  long invoiceDiscount, String note) {
        public long total() {
            return lineTotal + invoiceDiscount;
        }
    }

    /** Full breakdown of an invoice. payable = subtotal - totalDiscount(). */
    public record DiscountBreakdown(long subtotal, long promoDiscount, LoyaltyTier tier, long tierDiscount,
                                    long manualDiscount, int pointsUsed, long pointsDiscount, long payable,
                                    int pointsEarned, String promotionNote) {
        public long totalDiscount() {
            return promoDiscount + tierDiscount + manualDiscount + pointsDiscount;
        }
    }

    /**
     * Applies the promotions active on {@code date}. Each product gets at most ONE line promotion (the largest of
     * PRODUCT_PERCENT / BUY_X_GET_Y); then at most ONE INVOICE_PERCENT (the largest) is applied to
     * (subtotal - line discounts) when the gross subtotal reaches its minimum.
     */
    public static PromotionResult promotionDiscount(List<CartLine> cartLines, List<Promotion> promotions, LocalDate date) {
        if (cartLines == null || cartLines.isEmpty()) {
            return new PromotionResult(List.of(), 0L, null, 0L, "");
        }
        List<Promotion> active = new ArrayList<>();
        if (promotions != null) {
            for (Promotion promotion : promotions) {
                if (promotion != null && promotion.getType() != null && promotion.isActiveOn(date)) {
                    active.add(promotion);
                }
            }
        }

        // Aggregate quantity/subtotal per product so "buy X get Y" counts all units of the product.
        Map<Integer, long[]> perProduct = new LinkedHashMap<>(); // {qty, subtotal, minUnitPrice}
        long subtotal = 0L;
        for (CartLine line : cartLines) {
            long lineSubtotal = line.subtotal();
            subtotal = Math.addExact(subtotal, lineSubtotal);
            long[] agg = perProduct.computeIfAbsent(line.productId(), k -> new long[]{0L, 0L, Long.MAX_VALUE});
            agg[0] += line.quantity();
            agg[1] = Math.addExact(agg[1], lineSubtotal);
            agg[2] = Math.min(agg[2], line.unitPrice());
        }

        List<LineDiscount> lineDiscounts = new ArrayList<>();
        long lineTotal = 0L;
        for (Map.Entry<Integer, long[]> entry : perProduct.entrySet()) {
            int productId = entry.getKey();
            long qty = entry.getValue()[0];
            long productSubtotal = entry.getValue()[1];
            long unitPrice = entry.getValue()[2];
            Promotion best = null;
            long bestAmount = 0L;
            for (Promotion promotion : active) {
                if (promotion.getProductId() == null || promotion.getProductId() != productId) {
                    continue;
                }
                long amount = switch (promotion.getType()) {
                    case PRODUCT_PERCENT -> productSubtotal * clampPercent(promotion.getPercent()) / 100L;
                    case BUY_X_GET_Y -> buyXGetYFreeUnits(qty, promotion.getBuyQty(), promotion.getFreeQty()) * unitPrice;
                    case INVOICE_PERCENT -> 0L;
                };
                amount = Math.min(amount, productSubtotal);
                if (amount > bestAmount || (amount == bestAmount && amount > 0 && best != null && promotion.getId() < best.getId())) {
                    best = promotion;
                    bestAmount = amount;
                }
            }
            if (best != null && bestAmount > 0) {
                lineDiscounts.add(new LineDiscount(productId, best.getId(), best.getName() + " (" + best.describeRule() + ")", bestAmount));
                lineTotal += bestAmount;
            }
        }

        long base = subtotal - lineTotal;
        Promotion bestInvoice = null;
        long invoiceDiscount = 0L;
        for (Promotion promotion : active) {
            if (promotion.getType() != PromotionType.INVOICE_PERCENT || subtotal < promotion.getMinInvoiceTotal()) {
                continue;
            }
            long amount = base * clampPercent(promotion.getPercent()) / 100L;
            if (amount > invoiceDiscount || (amount == invoiceDiscount && amount > 0 && bestInvoice != null && promotion.getId() < bestInvoice.getId())) {
                bestInvoice = promotion;
                invoiceDiscount = amount;
            }
        }

        List<String> notes = new ArrayList<>();
        for (LineDiscount discount : lineDiscounts) {
            notes.add(discount.description());
        }
        if (bestInvoice != null && invoiceDiscount > 0) {
            notes.add(bestInvoice.getName() + " (" + bestInvoice.describeRule() + ")");
        } else {
            bestInvoice = null;
        }
        return new PromotionResult(Collections.unmodifiableList(lineDiscounts), lineTotal, bestInvoice,
                invoiceDiscount, String.join("; ", notes));
    }

    /** Free units for "buy X get Y": floor(qty / (X + Y)) * Y; 0 when X or Y is not positive. */
    public static long buyXGetYFreeUnits(long quantity, int buyQty, int freeQty) {
        if (buyQty <= 0 || freeQty <= 0 || quantity <= 0) {
            return 0L;
        }
        return (quantity / (buyQty + freeQty)) * freeQty;
    }

    /**
     * Applies tier, manual discount and points on top of a known promotion discount.
     *
     * @param tierOrNull      membership tier, or null for a walk-in sale (no tier discount, no points used/earned)
     * @param pointsRequested points the customer wants to redeem (capped by available points and remaining amount)
     */
    public static DiscountBreakdown calculate(long subtotal, long promoDiscount, LoyaltyTier tierOrNull,
                                              long manualDiscount, int pointsRequested, int pointsAvailable) {
        if (subtotal < 0) {
            throw new IllegalArgumentException("Tổng tiền hàng không được âm.");
        }
        if (promoDiscount < 0 || manualDiscount < 0) {
            throw new IllegalArgumentException("Số tiền giảm không được âm.");
        }
        if (pointsRequested < 0) {
            throw new IllegalArgumentException("Số điểm đổi không được âm.");
        }
        long remaining = subtotal;

        long promo = Math.min(promoDiscount, remaining);
        remaining -= promo;

        long tierDiscount = 0L;
        if (tierOrNull != null) {
            tierDiscount = remaining * tierOrNull.getDiscountPercent() / 100L;
            remaining -= tierDiscount;
        }

        long manual = Math.min(manualDiscount, remaining);
        remaining -= manual;

        int pointsUsed = 0;
        long pointsDiscount = 0L;
        if (tierOrNull != null) {
            long maxByAmount = remaining / POINT_VALUE_VND;
            pointsUsed = (int) Math.max(0L, Math.min(Math.min(pointsRequested, Math.max(0, pointsAvailable)), maxByAmount));
            pointsDiscount = pointsUsed * POINT_VALUE_VND;
            remaining -= pointsDiscount;
        }

        int pointsEarned = tierOrNull == null ? 0 : (int) Math.min(Integer.MAX_VALUE, remaining / VND_PER_POINT);
        return new DiscountBreakdown(subtotal, promo, tierOrNull, tierDiscount, manual, pointsUsed, pointsDiscount,
                remaining, pointsEarned, "");
    }

    /**
     * Full quote for a cart: promotions active on {@code date}, tier/points of {@code customerOrNull}
     * (null = walk-in), manual discount, requested points.
     */
    public static DiscountBreakdown quote(List<CartLine> cartLines, List<Promotion> promotions, LocalDate date,
                                          Customer customerOrNull, long manualDiscount, int pointsRequested) {
        long subtotal = 0L;
        if (cartLines != null) {
            for (CartLine line : cartLines) {
                subtotal = Math.addExact(subtotal, line.subtotal());
            }
        }
        PromotionResult promo = promotionDiscount(cartLines, promotions, date);
        LoyaltyTier tier = customerOrNull == null ? null : customerOrNull.getTier();
        int available = customerOrNull == null ? 0 : customerOrNull.getLoyaltyPoints();
        DiscountBreakdown b = calculate(subtotal, promo.total(), tier, manualDiscount, pointsRequested, available);
        return new DiscountBreakdown(b.subtotal(), b.promoDiscount(), b.tier(), b.tierDiscount(), b.manualDiscount(),
                b.pointsUsed(), b.pointsDiscount(), b.payable(), b.pointsEarned(), promo.note());
    }

    private static int clampPercent(int percent) {
        return Math.max(0, Math.min(100, percent));
    }
}
