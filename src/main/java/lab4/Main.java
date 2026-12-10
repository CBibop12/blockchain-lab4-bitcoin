package lab4;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Розрахунки лабораторної роботи №4: мінімальна кількість блоків підтвердження,
 * що гарантує ймовірність успіху атаки подвійної витрати нижче порогу, для моделі
 * Накамото, точної моделі без затримки та моделі з ненульовою затримкою поширення.
 *
 * <p>Якщо задано аргумент — каталог, у нього записуються CSV для графіків.
 */
public final class Main {
    static final double[] QS = {0.10, 0.15, 0.20, 0.25, 0.30, 0.35, 0.40, 0.45};
    static final double[] EPS = {1e-3, 1e-4, 1e-5};
    /** Затримка поширення x = α·D_H (частка середнього інтервалу між блоками). */
    static final double[] DELAYS = {0, 0.05, 0.1, 0.25, 0.5, 1.0};
    static final int Z_MAX = 200_000;
    /** Кількість вузлів для інтерпретації q як частки зловмисних вузлів однакової потужності. */
    static final int NODES = 20;

    private static Path out;

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        Locale.setDefault(Locale.ROOT);
        out = args.length > 0 ? Paths.get(args[0]) : null;
        if (out != null) {
            Files.createDirectories(out);
        }
        System.out.println("=== Лабораторна робота 4: атака подвійної витрати ===");
        verifyWhitepaper();
        nakamotoMinConfirmations();
        nakamotoCurves();
        exactVsNakamoto();
        delayModel();
        monteCarlo();
    }

    // ------------------------------------------------------------------ 1

    private static void verifyWhitepaper() {
        section("1. Перевірка формули (1) за таблицями whitepaper Bitcoin");
        double[] wp10 = {1.0, 0.2045873, 0.0509779, 0.0131722, 0.0034552, 0.0009137,
                0.0002428, 0.0000647, 0.0000173, 0.0000046, 0.0000012};
        double[] wp30 = {1.0, 0.1773523, 0.0416605, 0.0101008, 0.0024804, 0.0006132,
                0.0001522, 0.0000379, 0.0000095, 0.0000024, 0.0000006};
        System.out.println("  q = 0.1                                 q = 0.3");
        System.out.println("  z    P(z) програма   whitepaper         z    P(z) програма   whitepaper");
        for (int i = 0; i < wp10.length; i++) {
            System.out.printf("  %-4d %.7f       %.7f          %-4d %.7f       %.7f%n",
                    i, NakamotoModel.attackerSuccessProbability(0.1, i), wp10[i],
                    5 * i, NakamotoModel.attackerSuccessProbability(0.3, 5 * i), wp30[i]);
        }
    }

    // ------------------------------------------------------------------ 2

    private static void nakamotoMinConfirmations() throws IOException {
        section("2. Модель Накамото: мінімальна кількість підтверджень z");
        System.out.printf("  q      p      m з %d вузлів   P<1e-3   P<1e-4   P<1e-5   (алгоритм з методички)%n", NODES);
        List<String> csv = new ArrayList<>();
        csv.add("q,eps,z_literal,z");
        for (double q : QS) {
            StringBuilder row = new StringBuilder();
            StringBuilder lit = new StringBuilder();
            for (double eps : EPS) {
                int z = NakamotoModel.minConfirmations(q, eps);
                int zl = NakamotoModel.minConfirmationsLiteral(q, eps);
                row.append(String.format("%-9d", z));
                lit.append(zl).append(' ');
                csv.add(String.format("%.2f,%.0e,%d,%d", q, eps, zl, z));
            }
            System.out.printf("  %.2f   %.2f   %-14d %s (%s)%n", q, 1 - q, Math.round(q * NODES), row,
                    lit.toString().trim());
        }
        write("nakamoto_min_z.csv", csv);
    }

    private static void nakamotoCurves() throws IOException {
        List<String> csv = new ArrayList<>();
        csv.add("q,z,p");
        for (double q : QS) {
            for (int z = 0; z <= 120; z++) {
                csv.add(String.format("%.2f,%d,%.6e", q, z, NakamotoModel.probability(q, z)));
            }
        }
        write("nakamoto_curves.csv", csv);
    }

    // ------------------------------------------------------------------ 3

    private static void exactVsNakamoto() throws IOException {
        section("3. Точна модель без затримки (D_H = 0) і апроксимація Накамото");
        System.out.println("  Накамото замінює від'ємний біноміальний розподіл блоків зловмисника пуассонівським");
        System.out.println("  q      P<1e-3: Накамото / точна   P<1e-4: Накамото / точна   P<1e-5: Накамото / точна");
        List<String> csv = new ArrayList<>();
        csv.add("q,eps,z_nakamoto,z_exact");
        for (double q : QS) {
            StringBuilder row = new StringBuilder();
            for (double eps : EPS) {
                int zn = NakamotoModel.minConfirmations(q, eps);
                int ze = DelayModel.minConfirmations(q, 0, eps, Z_MAX);
                row.append(String.format("%-27s", zn + " / " + ze));
                csv.add(String.format("%.2f,%.0e,%d,%d", q, eps, zn, ze));
            }
            System.out.printf("  %.2f   %s%n", q, row);
        }
        System.out.println("  Ймовірність успіху при z = 6:");
        for (double q : new double[]{0.1, 0.2, 0.3}) {
            System.out.printf("    q = %.1f: Накамото %.6f, точна %.6f%n", q, NakamotoModel.probability(q, 6),
                    DelayModel.probability(q, 0, 6));
        }
        write("exact_min_z.csv", csv);
    }

    // ------------------------------------------------------------------ 4

    private static void delayModel() throws IOException {
        section("4. Модель з ненульовою затримкою поширення блоку");
        System.out.println("  x = α·D_H — затримка як частка середнього інтервалу між блоками (для Bitcoin 600 с)");
        System.out.println("  x       D_H (Bitcoin)   p'_H(q=0.3)   поріг безпеки q*   q* · " + NODES + " вузлів");
        for (double x : DELAYS) {
            System.out.printf("  %-7.2f %-15s %-13.4f %-18.4f %.1f%n", x, String.format("%.0f с", x * 600),
                    DelayModel.pHPrime(0.3, x), DelayModel.securityThreshold(x), DelayModel.securityThreshold(x) * NODES);
        }
        List<String> curve = new ArrayList<>();
        curve.add("x,q_star");
        for (int i = 0; i <= 200; i++) {
            double x = i * 0.01;
            curve.add(String.format("%.2f,%.6f", x, DelayModel.securityThreshold(x)));
        }
        write("threshold_curve.csv", curve);

        List<String> csv = new ArrayList<>();
        csv.add("q,x,eps,z");
        for (double eps : EPS) {
            System.out.printf("%n  Мінімальне z для P < %.0e (∞ — атака успішна за будь-якого z):%n", eps);
            StringBuilder head = new StringBuilder("  q     ");
            for (double x : DELAYS) {
                head.append(String.format("x=%-8.2f", x));
            }
            System.out.println(head);
            for (double q : QS) {
                StringBuilder row = new StringBuilder(String.format("  %.2f  ", q));
                for (double x : DELAYS) {
                    int z = DelayModel.minConfirmations(q, x, eps, Z_MAX);
                    String s = z < 0 ? "∞" : z == Integer.MAX_VALUE ? ">" + Z_MAX : String.valueOf(z);
                    row.append(String.format("%-10s", s));
                    csv.add(String.format("%.2f,%.2f,%.0e,%d", q, x, eps, z));
                }
                System.out.println(row);
            }
        }
        write("delay_min_z.csv", csv);

        // криві P(z) для q = 0.3 за різних затримок
        List<String> pc = new ArrayList<>();
        pc.add("q,x,z,p");
        for (double x : DELAYS) {
            for (int z = 0; z <= 120; z++) {
                pc.add(String.format("0.30,%.2f,%d,%.6e", x, z, DelayModel.probability(0.30, x, z)));
            }
        }
        write("delay_curves.csv", pc);
    }

    // ------------------------------------------------------------------ 5

    private static void monteCarlo() throws IOException {
        section("5. Перевірка формул імітаційним моделюванням (Монте-Карло, 10⁶ спроб)");
        double[][] cases = {
                {0.10, 0, 3}, {0.30, 0, 5}, {0.20, 0.10, 4}, {0.30, 0.25, 6},
                {0.25, 0.50, 5}, {0.15, 1.00, 3}, {0.35, 0.10, 10}, {0.40, 0.05, 8},
        };
        System.out.println("  q     x     z    Накамото    формула (4)   моделювання ± σ        відхилення");
        List<String> csv = new ArrayList<>();
        csv.add("q,x,z,nakamoto,formula,mc,mc_se");
        long seed = 2026;
        for (double[] c : cases) {
            double q = c[0];
            double x = c[1];
            int z = (int) c[2];
            double f = DelayModel.probability(q, x, z);
            MonteCarlo.Estimate e = MonteCarlo.estimate(q, x, z, 1_000_000, seed++);
            String nak = x == 0 ? String.format("%.5f", NakamotoModel.probability(q, z)) : "—";
            System.out.printf("  %.2f  %.2f  %-4d %-11s %-13.5f %.5f ± %.5f      %.1fσ%n", q, x, z, nak, f,
                    e.probability, e.stdError, Math.abs(e.probability - f) / e.stdError);
            csv.add(String.format("%.2f,%.2f,%d,%s,%.6f,%.6f,%.6f", q, x, z,
                    x == 0 ? String.format("%.6f", NakamotoModel.probability(q, z)) : "", f, e.probability, e.stdError));
        }
        write("montecarlo.csv", csv);
    }

    // ------------------------------------------------------------------

    private static void section(String title) {
        System.out.println();
        System.out.println("── " + title + " " + new String(new char[Math.max(0, 76 - title.length())]).replace('\0', '─'));
    }

    private static void write(String name, List<String> lines) throws IOException {
        if (out == null) {
            return;
        }
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(out.resolve(name), StandardCharsets.UTF_8))) {
            lines.forEach(w::println);
        }
    }
}
