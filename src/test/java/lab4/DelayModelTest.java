package lab4;

import static lab4.TestRunner.assertClose;
import static lab4.TestRunner.assertEquals;
import static lab4.TestRunner.assertTrue;

import lab4.TestRunner.Test;

/** Модель з ненульовою затримкою поширення блоків (формули (2)–(4)). */
public class DelayModelTest {

    @Test("Σ_k P_z(k) = 1: P_z(k) — розподіл імовірностей (формула з множником (z+i−1)!)")
    public void distributionSumsToOne() {
        double[][] cases = {{0.1, 0.5, 3}, {0.3, 0.1, 10}, {0.25, 1.0, 6}, {0.4, 0.05, 20}};
        for (double[] c : cases) {
            double sum = 0;
            for (int k = 0; k <= 400; k++) {
                sum += DelayModel.pzFormula(c[0], c[1], (int) c[2], k);
            }
            assertClose(1.0, sum, 1e-9, "q = " + c[0] + ", x = " + c[1] + ", z = " + (int) c[2]);
        }
    }

    @Test("Формула P_z(k) і згортка Poisson * NB дають однакові значення")
    public void formulaMatchesConvolution() {
        double[][] cases = {{0.1, 0.5, 3}, {0.3, 0.1, 10}, {0.25, 1.0, 6}, {0.45, 0.02, 40}};
        for (double[] c : cases) {
            int z = (int) c[2];
            double[] conv = DelayModel.distribution(c[0], c[1], z, 60);
            for (int k = 0; k <= 60; k++) {
                double f = DelayModel.pzFormula(c[0], c[1], z, k);
                assertClose(f, conv[k], 1e-12 + 1e-9 * f, "k = " + k);
            }
            assertClose(DelayModel.probabilityByFormula(c[0], c[1], z), DelayModel.probability(c[0], c[1], z),
                    1e-10, "P(z)");
        }
    }

    @Test("При D_H → 0 модель переходить у точну модель без затримки (від'ємний біноміальний розподіл)")
    public void zeroDelayLimit() {
        for (double q : new double[]{0.1, 0.25, 0.4}) {
            for (int z = 1; z <= 30; z += 7) {
                assertClose(DelayModel.probability(q, 0, z), DelayModel.probability(q, 1e-9, z), 1e-7,
                        "q = " + q + ", z = " + z);
            }
        }
    }

    @Test("Точна модель (D_H = 0) вимагає не менше підтверджень, ніж пуассонівська апроксимація Накамото")
    public void exactVsNakamoto() {
        for (double q = 0.10; q < 0.46; q += 0.05) {
            int exact = DelayModel.minConfirmations(q, 0, 1e-3, 100_000);
            int nakamoto = NakamotoModel.minConfirmations(q, 1e-3);
            assertTrue(exact >= nakamoto, String.format("q = %.2f: %d < %d", q, exact, nakamoto));
        }
    }

    @Test("Поріг безпеки: q* = 0,5 без затримки, p'_H(q*) = 1/2, атака успішна при q ≥ q*")
    public void securityThreshold() {
        assertClose(0.5, DelayModel.securityThreshold(0), 1e-12, "x = 0");
        for (double x : new double[]{0.1, 0.5, 1.0}) {
            double qs = DelayModel.securityThreshold(x);
            assertClose(0.5, DelayModel.pHPrime(qs, x), 1e-12, "p'_H(q*)");
            assertEquals(-1, DelayModel.minConfirmations(qs + 0.001, x, 1e-3, 1000), "q > q*");
            assertClose(1.0, DelayModel.probability(qs + 0.001, x, 50), 0, "P = 1 при q > q*");
        }
        assertTrue(DelayModel.securityThreshold(1.0) < DelayModel.securityThreshold(0.1), "поріг спадає з x");
    }

    @Test("Затримка поширення збільшує ймовірність атаки та потрібну кількість підтверджень")
    public void delayIncreasesRisk() {
        double prev = 0;
        for (double x : new double[]{0, 0.05, 0.1, 0.25, 0.5}) {
            double p = DelayModel.probability(0.25, x, 10);
            assertTrue(p > prev, "x = " + x);
            prev = p;
        }
        assertTrue(DelayModel.minConfirmations(0.25, 0.5, 1e-3, 100_000)
                > DelayModel.minConfirmations(0.25, 0, 1e-3, 100_000), "z зростає");
    }

    @Test("Двійковий пошук знаходить саме мінімальне z: P(z) < ε ≤ P(z − 1)")
    public void minConfirmationsIsMinimal() {
        double[][] cases = {{0.1, 0, 1e-3}, {0.3, 0.1, 1e-4}, {0.35, 0.5, 1e-5}, {0.45, 0.05, 1e-3}};
        for (double[] c : cases) {
            int z = DelayModel.minConfirmations(c[0], c[1], c[2], 100_000);
            assertTrue(DelayModel.probability(c[0], c[1], z) < c[2], "P(z) < ε");
            assertTrue(DelayModel.probability(c[0], c[1], z - 1) >= c[2], "P(z−1) ≥ ε");
        }
    }
}
