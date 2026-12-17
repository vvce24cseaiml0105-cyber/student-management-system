package com.student;

/**
 * One engineering subject with the marks a student scored and its credit weight.
 */
public class Subject {

    public static final int MIN_CREDITS = 1;
    public static final int MAX_CREDITS = 5;

    private final String name;
    private final int marks;
    private final int credits;

    public Subject(String name, int marks, int credits) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Subject name is required");
        }
        GradeCalculator.validateMarks(marks);
        if (credits < MIN_CREDITS || credits > MAX_CREDITS) {
            throw new IllegalArgumentException(
                    "Credits must be between " + MIN_CREDITS + " and " + MAX_CREDITS + ": " + credits);
        }
        this.name = name.trim();
        this.marks = marks;
        this.credits = credits;
    }

    public String getName() {
        return name;
    }

    public int getMarks() {
        return marks;
    }

    public int getCredits() {
        return credits;
    }

    public String getGrade() {
        return GradeCalculator.getGrade(marks);
    }

    public int getGradePoints() {
        return GradeCalculator.getGradePoints(marks);
    }
}
