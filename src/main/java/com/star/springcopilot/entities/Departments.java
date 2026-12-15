package com.star.springcopilot.entities;

import java.util.List;

/** The subjects taught; mirrors the CHECK constraints on teacher.department and subject_teacher.department. */
public final class Departments {

    public static final String MATHEMATICS = "Mathematics";
    public static final String SCIENCE = "Science";
    public static final String ENGLISH = "English";

    /** Every class needs one teacher for each of these. */
    public static final List<String> ALL = List.of(MATHEMATICS, SCIENCE, ENGLISH);

    private Departments() {
    }
}
