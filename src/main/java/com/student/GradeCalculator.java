package com.student;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

/**
 * Grading logic for the Engineering Student Result System.
 *
 * <pre>
 * Marks    Grade  Points  Performance
 * 90-100   O      10      Outstanding
 * 80-89    A+     9       Excellent
 * 70-79    A      8       Very Good
 * 60-69    B+     7       Good
 * 55-59    B      6       Above Average
 * 50-54    C      5       Average
 * 40-49    P      4       Pass
 * 0-39     F      0       Fail
 * </pre>
 */
public final class GradeCalculator {

    public static final int MIN_MARKS = 0;
    public static final int MAX_MARKS = 100;
    public static final int PASS_MARKS = 40;

    /** Minimum width of the Subject column in the report. */
    private static final int MIN_SUBJECT_COLUMN = 18;
    /** Combined width of the Marks (6), Grade (8) and Credits (10) columns. */
    private static final int NUMBER_COLUMNS_WIDTH = 24;

    private GradeCalculator() {
    }

    /** Rejects marks outside 0-100. */
    public static void validateMarks(int marks) {
        if (marks < MIN_MARKS || marks > MAX_MARKS) {
            throw new IllegalArgumentException(
                    "Marks must be between " + MIN_MARKS + " and " + MAX_MARKS + ": " + marks);
        }
    }

    public static String getGrade(int marks) {
        validateMarks(marks);
        if (marks >= 90) {
            return "O";
        }
        if (marks >= 80) {
            return "A+";
        }
        if (marks >= 70) {
            return "A";
        }
        if (marks >= 60) {
            return "B+";
        }
        if (marks >= 55) {
            return "B";
        }
        if (marks >= 50) {
            return "C";
        }
        if (marks >= PASS_MARKS) {
            return "P";
        }
        return "F";
    }

    public static int getGradePoints(int marks) {
        switch (getGrade(marks)) {
            case "O":
                return 10;
            case "A+":
                return 9;
            case "A":
                return 8;
            case "B+":
                return 7;
            case "B":
                return 6;
            case "C":
                return 5;
            case "P":
                return 4;
            default:
                return 0;
        }
    }

    public static String getPerformance(int marks) {
        switch (getGrade(marks)) {
            case "O":
                return "Outstanding";
            case "A+":
                return "Excellent";
            case "A":
                return "Very Good";
            case "B+":
                return "Good";
            case "B":
                return "Above Average";
            case "C":
                return "Average";
            case "P":
                return "Pass";
            default:
                return "Fail";
        }
    }

    public static int calculateTotal(List<Subject> subjects) {
        requireSubjects(subjects);
        int total = 0;
        for (Subject subject : subjects) {
            total += subject.getMarks();
        }
        return total;
    }

    public static int calculateMaxTotal(List<Subject> subjects) {
        requireSubjects(subjects);
        return subjects.size() * MAX_MARKS;
    }

    /** Percentage of total marks scored, rounded to 2 decimal places. */
    public static double calculatePercentage(int totalMarks, int maxMarks) {
        if (maxMarks <= 0) {
            throw new IllegalArgumentException("Maximum marks must be positive: " + maxMarks);
        }
        if (totalMarks < 0 || totalMarks > maxMarks) {
            throw new IllegalArgumentException(
                    "Total marks must be between 0 and " + maxMarks + ": " + totalMarks);
        }
        return round2(totalMarks * 100.0 / maxMarks);
    }

    public static double calculatePercentage(List<Subject> subjects) {
        return calculatePercentage(calculateTotal(subjects), calculateMaxTotal(subjects));
    }

    /** SGPA = sum(grade points x credits) / sum(credits), rounded to 2 decimal places. */
    public static double calculateSgpa(List<Subject> subjects) {
        requireSubjects(subjects);
        int weightedPoints = 0;
        int totalCredits = 0;
        for (Subject subject : subjects) {
            weightedPoints += subject.getGradePoints() * subject.getCredits();
            totalCredits += subject.getCredits();
        }
        return round2((double) weightedPoints / totalCredits);
    }

    /** A student passes only if every subject is at or above the pass mark. */
    public static boolean isPass(List<Subject> subjects) {
        requireSubjects(subjects);
        for (Subject subject : subjects) {
            if (subject.getMarks() < PASS_MARKS) {
                return false;
            }
        }
        return true;
    }

    public static String getResultStatus(List<Subject> subjects) {
        return isPass(subjects) ? "PASS" : "FAIL";
    }

    /** Builds the printable result report for a student. */
    public static String generateReport(Student student) {
        List<Subject> subjects = student.getSubjects();
        requireSubjects(subjects);

        // The Subject column grows to fit the longest subject name, so columns stay aligned.
        int nameWidth = MIN_SUBJECT_COLUMN;
        for (Subject subject : subjects) {
            nameWidth = Math.max(nameWidth, subject.getName().length() + 1);
        }
        int lineWidth = nameWidth + NUMBER_COLUMNS_WIDTH;
        String headerFormat = "%-" + nameWidth + "s%6s%8s%10s%n";
        String rowFormat = "%-" + nameWidth + "s%6d%8s%10d%n";

        String doubleLine = "=".repeat(lineWidth);
        String singleLine = "-".repeat(lineWidth);
        StringBuilder report = new StringBuilder();

        report.append(doubleLine).append('\n');
        report.append(center("ENGINEERING STUDENT RESULT SYSTEM", lineWidth)).append('\n');
        report.append(doubleLine).append('\n');
        report.append('\n');
        report.append("Name : ").append(student.getName()).append('\n');
        report.append("USN  : ").append(student.getUsn()).append('\n');
        report.append('\n');
        report.append(String.format(Locale.ROOT, headerFormat, "Subject", "Marks", "Grade", "Credits"));
        report.append(singleLine).append('\n');
        for (Subject subject : subjects) {
            report.append(String.format(Locale.ROOT, rowFormat,
                    subject.getName(), subject.getMarks(), subject.getGrade(), subject.getCredits()));
        }
        report.append(singleLine).append('\n');
        report.append('\n');
        report.append(String.format(Locale.ROOT, "Total Marks : %d / %d%n",
                calculateTotal(subjects), calculateMaxTotal(subjects)));
        report.append(String.format(Locale.ROOT, "Percentage  : %.2f%%%n", calculatePercentage(subjects)));
        report.append(String.format(Locale.ROOT, "SGPA        : %.2f%n", calculateSgpa(subjects)));
        report.append("Result      : ").append(getResultStatus(subjects)).append('\n');
        report.append('\n');
        report.append(doubleLine).append('\n');
        return report.toString().replace("\r\n", "\n");
    }

    private static void requireSubjects(List<Subject> subjects) {
        if (subjects == null || subjects.isEmpty()) {
            throw new IllegalArgumentException("At least one subject is required");
        }
    }

    private static double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static String center(String text, int width) {
        int padding = Math.max(0, (width - text.length()) / 2);
        return " ".repeat(padding) + text;
    }
}
