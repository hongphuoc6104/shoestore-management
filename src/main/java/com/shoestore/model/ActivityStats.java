package com.shoestore.model;

public class ActivityStats {
    private int totalActions;
    private int todayActions;
    private int loginEvents;
    private int businessTransactions;

    public ActivityStats() {
    }

    public ActivityStats(int totalActions, int todayActions, int loginEvents, int businessTransactions) {
        this.totalActions = totalActions;
        this.todayActions = todayActions;
        this.loginEvents = loginEvents;
        this.businessTransactions = businessTransactions;
    }

    public int getTotalActions() {
        return totalActions;
    }

    public void setTotalActions(int totalActions) {
        this.totalActions = totalActions;
    }

    public int getTodayActions() {
        return todayActions;
    }

    public void setTodayActions(int todayActions) {
        this.todayActions = todayActions;
    }

    public int getLoginEvents() {
        return loginEvents;
    }

    public void setLoginEvents(int loginEvents) {
        this.loginEvents = loginEvents;
    }

    public int getBusinessTransactions() {
        return businessTransactions;
    }

    public void setBusinessTransactions(int businessTransactions) {
        this.businessTransactions = businessTransactions;
    }
}
