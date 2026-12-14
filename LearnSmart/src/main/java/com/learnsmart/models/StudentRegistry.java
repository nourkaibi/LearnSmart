package com.learnsmart.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** All student profiles. This is the object that is saved to disk. */
public class StudentRegistry implements Serializable {
    private static final long serialVersionUID = 2L;

    private final List<Student> students = new ArrayList<>();

    public List<Student> getStudents() { return Collections.unmodifiableList(students); }

    /** Creates and adds a student. The email must not be used by another profile. */
    public Student register(String name, String email) {
        if (email != null && findByEmail(email).isPresent())
            throw new IllegalArgumentException("A profile with this email already exists.");
        Student student = new Student(nextId(), name, email);
        students.add(student);
        return student;
    }

    /** Adds an existing student object, such as the demo student. */
    public boolean add(Student student) {
        if (student == null || findByEmail(student.getEmail()).isPresent()
                || students.stream().anyMatch(s -> s.getStudentId() == student.getStudentId()))
            return false;
        students.add(student);
        return true;
    }

    public boolean remove(Student student) { return students.remove(student); }

    public Optional<Student> findByEmail(String email) {
        if (email == null) return Optional.empty();
        return students.stream()
                .filter(s -> s.getEmail().equalsIgnoreCase(email.trim())).findFirst();
    }

    public int nextId() {
        return students.stream().mapToInt(Student::getStudentId).max().orElse(0) + 1;
    }
}
