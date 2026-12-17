package com.student;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * A registered engineering student: name, USN and the subjects they took.
 */
public class Student {

    /**
     * VTU-style USN, for example 4VV24CI022:
     * region digit, 2-letter college code, 2-digit year, 2-letter branch code, 3-digit roll number.
     */
    private static final Pattern USN_PATTERN = Pattern.compile("^[1-9][A-Z]{2}\\d{2}[A-Z]{2}\\d{3}$");

    private final String name;
    private final String usn;
    private final List<Subject> subjects = new ArrayList<>();

    public Student(String name, String usn) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Student name is required");
        }
        if (usn == null) {
            throw new IllegalArgumentException("USN is required");
        }
        String normalisedUsn = usn.trim().toUpperCase(Locale.ROOT);
        if (!isValidUsn(normalisedUsn)) {
            throw new IllegalArgumentException("Invalid USN (expected a format like 4VV24CI022): " + usn);
        }
        this.name = name.trim();
        this.usn = normalisedUsn;
    }

    public static boolean isValidUsn(String usn) {
        return usn != null && USN_PATTERN.matcher(usn.trim().toUpperCase(Locale.ROOT)).matches();
    }

    public void addSubject(Subject subject) {
        if (subject == null) {
            throw new IllegalArgumentException("Subject is required");
        }
        subjects.add(subject);
    }

    public void addSubject(String subjectName, int marks, int credits) {
        addSubject(new Subject(subjectName, marks, credits));
    }

    public String getName() {
        return name;
    }

    public String getUsn() {
        return usn;
    }

    public List<Subject> getSubjects() {
        return Collections.unmodifiableList(subjects);
    }
}
