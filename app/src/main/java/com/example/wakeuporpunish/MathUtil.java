package com.example.wakeuporpunish;

import java.util.Random;

public class MathUtil {
    private static final Random random = new Random();

    public static class MathProblem {
        String question;
        int answer;

        public MathProblem(String question, int answer) {
            this.question = question;
            this.answer = answer;
        }
    }

    public static MathProblem generateProblem() {
        // "Heavy" calculation: (A * B) + C
        // A, B: 2-12 (Multiplication table range)
        // C: 10-50 (Addition component)

        int a = random.nextInt(11) + 2; // 2 to 12
        int b = random.nextInt(11) + 2; // 2 to 12
        int c = random.nextInt(41) + 10; // 10 to 50

        // Randomly choose between + and - for the C component
        boolean add = random.nextBoolean();

        String operator = add ? "+" : "-";
        int result = add ? (a * b) + c : (a * b) - c;

        String question = "(" + a + " * " + b + ") " + operator + " " + c + " = ?";

        return new MathProblem(question, result);
    }
}
