package com.shoestore.service;

import com.shoestore.dao.AnalyticsDao;
import com.shoestore.dao.ProductDao;
import com.shoestore.model.Product;
import com.shoestore.util.PermissionGuard;
import com.shoestore.util.SessionManager;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Restock suggestion from average sales speed.
 * <ul>
 *     <li>v = sold quantity in the last N days / N (đôi/ngày)</li>
 *     <li>days of cover = stock / v (∞ when v = 0)</li>
 *     <li>qty = ceil(v × H) + reorder_level − stock, where H = horizon days to cover</li>
 *     <li>if stock ≤ reorder_level the suggestion is at least 2 × reorder_level − stock</li>
 * </ul>
 * Only products with qty &gt; 0 that are not "Ngừng kinh doanh" are returned, sorted by days of cover ascending,
 * then suggested quantity descending.
 */
public final class RestockService {
    public static final int DEFAULT_DAYS = 30;
    public static final int DEFAULT_HORIZON = 14;
    private static final String DISCONTINUED = "Ngừng kinh doanh";

    private RestockService() {
    }

    public record RestockSuggestion(Product product, int soldQty, double avgDailySales, double daysOfCover,
                                    int suggestedQty, String reason) {
    }

    public static List<RestockSuggestion> suggest(List<Product> products, Map<Integer, Integer> soldQty,
                                                  int days, int horizonDays) {
        if (days <= 0 || horizonDays <= 0) {
            throw new IllegalArgumentException("Số ngày thống kê và số ngày dự trữ phải lớn hơn 0.");
        }
        List<RestockSuggestion> result = new ArrayList<>();
        if (products == null) {
            return result;
        }
        for (Product product : products) {
            if (product == null || (product.getStatus() != null && DISCONTINUED.equalsIgnoreCase(product.getStatus().trim()))) {
                continue;
            }
            int sold = soldQty == null ? 0 : Math.max(0, soldQty.getOrDefault(product.getId(), 0));
            int stock = Math.max(0, product.getStockQuantity());
            int reorder = Math.max(0, product.getReorderLevel());
            double velocity = (double) sold / days;
            double cover = velocity > 0 ? stock / velocity : Double.POSITIVE_INFINITY;
            long byVelocity = (long) Math.ceil(velocity * horizonDays - 1e-9) + reorder - stock;
            boolean belowThreshold = stock <= reorder;
            long byThreshold = belowThreshold ? 2L * reorder - stock : 0L;
            long qty = Math.max(byVelocity, byThreshold);
            if (qty <= 0) {
                continue;
            }
            String reason;
            if (belowThreshold && byThreshold >= byVelocity) {
                reason = "Tồn " + stock + " ≤ mức đặt lại " + reorder;
            } else {
                reason = String.format("Bán %.2f đôi/ngày, chỉ đủ %s ngày (cần %d ngày)",
                        velocity, Double.isInfinite(cover) ? "∞" : String.format("%.1f", cover), horizonDays);
            }
            result.add(new RestockSuggestion(product, sold, velocity, cover, (int) Math.min(Integer.MAX_VALUE, qty), reason));
        }
        result.sort(Comparator.comparingDouble(RestockSuggestion::daysOfCover)
                .thenComparing(Comparator.comparingInt(RestockSuggestion::suggestedQty).reversed())
                .thenComparingInt(s -> s.product().getId()));
        return result;
    }

    /** Suggestions from the database (sales of the last {@code days} days up to today). ADMIN only. */
    public static List<RestockSuggestion> suggestFromDatabase(int days, int horizonDays) {
        if (SessionManager.isLoggedIn()) {
            PermissionGuard.requireAdmin("Xem gợi ý nhập hàng");
        }
        Map<Integer, Integer> sold = AnalyticsDao.soldQuantities(days, LocalDate.now());
        return suggest(ProductDao.findAll(), sold, days, horizonDays);
    }

    public static List<RestockSuggestion> suggestFromDatabase() {
        return suggestFromDatabase(DEFAULT_DAYS, DEFAULT_HORIZON);
    }
}
