package lab4;

import static lab4.TestRunner.assertClose;
import static lab4.TestRunner.assertEquals;
import static lab4.TestRunner.assertTrue;

import lab4.TestRunner.Test;

/** Модель Накамото: збіг із таблицями з whitepaper Bitcoin. */
public class NakamotoModelTest {
    static final double[] QS = {0.10, 0.15, 0.20, 0.25, 0.30, 0.35, 0.40, 0.45};

    @Test("P(z) для q = 0,1 збігається з таблицею whitepaper (z = 0…10)")
    public void whitepaperQ10() {
        double[] expected = {1.0, 0.2045873, 0.0509779, 0.0131722, 0.0034552, 0.0009137,
                0.0002428, 0.0000647, 0.0000173, 0.0000046, 0.0000012};
        for (int z = 0; z < expected.length; z++) {
            assertClose(expected[z], NakamotoModel.attackerSuccessProbability(0.1, z), 5e-8, "z = " + z);
        }
    }

    @Test("P(z) для q = 0,3 збігається з таблицею whitepaper (z = 0…50, крок 5)")
    public void whitepaperQ30() {
        double[] expected = {1.0, 0.1773523, 0.0416605, 0.0101008, 0.0024804, 0.0006132,
                0.0001522, 0.0000379, 0.0000095, 0.0000024, 0.0000006};
        for (int i = 0; i < expected.length; i++) {
            assertClose(expected[i], NakamotoModel.attackerSuccessProbability(0.3, 5 * i), 5e-8, "z = " + 5 * i);
        }
    }

    @Test("Мінімальне z для P < 0,1 % збігається з whitepaper: 5, 8, 11, 15, 24, 41, 89, 340")
    public void whitepaperMinZ() {
        int[] expected = {5, 8, 11, 15, 24, 41, 89, 340};
        for (int i = 0; i < QS.length; i++) {
            assertEquals(expected[i], NakamotoModel.minConfirmations(QS[i], 0.001), "q = " + QS[i]);
        }
    }

    @Test("Алгоритм з методички і логарифмічна реалізація дають однакові z для порогів 1e-3, 1e-4, 1e-5")
    public void literalMatchesLogVersion() {
        for (double eps : new double[]{1e-3, 1e-4, 1e-5}) {
            for (double q : QS) {
                assertEquals(NakamotoModel.minConfirmationsLiteral(q, eps), NakamotoModel.minConfirmations(q, eps),
                        "q = " + q + ", eps = " + eps);
            }
        }
    }

    @Test("Логарифмічна реалізація не втрачає точності: збіг з прямою формулою до z = 300")
    public void logVersionAccuracy() {
        for (double q : QS) {
            for (int z = 0; z <= 300; z += 25) {
                double a = NakamotoModel.attackerSuccessProbability(q, z);
                double b = NakamotoModel.probability(q, z);
                assertClose(a, b, 1e-12 + 1e-9 * a, "q = " + q + ", z = " + z);
            }
        }
    }

    @Test("P(z) спадає зі зростанням z і зростає зі зростанням q; при q ≥ 0,5 атака успішна завжди")
    public void monotonicity() {
        for (double q : QS) {
            double prev = 1.1;
            for (int z = 0; z <= 200; z++) {
                double p = NakamotoModel.probability(q, z);
                assertTrue(p <= prev + 1e-15, "спадання за z, q = " + q + ", z = " + z);
                prev = p;
            }
        }
        for (int z = 1; z <= 50; z++) {
            assertTrue(NakamotoModel.probability(0.2, z) < NakamotoModel.probability(0.3, z), "зростання за q");
        }
        assertClose(1.0, NakamotoModel.probability(0.5, 100), 0, "q = 0,5");
        assertEquals(-1, NakamotoModel.minConfirmations(0.5, 1e-3), "z не існує");
    }
}
