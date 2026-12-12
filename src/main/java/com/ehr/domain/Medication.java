package com.ehr.domain;

public record Medication(
        String name,
        String activeIngredient,
        double maxDailyDoseMg
) {
    public Medication {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Името на лекарството не може да бъде празно");
        }
        if (activeIngredient == null || activeIngredient.isBlank()) {
            throw new IllegalArgumentException("Активната съставка не може да бъде празна");
        }
        if (maxDailyDoseMg <= 0) {
            throw new IllegalArgumentException("Максималната дневна доза трябва да бъде положително число");
        }

        name = name.trim();
        activeIngredient = activeIngredient.trim();
    }

    public boolean hasActiveIngredient(String ingredient) {
        if (ingredient == null || ingredient.isBlank()) {
            return false;
        }
        return this.activeIngredient.equalsIgnoreCase(ingredient.trim());
    }
}

