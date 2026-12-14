import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Reads problem instances from a text file or from the keyboard, with input validation.
 *
 * File format:
 *   - Lines starting with '#' and empty lines are ignored.
 *   - First data line: the vehicle capacity (positive integer, kg).
 *   - Every other line: name, weight, score   (comma separated, positive integers)
 *
 * Example:
 *   12
 *   First-aid kits, 4, 20
 *   Antibiotics, 3, 18
 */
public final class InputReader {

    private InputReader() { }

    /** Reads an instance from a file. Throws IllegalArgumentException with the line number on bad input. */
    public static ProblemInstance fromFile(String fileName) throws IOException {
        Path path = Paths.get(fileName);
        if (!Files.exists(path)) {
            throw new IOException("File not found: " + path.toAbsolutePath());
        }
        Integer capacity = null;
        List<SupplyPackage> packages = new ArrayList<>();
        try (BufferedReader in = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            int lineNo = 0;
            while ((line = in.readLine()) != null) {
                lineNo++;
                if (lineNo == 1 && line.startsWith("﻿")) {
                    line = line.substring(1);        // remove the UTF-8 BOM some Windows editors add
                }
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (capacity == null) {
                    capacity = parsePositiveInt(line, "capacity", lineNo);
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length != 3) {
                    throw new IllegalArgumentException("Line " + lineNo
                            + ": expected 'name, weight, score' but got: " + line);
                }
                String name = parts[0].trim();
                if (name.isEmpty()) {
                    throw new IllegalArgumentException("Line " + lineNo + ": package name is empty.");
                }
                int weight = parsePositiveInt(parts[1], "weight", lineNo);
                int score = parsePositiveInt(parts[2], "score", lineNo);
                packages.add(new SupplyPackage(packages.size(), name, weight, score));
            }
        }
        if (capacity == null) {
            throw new IllegalArgumentException("The file has no capacity line.");
        }
        if (packages.isEmpty()) {
            throw new IllegalArgumentException("The file has no packages.");
        }
        return new ProblemInstance(packages, capacity);
    }

    /** Asks the user to type the instance. Re-asks until each value is valid. */
    public static ProblemInstance fromKeyboard(Scanner sc) {
        System.out.println("=== Manual input ===");
        int capacity = askPositiveInt(sc, "Vehicle capacity (kg): ");
        int n = askPositiveInt(sc, "Number of packages: ");
        List<SupplyPackage> packages = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            System.out.println("Package " + (i + 1) + ":");
            String name;
            do {
                System.out.print("  Name: ");
                name = sc.nextLine().trim();
            } while (name.isEmpty());
            int weight = askPositiveInt(sc, "  Weight (kg): ");
            int score = askPositiveInt(sc, "  Importance score: ");
            packages.add(new SupplyPackage(i, name, weight, score));
        }
        return new ProblemInstance(packages, capacity);
    }

    private static int askPositiveInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String text = sc.nextLine().trim();
            try {
                int value = Integer.parseInt(text);
                if (value > 0) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // fall through to the error message
            }
            System.out.println("  Please enter a positive integer.");
        }
    }

    private static int parsePositiveInt(String text, String field, int lineNo) {
        String t = text.trim();
        try {
            int value = Integer.parseInt(t);
            if (value <= 0) {
                throw new IllegalArgumentException("Line " + lineNo + ": " + field
                        + " must be a positive integer (got " + t + ").");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Line " + lineNo + ": " + field
                    + " must be a positive integer (got '" + t + "').");
        }
    }
}
