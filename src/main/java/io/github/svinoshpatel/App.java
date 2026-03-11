package io.github.svinoshpatel;

import io.github.svinoshpatel.Problems.Problem;

public class App {
    private static final double EPSILON = 1e-9;

    record SimplexResult(
        double optimalValue,
        int iterations
    ) {}

    public static void main(String[] args) {
        System.out.printf("%-25s %15s %12s%n", "Problem", "Optimal Value", "Iterations");
        System.out.println("-".repeat(55));

        for (Problem p : Problems.getAll()) {
            try {
                SimplexResult result = simplex(p.objective(), p.constraints(), p.rhs());
                System.out.printf("%-25s %15.4f %12d%n",
                    p.name(), result.optimalValue(), result.iterations());
            } catch (ArithmeticException e) {
                System.out.printf("%-25s %15s %12s%n", p.name(), "ERROR", e.getMessage());
            }
        }
    }

    private static SimplexResult simplex(double[] objective, double[][] constraints, double[] rhs) {
        double[][] table = buildTableau(objective, constraints, rhs);

        int rows = table.length;
        int cols = table[0].length;
        int iterations = 0;

        while (true) {
            // Identify variable that will go into basis (relax)
            int pivotCol = findPivotCol(table, cols);

            // No negative coeffs
            if (pivotCol == -1) break;

            // Identify leaving variable (tighten)
            int pivotRow = findPivotRow(table, rows, cols, pivotCol);

            if (pivotRow == -1) {
                throw new ArithmeticException("Problem is unbounded.");
            }

            double pivotVal = table[pivotRow][pivotCol];
            if (Math.abs(pivotVal) < EPSILON) {
                throw new ArithmeticException("Degenerate pivot detected.");
            }

            // Turn pivot element into 1
            for (int j = 0; j < cols; j++) {
                table[pivotRow][j] /= pivotVal;
            }

            // Turn other entries in the pivot column into 0
            for (int i = 0; i < rows; i++) {
                if (i != pivotRow) {
                    double factor = table[i][pivotCol];
                    for (int j = 0; j < cols; j++) {
                        table[i][j] -= factor * table[pivotRow][j];
                    }
                }
            }
            iterations++;
            
            if (iterations > 1000) {
                throw new ArithmeticException("Iteration limit reached. Possible cycling.");
            }
        }

        return new SimplexResult(table[0][cols - 1], iterations);
    }

    private static double[][] buildTableau(double[] objective, double[][] constraints, double[] rhs) {
        int numVars = objective.length;
        int numConstraints = constraints.length;

        int cols = numVars + numConstraints + 1;
        int rows = numConstraints + 1;

        double[][] table = new double[rows][cols];

        for (int j = 0; j < numVars; j++) {
            table[0][j] = -objective[j];
        }

        for (int i = 0; i < numConstraints; i++) {

            for (int j = 0; j < numVars; j++) {
                table[i + 1][j] = constraints[i][j];
            }

            table[i + 1][numVars + i] = 1.0;
            table[i + 1][cols - 1] = rhs[i];
        }

        return table;
    }

    private static int findPivotCol(double[][] table, int cols) {
        int pivotCol = -1;
        double mostNegative = -EPSILON;
        for (int j = 0; j < cols - 1; j++) {
            if (table[0][j] < mostNegative) {
                mostNegative = table[0][j];
                pivotCol = j;
            }
        }
        return pivotCol;
    }

    private static int findPivotRow(double[][] table, int rows, int cols, int pivotCol) {
        int pivotRow = -1;
        double minRatio = Double.MAX_VALUE;
        for (int i = 1; i < rows; i++) {
            if (table[i][pivotCol] > EPSILON) {
                double ratio = table[i][cols - 1] / table[i][pivotCol];
                if (ratio < minRatio) {
                    minRatio = ratio;
                    pivotRow = i;
                }
            }
        }
        return pivotRow;
    }
}
