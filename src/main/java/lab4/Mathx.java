package lab4;

import java.util.Arrays;

/** Допоміжні функції: логарифми факторіалів і біноміальних коефіцієнтів, log-sum-exp. */
public final class Mathx {
    private static double[] logFact = {0.0, 0.0};

    private Mathx() {
    }

    /** ln(n!) — таблиця, що розширюється за потреби (точно для будь-яких n, без переповнення). */
    public static synchronized double logFactorial(int n) {
        if (n < 0) {
            throw new IllegalArgumentException("n < 0");
        }
        if (n >= logFact.length) {
            int old = logFact.length;
            logFact = Arrays.copyOf(logFact, Math.max(n + 1, old * 2));
            for (int i = old; i < logFact.length; i++) {
                logFact[i] = logFact[i - 1] + Math.log(i);
            }
        }
        return logFact[n];
    }

    /** ln C(n, k). */
    public static double logChoose(int n, int k) {
        if (k < 0 || k > n) {
            return Double.NEGATIVE_INFINITY;
        }
        return logFactorial(n) - logFactorial(k) - logFactorial(n - k);
    }

    /** ln(e^a + e^b) без переповнення. */
    public static double logSumExp(double a, double b) {
        if (a == Double.NEGATIVE_INFINITY) {
            return b;
        }
        if (b == Double.NEGATIVE_INFINITY) {
            return a;
        }
        double m = Math.max(a, b);
        return m + Math.log(Math.exp(a - m) + Math.exp(b - m));
    }
}
