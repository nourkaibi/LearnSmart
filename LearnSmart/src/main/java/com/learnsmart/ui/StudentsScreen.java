package com.learnsmart.ui;

import com.learnsmart.app.AppContext;
import com.learnsmart.models.Student;

/** Choose, create and delete student profiles. */
public class StudentsScreen extends Screen {

    public StudentsScreen(Console console, AppContext context) { super(console, context); }

    /** Shows the menu until a profile is opened. Returns false if the user exits. */
    public boolean chooseProfile() {
        while (true) {
            int choice = console.menu("PROFILES (" + context.registry().getStudents().size()
                            + " saved)", "Exit", "Open a profile", "Create a profile",
                    "Delete a profile", "Reset the demo student");
            switch (choice) {
                case 0 -> { return false; }
                case 1 -> {
                    Student student = console.choose("OPEN WHICH PROFILE?", context.registry().getStudents());
                    if (student != null) {
                        context.selectStudent(student);
                        return true;
                    }
                }
                case 2 -> {
                    if (create()) return true;
                }
                case 3 -> delete();
                case 4 -> {
                    context.resetDemoStudent();
                    console.print("The demo student was reset.");
                    return true;
                }
                default -> { }
            }
        }
    }

    @Override
    public void show() { chooseProfile(); }

    private boolean create() {
        String name = console.readText("Your name: ");
        String email = console.readText("Your email: ");
        int start = console.readInt("Start with: 1 = courses from my school programme,"
                + " 2 = the six sample courses, 3 = no courses: ", 1, 3);
        try {
            context.createStudent(name, email, start == 2);
            if (start == 1) new ProgrammeForm(console, context).run();
            return true;
        } catch (IllegalArgumentException ex) {
            console.print(ex.getMessage());
            return false;
        }
    }

    private void delete() {
        Student student = console.choose("DELETE WHICH PROFILE?", context.registry().getStudents());
        if (student != null && console.confirm("Delete " + student.getName() + " and all their data?")) {
            context.deleteStudent(student);
            console.print("Profile deleted.");
        }
    }
}
