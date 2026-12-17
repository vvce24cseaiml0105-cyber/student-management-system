package com.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class GradeCalculatorTest {

    /** Checks that the action is rejected, and for the expected reason. */
    private static void assertRejected(Executable action, String expectedMessage) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, action);
        assertTrue(error.getMessage().contains(expectedMessage),
                () -> "Expected a message containing \"" + expectedMessage + "\" but got: " + error.getMessage());
    }

    /** Returns the first report line starting with the prefix, failing the test if there is none. */
    private static String findLine(String[] lines, String prefix) {
        return Arrays.stream(lines)
                .filter(line -> line.startsWith(prefix))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Report has no line starting with \"" + prefix + "\""));
    }

    // ---------- Test cases from the project plan ----------

    @Test
    @DisplayName("Outstanding grade: 95 -> O")
    void outstandingGrade() {
        assertEquals("O", GradeCalculator.getGrade(95));
    }

    @Test
    @DisplayName("Excellent grade: 85 -> A+")
    void excellentGrade() {
        assertEquals("A+", GradeCalculator.getGrade(85));
    }

    @Test
    @DisplayName("Pass boundary: 40 -> P")
    void passBoundary() {
        assertEquals("P", GradeCalculator.getGrade(40));
    }

    @Test
    @DisplayName("Fail boundary: 39 -> F")
    void failBoundary() {
        assertEquals("F", GradeCalculator.getGrade(39));
    }

    @Test
    @DisplayName("Invalid marks: 105 is rejected")
    void invalidMarksRejected() {
        assertRejected(() -> GradeCalculator.getGrade(105), "Marks must be between 0 and 100: 105");
    }

    @Test
    @DisplayName("Negative marks: -5 is rejected")
    void negativeMarksRejected() {
        assertRejected(() -> GradeCalculator.getGrade(-5), "Marks must be between 0 and 100: -5");
    }

    @Test
    @DisplayName("Percentage calculation: 405 / 500 -> 81%")
    void percentageCalculation() {
        assertEquals(81.00, GradeCalculator.calculatePercentage(405, 500), 0.001);
    }

    @Test
    @DisplayName("SGPA calculation: weighted grade points -> 8.65")
    void sgpaCalculation() {
        assertEquals(8.65, GradeCalculator.calculateSgpa(Main.sampleStudent().getSubjects()), 0.001);
    }

    // ---------- Full grading scale ----------

    @ParameterizedTest(name = "{0} marks -> grade {1}, {2} points, {3}")
    @DisplayName("Every grade band and its boundaries")
    @CsvSource({
        "100, O,  10, Outstanding",
        "90,  O,  10, Outstanding",
        "89,  A+, 9,  Excellent",
        "80,  A+, 9,  Excellent",
        "79,  A,  8,  Very Good",
        "70,  A,  8,  Very Good",
        "69,  B+, 7,  Good",
        "60,  B+, 7,  Good",
        "59,  B,  6,  Above Average",
        "55,  B,  6,  Above Average",
        "54,  C,  5,  Average",
        "50,  C,  5,  Average",
        "49,  P,  4,  Pass",
        "40,  P,  4,  Pass",
        "39,  F,  0,  Fail",
        "0,   F,  0,  Fail"
    })
    void gradeBands(int marks, String grade, int points, String performance) {
        assertEquals(grade, GradeCalculator.getGrade(marks));
        assertEquals(points, GradeCalculator.getGradePoints(marks));
        assertEquals(performance, GradeCalculator.getPerformance(marks));
    }

    @ParameterizedTest(name = "{0} marks is rejected")
    @DisplayName("Marks outside 0-100 are rejected when adding a subject")
    @ValueSource(ints = {-1, 101, 105, -5})
    void subjectRejectsInvalidMarks(int marks) {
        assertRejected(() -> new Subject("DevOps", marks, 3), "Marks must be between 0 and 100");
    }

    // ---------- Totals, pass/fail and validation ----------

    @Test
    @DisplayName("Total marks of the sample student is 405 / 500")
    void totalMarks() {
        List<Subject> subjects = Main.sampleStudent().getSubjects();
        assertEquals(405, GradeCalculator.calculateTotal(subjects));
        assertEquals(500, GradeCalculator.calculateMaxTotal(subjects));
        assertEquals(81.00, GradeCalculator.calculatePercentage(subjects), 0.001);
    }

    @Test
    @DisplayName("Student passes when every subject is 40 or more")
    void passWhenAllSubjectsPassed() {
        Student student = new Student("Ravi", "4VV24CS001");
        student.addSubject("Mathematics", 40, 4);
        student.addSubject("Physics", 75, 3);
        assertTrue(GradeCalculator.isPass(student.getSubjects()));
        assertEquals("PASS", GradeCalculator.getResultStatus(student.getSubjects()));
    }

    @Test
    @DisplayName("Student fails when any subject is below 40")
    void failWhenOneSubjectFailed() {
        Student student = new Student("Ravi", "4VV24CS001");
        student.addSubject("Mathematics", 95, 4);
        student.addSubject("Physics", 39, 3);
        assertFalse(GradeCalculator.isPass(student.getSubjects()));
        assertEquals("FAIL", GradeCalculator.getResultStatus(student.getSubjects()));
    }

    @Test
    @DisplayName("A failed subject contributes 0 grade points to SGPA")
    void sgpaWithFailedSubject() {
        Student student = new Student("Ravi", "4VV24CS001");
        student.addSubject("Mathematics", 95, 4); // 10 x 4 = 40
        student.addSubject("Physics", 30, 4);     //  0 x 4 = 0
        assertEquals(5.00, GradeCalculator.calculateSgpa(student.getSubjects()), 0.001);
    }

    @Test
    @DisplayName("Valid USN is accepted and normalised to upper case")
    void validUsn() {
        assertEquals("4VV24CI022", new Student("Aviksha", " 4vv24ci022 ").getUsn());
    }

    @ParameterizedTest(name = "\"{0}\" is rejected")
    @DisplayName("Invalid USNs are rejected")
    @ValueSource(strings = {"", "12345", "4VV24CI02", "4VV24CI0222", "VV24CI0224", "4VV2XCI022"})
    void invalidUsnRejected(String usn) {
        assertRejected(() -> new Student("Aviksha", usn), "Invalid USN");
    }

    @Test
    @DisplayName("Blank student name is rejected")
    void blankNameRejected() {
        assertRejected(() -> new Student("  ", "4VV24CI022"), "Student name is required");
    }

    @ParameterizedTest(name = "{0} credits is rejected")
    @DisplayName("Credits outside 1-5 are rejected")
    @ValueSource(ints = {0, -1, 6})
    void invalidCreditsRejected(int credits) {
        assertRejected(() -> new Subject("DevOps", 80, credits), "Credits must be between 1 and 5");
    }

    @Test
    @DisplayName("Results cannot be calculated without subjects")
    void noSubjectsRejected() {
        Student student = new Student("Aviksha", "4VV24CI022");
        assertRejected(() -> GradeCalculator.calculateSgpa(student.getSubjects()), "At least one subject is required");
        assertRejected(() -> GradeCalculator.generateReport(student), "At least one subject is required");
    }

    // ---------- Report ----------

    @Test
    @DisplayName("Result report shows student, subjects and summary")
    void reportContents() {
        String report = GradeCalculator.generateReport(Main.sampleStudent());
        assertTrue(report.contains("ENGINEERING STUDENT RESULT SYSTEM"));
        assertTrue(report.contains("Name : Aviksha"));
        assertTrue(report.contains("USN  : 4VV24CI022"));
        assertTrue(report.contains("Computer Networks     68      B+         3"));
        assertTrue(report.contains("Total Marks : 405 / 500"));
        assertTrue(report.contains("Percentage  : 81.00%"));
        assertTrue(report.contains("SGPA        : 8.65"));
        assertTrue(report.contains("Result      : PASS"));
    }

    @Test
    @DisplayName("Long subject names keep the report columns aligned")
    void longSubjectNameAlignment() {
        Student student = new Student("Rahul Kumar", "4VV24CS101");
        student.addSubject("DBMS", 91, 4);
        student.addSubject("Software Engineering", 47, 3);
        String[] lines = GradeCalculator.generateReport(student).split("\n");

        String header = findLine(lines, "Subject ");
        String shortRow = findLine(lines, "DBMS ");
        String longRow = findLine(lines, "Software Engineering ");

        // Every row ends at the same column as the header's "Credits"
        assertEquals(header.length(), shortRow.length());
        assertEquals(header.length(), longRow.length());
        assertTrue(longRow.startsWith("Software Engineering     47"));
        // The ==== border widens to match the table
        assertEquals(header.length(), lines[0].length());
    }

    @Test
    @DisplayName("Interactive mode re-asks for invalid input, then prints the report")
    void interactiveMode() {
        String input = String.join("\n",
                "Aviksha",
                "BAD-USN", "4VV24CI022",
                "2",
                "DevOps", "105", "85", "3",
                "Mathematics", "92", "9", "4") + "\n";
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);

        Main.runInteractive(new Scanner(input), out);

        String output = buffer.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("Invalid USN"));
        assertTrue(output.contains("enter a whole number from 0 to 100"));
        assertTrue(output.contains("enter a whole number from 1 to 5"));
        assertTrue(output.contains("Total Marks : 177 / 200"));
        assertTrue(output.contains("Result      : PASS"));
    }
}
