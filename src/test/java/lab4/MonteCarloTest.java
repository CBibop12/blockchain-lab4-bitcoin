package lab4;

import static lab4.TestRunner.assertTrue;

import lab4.TestRunner.Test;

/** Імітаційне моделювання підтверджує аналітичні формули. */
public class MonteCarloTest {

    private void check(double q, double x, int z, double formula) {
        MonteCarlo.Estimate e = MonteCarlo.estimate(q, x, z, 200_000, 42);
        double diff = Math.abs(e.probability - formula);
        assertTrue(diff <= 4 * e.stdError + 1e-4, String.format(
                "q = %.2f, x = %.2f, z = %d: формула %.5f, моделювання %.5f ± %.5f", q, x, z, formula,
                e.probability, e.stdError));
    }

    @Test("Моделювання перегонів підтверджує формулу (3): частота перемог зловмисника = p'_M")
    public void raceMatchesPMPrime() {
        for (double[] c : new double[][]{{0.1, 0}, {0.3, 0.5}, {0.25, 1.0}, {0.45, 0.1}}) {
            MonteCarlo.Estimate e = MonteCarlo.estimateRace(c[0], c[1], 400_000, 7);
            double expected = DelayModel.pMPrime(c[0], c[1]);
            assertTrue(Math.abs(e.probability - expected) <= 4 * e.stdError,
                    String.format("q = %.2f, x = %.2f: p'_M = %.5f, моделювання %.5f", c[0], c[1], expected, e.probability));
        }
    }

    @Test("Без затримки моделювання збігається з точною моделлю (D_H = 0)")
    public void zeroDelay() {
        check(0.1, 0, 2, DelayModel.probability(0.1, 0, 2));
        check(0.3, 0, 5, DelayModel.probability(0.3, 0, 5));
    }

    @Test("З затримкою моделювання збігається з формулою (4)")
    public void withDelay() {
        check(0.2, 0.5, 3, DelayModel.probability(0.2, 0.5, 3));
        check(0.3, 0.25, 6, DelayModel.probability(0.3, 0.25, 6));
        check(0.15, 1.0, 4, DelayModel.probability(0.15, 1.0, 4));
    }
}
