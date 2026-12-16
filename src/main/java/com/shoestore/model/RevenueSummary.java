package com.shoestore.model;

import java.util.List;

public class RevenueSummary {
    private int totalInvoices;
    private long totalRevenue;
    private long todayRevenue;
    private long monthRevenue;
    private List<RevenuePoint> dailyPoints;
    private List<RevenuePoint> monthlyPoints;

    public RevenueSummary() {
    }

    public RevenueSummary(int totalInvoices, long totalRevenue, long todayRevenue, long monthRevenue,
                          List<RevenuePoint> dailyPoints, List<RevenuePoint> monthlyPoints) {
        this.totalInvoices = totalInvoices;
        this.totalRevenue = totalRevenue;
        this.todayRevenue = todayRevenue;
        this.monthRevenue = monthRevenue;
        this.dailyPoints = dailyPoints;
        this.monthlyPoints = monthlyPoints;
    }

    public int getTotalInvoices() {
        return totalInvoices;
    }

    public void setTotalInvoices(int totalInvoices) {
        this.totalInvoices = totalInvoices;
    }

    public long getTotalRevenue() {
        return totalRevenue;
    }

    public void setTotalRevenue(long totalRevenue) {
        this.totalRevenue = totalRevenue;
    }

    public long getTodayRevenue() {
        return todayRevenue;
    }

    public void setTodayRevenue(long todayRevenue) {
        this.todayRevenue = todayRevenue;
    }

    public long getMonthRevenue() {
        return monthRevenue;
    }

    public void setMonthRevenue(long monthRevenue) {
        this.monthRevenue = monthRevenue;
    }

    public List<RevenuePoint> getDailyPoints() {
        return dailyPoints;
    }

    public void setDailyPoints(List<RevenuePoint> dailyPoints) {
        this.dailyPoints = dailyPoints;
    }

    public List<RevenuePoint> getMonthlyPoints() {
        return monthlyPoints;
    }

    public void setMonthlyPoints(List<RevenuePoint> monthlyPoints) {
        this.monthlyPoints = monthlyPoints;
    }
}
