package com.student;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * What the user typed into the web form, kept as text so it can be shown again
 * (with error messages) when something is invalid.
 */
final class FormData {

    static final int MAX_SUBJECTS = 10;
    static final int MAX_NAME_LENGTH = 60;
    static final int MAX_SUBJECT_NAME_LENGTH = 40;

    /** One subject row: name, marks and credits as typed. */
    record SubjectInput(String name, String marks, String credits) {

        boolean isBlank() {
            return name.isBlank() && marks.isBlank() && credits.isBlank();
        }
    }

    private final String name;
    private final String usn;
    private final List<SubjectInput> subjects;

    FormData(String name, String usn, List<SubjectInput> subjects) {
        this.name = name == null ? "" : name.trim();
        this.usn = usn == null ? "" : usn.trim();
        this.subjects = List.copyOf(subjects);
    }

    /** The sample student, so the first page already shows a complete example. */
    static FormData sample() {
        List<SubjectInput> rows = new ArrayList<>();
        Student student = Main.sampleStudent();
        for (Subject subject : student.getSubjects()) {
            rows.add(new SubjectInput(subject.getName(),
                    String.valueOf(subject.getMarks()), String.valueOf(subject.getCredits())));
        }
        return new FormData(student.getName(), student.getUsn(), rows);
    }

    static FormData blank() {
        return new FormData("", "", List.of(new SubjectInput("", "", "")));
    }

    /** Builds the form data from decoded form fields (subjectName, marks and credits repeat per row). */
    static FormData fromFields(Map<String, List<String>> fields) {
        List<String> names = fields.getOrDefault("subjectName", List.of());
        List<String> marks = fields.getOrDefault("marks", List.of());
        List<String> credits = fields.getOrDefault("credits", List.of());
        int rows = Math.max(names.size(), Math.max(marks.size(), credits.size()));

        List<SubjectInput> subjects = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            SubjectInput row = new SubjectInput(valueAt(names, i), valueAt(marks, i), valueAt(credits, i));
            if (!row.isBlank()) {
                subjects.add(row);
            }
        }
        return new FormData(first(fields, "name"), first(fields, "usn"), subjects);
    }

    String getName() {
        return name;
    }

    String getUsn() {
        return usn;
    }

    List<SubjectInput> getSubjects() {
        return Collections.unmodifiableList(subjects);
    }

    /**
     * Checks every field and, if all are valid, returns the student.
     * Otherwise returns null and adds one message per problem to {@code errors}.
     */
    Student toStudent(List<String> errors) {
        if (name.isEmpty()) {
            errors.add("Student name is required.");
        } else if (name.length() > MAX_NAME_LENGTH) {
            errors.add("Student name must be at most " + MAX_NAME_LENGTH + " characters.");
        }
        if (usn.isEmpty()) {
            errors.add("USN is required.");
        } else if (!Student.isValidUsn(usn)) {
            errors.add("USN \"" + usn + "\" is not valid. Use a format like 4VV24CI022.");
        }
        if (subjects.isEmpty()) {
            errors.add("Add at least one subject.");
        } else if (subjects.size() > MAX_SUBJECTS) {
            errors.add("A maximum of " + MAX_SUBJECTS + " subjects is allowed.");
        }

        List<Subject> parsed = new ArrayList<>();
        for (int i = 0; i < subjects.size() && i < MAX_SUBJECTS; i++) {
            SubjectInput row = subjects.get(i);
            String label = "Subject " + (i + 1) + (row.name().isBlank() ? "" : " (" + row.name().trim() + ")");
            boolean rowValid = true;

            if (row.name().isBlank()) {
                errors.add(label + ": name is required.");
                rowValid = false;
            } else if (row.name().trim().length() > MAX_SUBJECT_NAME_LENGTH) {
                errors.add(label + ": name must be at most " + MAX_SUBJECT_NAME_LENGTH + " characters.");
                rowValid = false;
            }
            Integer marks = parseInRange(row.marks(), GradeCalculator.MIN_MARKS, GradeCalculator.MAX_MARKS);
            if (marks == null) {
                errors.add(label + ": marks must be a whole number from "
                        + GradeCalculator.MIN_MARKS + " to " + GradeCalculator.MAX_MARKS + ".");
                rowValid = false;
            }
            Integer credits = parseInRange(row.credits(), Subject.MIN_CREDITS, Subject.MAX_CREDITS);
            if (credits == null) {
                errors.add(label + ": credits must be a whole number from "
                        + Subject.MIN_CREDITS + " to " + Subject.MAX_CREDITS + ".");
                rowValid = false;
            }
            if (rowValid) {
                parsed.add(new Subject(row.name(), marks, credits));
            }
        }

        if (!errors.isEmpty()) {
            return null;
        }
        Student student = new Student(name, usn);
        parsed.forEach(student::addSubject);
        return student;
    }

    private static Integer parseInRange(String text, int min, int max) {
        try {
            int value = Integer.parseInt(text.trim());
            return value >= min && value <= max ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String valueAt(List<String> values, int index) {
        return index < values.size() && values.get(index) != null ? values.get(index) : "";
    }

    private static String first(Map<String, List<String>> fields, String key) {
        List<String> values = fields.get(key);
        return values == null || values.isEmpty() ? "" : values.get(0);
    }
}
