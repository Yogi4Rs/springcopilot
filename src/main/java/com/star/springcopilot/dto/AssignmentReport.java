package com.star.springcopilot.dto;

import java.util.List;

/** Result of checking every class's teacher assignments; {@code valid} is true when {@code problems} is empty. */
public record AssignmentReport(boolean valid, List<String> problems) {

    public static AssignmentReport of(List<String> problems) {
        return new AssignmentReport(problems.isEmpty(), List.copyOf(problems));
    }
}
