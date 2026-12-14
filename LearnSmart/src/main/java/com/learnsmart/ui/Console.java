package com.learnsmart.ui;

import java.io.PrintStream;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

/** All keyboard input and screen output goes through this class. */
public class Console {
    private final Scanner scanner;
    private final PrintStream out;

    public Console(Scanner scanner, PrintStream out) {
        this.scanner = scanner;
        this.out = out;
    }

    public void print(Object line) { out.println(line); }

    public void title(String title) { out.println("\n===== " + title + " ====="); }

    /** @throws NoSuchElementException if the input stream is closed */
    public String readText(String prompt) {
        while (true) {
            out.print(prompt);
            String value = scanner.nextLine().trim();
            if (!value.isEmpty()) return value;
            print("This field cannot be empty.");
        }
    }

    /** Shows the current value; an empty line keeps it. */
    public String readOrKeep(String label, String current) {
        out.print(label + " [" + current + "] (Enter = keep): ");
        String value = scanner.nextLine().trim();
        return value.isEmpty() ? current : value;
    }

    /** Reads a line that may be empty. */
    public String readLine(String prompt) {
        out.print(prompt);
        return scanner.nextLine().trim();
    }

    public boolean confirm(String question) {
        return readInt(question + " 1 = yes, 2 = no: ", 1, 2) == 1;
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            try {
                int number = Integer.parseInt(readText(prompt));
                if (number >= min && number <= max) return number;
            } catch (NumberFormatException ignored) {
                // fall through to the message below
            }
            print("Enter a whole number between " + min + " and " + max + ".");
        }
    }

    /** Shows a numbered list and returns the chosen item, or null for "back". */
    public <T> T choose(String title, List<T> items) {
        title(title);
        if (items.isEmpty()) {
            print("Nothing here yet.");
            return null;
        }
        for (int i = 0; i < items.size(); i++) print((i + 1) + ". " + items.get(i));
        print("0. Back");
        int choice = readInt("Choose: ", 0, items.size());
        return choice == 0 ? null : items.get(choice - 1);
    }

    /** Shows a menu and returns the chosen number (0 means back or exit). */
    public int menu(String title, String backLabel, String... entries) {
        title(title);
        for (int i = 0; i < entries.length; i++) print((i + 1) + ". " + entries[i]);
        print("0. " + backLabel);
        return readInt("Choose: ", 0, entries.length);
    }

    /** Reads a past or present date; an empty line means today. */
    public LocalDate readPastDate(String prompt) {
        while (true) {
            out.print(prompt);
            String value = scanner.nextLine().trim();
            if (value.isEmpty()) return LocalDate.now();
            try {
                LocalDate date = LocalDate.parse(value);
                if (!date.isAfter(LocalDate.now())) return date;
                print("The date cannot be in the future.");
            } catch (DateTimeParseException ex) {
                print("Use the format YYYY-MM-DD.");
            }
        }
    }
}
