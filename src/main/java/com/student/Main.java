package com.student;

import java.io.PrintStream;
import java.util.Scanner;

/**
 * Entry point.
 *
 * <ul>
 *   <li>{@code java -jar engineering-result-system.jar} prints a sample result report.</li>
 *   <li>{@code java -jar engineering-result-system.jar --interactive} asks for a student's
 *       details and marks, then prints their report.</li>
 * </ul>
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        boolean interactive = args.length > 0
                && ("--interactive".equals(args[0]) || "-i".equals(args[0]));
        if (interactive) {
            runInteractive(new Scanner(System.in), System.out);
        } else {
            System.out.print(GradeCalculator.generateReport(sampleStudent()));
        }
    }

    /** The sample student shown when the app runs without arguments (and in the Docker smoke test). */
    public static Student sampleStudent() {
        Student student = new Student("Aviksha", "4VV24CI022");
        student.addSubject("Mathematics", 92, 4);
        student.addSubject("DevOps", 85, 3);
        student.addSubject("Machine Learning", 78, 4);
        student.addSubject("Computer Networks", 68, 3);
        student.addSubject("Cloud Computing", 82, 3);
        return student;
    }

    static void runInteractive(Scanner in, PrintStream out) {
        out.println("=== Student Registration ===");
        String name = readNonBlank(in, out, "Student name : ");
        String usn = readUsn(in, out);
        Student student = new Student(name, usn);

        int count = readInt(in, out, "Number of subjects (1-10): ", 1, 10);
        for (int i = 1; i <= count; i++) {
            out.println();
            out.println("Subject " + i);
            String subjectName = readNonBlank(in, out, "  Name    : ");
            int marks = readInt(in, out, "  Marks (" + GradeCalculator.MIN_MARKS + "-"
                    + GradeCalculator.MAX_MARKS + ") : ", GradeCalculator.MIN_MARKS, GradeCalculator.MAX_MARKS);
            int credits = readInt(in, out, "  Credits (" + Subject.MIN_CREDITS + "-"
                    + Subject.MAX_CREDITS + ") : ", Subject.MIN_CREDITS, Subject.MAX_CREDITS);
            student.addSubject(subjectName, marks, credits);
        }
        out.println();
        out.print(GradeCalculator.generateReport(student));
    }

    private static String readLine(Scanner in, PrintStream out, String prompt) {
        out.print(prompt);
        out.flush();
        if (!in.hasNextLine()) {
            throw new IllegalStateException("Input ended before all details were entered");
        }
        return in.nextLine().trim();
    }

    private static String readNonBlank(Scanner in, PrintStream out, String prompt) {
        while (true) {
            String value = readLine(in, out, prompt);
            if (!value.isEmpty()) {
                return value;
            }
            out.println("  Value cannot be empty, try again.");
        }
    }

    private static String readUsn(Scanner in, PrintStream out) {
        while (true) {
            String usn = readLine(in, out, "USN          : ");
            if (Student.isValidUsn(usn)) {
                return usn;
            }
            out.println("  Invalid USN (expected a format like 4VV24CI022), try again.");
        }
    }

    private static int readInt(Scanner in, PrintStream out, String prompt, int min, int max) {
        while (true) {
            String value = readLine(in, out, prompt);
            try {
                int number = Integer.parseInt(value);
                if (number >= min && number <= max) {
                    return number;
                }
            } catch (NumberFormatException ignored) {
                // fall through to the error message
            }
            out.println("  Invalid value: enter a whole number from " + min + " to " + max + ".");
        }
    }
}
