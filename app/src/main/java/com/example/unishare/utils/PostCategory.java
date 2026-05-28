package com.example.unishare.utils;

/**
 * Structured post categories — every post must belong to exactly one.
 */
public final class PostCategory {
    public static final String ACADEMIC = "ACADEMIC";
    public static final String CAMPUS = "CAMPUS";

    private PostCategory() {}

    public static boolean isAcademic(String category) {
        return ACADEMIC.equalsIgnoreCase(category);
    }

    public static boolean isCampus(String category) {
        return category == null || category.isEmpty() || CAMPUS.equalsIgnoreCase(category);
    }

    public static String normalize(String category) {
        if (isAcademic(category)) {
            return ACADEMIC;
        }
        return CAMPUS;
    }
}
