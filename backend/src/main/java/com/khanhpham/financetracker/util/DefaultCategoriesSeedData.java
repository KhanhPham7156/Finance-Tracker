package com.khanhpham.financetracker.util;

import com.khanhpham.financetracker.model.enums.CategoryType;

import java.util.List;

public class DefaultCategoriesSeedData {

    public record SeedItem(
            String name,
            CategoryType type,
            String icon,
            String color,
            List<SeedItem> subcategories
    ) {
        public SeedItem(String name, CategoryType type, String icon, String color) {
            this(name, type, icon, color, List.of());
        }
    }

    private DefaultCategoriesSeedData() {
        // Utility class
    }

    public static List<SeedItem> getDefaultCategories() {
        return List.of(
                // ==================== EXPENSES ====================
                new SeedItem("Food & Dining", CategoryType.EXPENSE, "utensils", "#FF5722", List.of(
                        new SeedItem("Groceries", CategoryType.EXPENSE, "shopping-cart", "#FF7043"),
                        new SeedItem("Restaurants", CategoryType.EXPENSE, "utensils-alt", "#FF8A65"),
                        new SeedItem("Coffee & Beverages", CategoryType.EXPENSE, "coffee", "#FFA726")
                )),
                new SeedItem("Housing & Utilities", CategoryType.EXPENSE, "home", "#3F51B5", List.of(
                        new SeedItem("Rent & Mortgage", CategoryType.EXPENSE, "building", "#5C6BC0"),
                        new SeedItem("Electricity & Water", CategoryType.EXPENSE, "bolt", "#7986CB"),
                        new SeedItem("Maintenance & Furniture", CategoryType.EXPENSE, "tools", "#9FA8DA")
                )),
                new SeedItem("Transportation", CategoryType.EXPENSE, "car", "#2196F3", List.of(
                        new SeedItem("Fuel & Gas", CategoryType.EXPENSE, "gas-pump", "#42A5F5"),
                        new SeedItem("Public Transit", CategoryType.EXPENSE, "bus", "#64B5F6"),
                        new SeedItem("Vehicle Maintenance & Parking", CategoryType.EXPENSE, "wrench", "#90CAF9")
                )),
                new SeedItem("Shopping", CategoryType.EXPENSE, "shopping-bag", "#E91E63", List.of(
                        new SeedItem("Clothing & Fashion", CategoryType.EXPENSE, "tshirt", "#EC407A"),
                        new SeedItem("Electronics & Gadgets", CategoryType.EXPENSE, "laptop", "#F06292"),
                        new SeedItem("Personal Care & Goods", CategoryType.EXPENSE, "gift", "#F48FB1")
                )),
                new SeedItem("Entertainment & Leisure", CategoryType.EXPENSE, "film", "#9C27B0", List.of(
                        new SeedItem("Movies & Streaming", CategoryType.EXPENSE, "tv", "#AB47BC"),
                        new SeedItem("Travel & Vacation", CategoryType.EXPENSE, "plane", "#BA68C8"),
                        new SeedItem("Hobbies & Gaming", CategoryType.EXPENSE, "gamepad", "#CE93D8")
                )),
                new SeedItem("Health & Medical", CategoryType.EXPENSE, "heartbeat", "#009688", List.of(
                        new SeedItem("Doctor & Hospital", CategoryType.EXPENSE, "hospital", "#26A69A"),
                        new SeedItem("Pharmacy & Medications", CategoryType.EXPENSE, "pills", "#4DB6AC"),
                        new SeedItem("Fitness & Sports", CategoryType.EXPENSE, "dumbbell", "#80CBC4")
                )),
                new SeedItem("Education", CategoryType.EXPENSE, "graduation-cap", "#00BCD4", List.of(
                        new SeedItem("Tuition Fees", CategoryType.EXPENSE, "university", "#26C6DA"),
                        new SeedItem("Books & Courses", CategoryType.EXPENSE, "book", "#4DD0E1")
                )),
                new SeedItem("Bills & Financial Fees", CategoryType.EXPENSE, "file-invoice-dollar", "#607D8B", List.of(
                        new SeedItem("Insurance", CategoryType.EXPENSE, "shield-alt", "#78909C"),
                        new SeedItem("Bank Fees & Taxes", CategoryType.EXPENSE, "receipt", "#90A4AE")
                )),
                new SeedItem("Other Expense", CategoryType.EXPENSE, "ellipsis-h", "#9E9E9E"),

                // ==================== INCOMES ====================
                new SeedItem("Salary", CategoryType.INCOME, "money-bill-wave", "#4CAF50", List.of(
                        new SeedItem("Main Salary", CategoryType.INCOME, "briefcase", "#66BB6A"),
                        new SeedItem("Bonus & Commission", CategoryType.INCOME, "award", "#81C784")
                )),
                new SeedItem("Investments", CategoryType.INCOME, "chart-line", "#8BC34A", List.of(
                        new SeedItem("Dividends & Capital Gains", CategoryType.INCOME, "coins", "#9CCC65"),
                        new SeedItem("Savings Interest", CategoryType.INCOME, "piggy-bank", "#AED581")
                )),
                new SeedItem("Business & Freelance", CategoryType.INCOME, "store", "#CDDC39", List.of(
                        new SeedItem("Side Projects", CategoryType.INCOME, "laptop-code", "#D4E157"),
                        new SeedItem("Product Sales", CategoryType.INCOME, "tags", "#DCE775")
                )),
                new SeedItem("Gifts & Grants", CategoryType.INCOME, "gift", "#FFEB3B"),
                new SeedItem("Other Income", CategoryType.INCOME, "plus-circle", "#8D6E63")
        );
    }
}
