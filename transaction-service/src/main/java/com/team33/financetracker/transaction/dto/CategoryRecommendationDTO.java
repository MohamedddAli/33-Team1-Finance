package com.team33.financetracker.transaction.dto;

import java.io.Serializable;

public class CategoryRecommendationDTO implements Serializable {

    private String category;
    private String categoryType;
    private long score;
    private double averageAmount;

    public CategoryRecommendationDTO() {}

    public CategoryRecommendationDTO(String category, String categoryType, long score, double averageAmount) {
        this.category = category;
        this.categoryType = categoryType;
        this.score = score;
        this.averageAmount = averageAmount;
    }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getCategoryType() { return categoryType; }
    public void setCategoryType(String categoryType) { this.categoryType = categoryType; }

    public long getScore() { return score; }
    public void setScore(long score) { this.score = score; }

    public double getAverageAmount() { return averageAmount; }
    public void setAverageAmount(double averageAmount) { this.averageAmount = averageAmount; }
}
