package lab4;

import java.util.SplittableRandom;

/**
 * Імітаційне моделювання атаки подвійної витрати (метод Монте-Карло) — незалежна
 * перевірка аналітичних формул.
 *
 * <p>Час нормовано: α_H = 1 − q, α_M = q, затримка поширення чесного блоку x = α·D_H.
 * <ol>
 *   <li>Фаза підтверджень: чесні майнери знаходять z блоків, кожен за час Exp(α_H) + x
 *       (майнінг + поширення). Зловмисник таємно майнить свій ланцюг без затримки:
 *       його блоки — пуассонівський потік з інтенсивністю α_M.</li>
 *   <li>Фаза наздоганяння: якщо зловмисник має k &lt; z блоків, далі відбувається
 *       послідовність «перегонів» (чесний блок — через Exp(α_H) + x, блок зловмисника —
 *       через Exp(α_M)); зловмисник виграє кожні перегони з імовірністю p'_M, переможець
 *       змінює відставання на ±1. Атака успішна, якщо відставання досягне нуля.
 *       Значення p'_M окремо перевіряється моделюванням перегонів ({@link #estimateRace}).</li>
 * </ol>
 */
public final class MonteCarlo {
    /**
     * Моделювання наздоганяння зупиняється, коли відставання d таке, що навіть
     * теоретичний шанс (p'_M/p'_H)^d менший за 10⁻⁹ — систематична похибка нехтовно мала.
     */
    static final double NEGLIGIBLE = 1e-9;

    private MonteCarlo() {
    }

    /** Результат: частка успішних атак і її стандартна похибка. */
    public static final class Estimate {
        public final double probability;
        public final double stdError;
        public final int trials;

        Estimate(int successes, int trials) {
            this.trials = trials;
            this.probability = (double) successes / trials;
            this.stdError = Math.sqrt(probability * (1 - probability) / trials);
        }
    }

    public static Estimate estimate(double q, double x, int z, int trials, long seed) {
        SplittableRandom rnd = new SplittableRandom(seed);
        double aH = 1 - q;
        double aM = q;
        double ratio = DelayModel.pMPrime(q, x) / DelayModel.pHPrime(q, x);
        int giveUp = ratio >= 1 ? Integer.MAX_VALUE
                : (int) Math.ceil(Math.log(NEGLIGIBLE) / Math.log(ratio));
        int successes = 0;
        for (int t = 0; t < trials; t++) {
            if (attackSucceeds(rnd, aH, aM, x, z, giveUp, DelayModel.pMPrime(q, x))) {
                successes++;
            }
        }
        return new Estimate(successes, trials);
    }

    static boolean attackSucceeds(SplittableRandom rnd, double aH, double aM, double x, int z, int giveUp,
                                  double pMPrime) {
        // фаза 1: час, за який чесні майнери знаходять і поширюють z блоків
        double honestTime = 0;
        for (int j = 0; j < z; j++) {
            honestTime += exponential(rnd, aH) + x;
        }
        int k = 0;
        double attackerTime = exponential(rnd, aM);
        while (attackerTime < honestTime) {
            k++;
            attackerTime += exponential(rnd, aM);
        }
        int deficit = z - k;
        // фаза 2: наздоганяння — кожні «перегони» зловмисник виграє з імовірністю p'_M
        while (deficit > 0 && deficit < giveUp) {
            deficit += rnd.nextDouble() < pMPrime ? -1 : 1;
        }
        return deficit <= 0;
    }

    /**
     * Одні «перегони»: чесний блок з'являється через Exp(α_H) + x, блок зловмисника —
     * через Exp(α_M). Повертає true, якщо зловмисник перший. Частота таких подій
     * оцінює p'_M із формули (3).
     */
    static boolean attackerWinsRace(SplittableRandom rnd, double aH, double aM, double x) {
        return exponential(rnd, aM) < exponential(rnd, aH) + x;
    }

    /** Оцінка p'_M моделюванням перегонів (перевірка формули (3)). */
    public static Estimate estimateRace(double q, double x, int trials, long seed) {
        SplittableRandom rnd = new SplittableRandom(seed);
        int wins = 0;
        for (int t = 0; t < trials; t++) {
            if (attackerWinsRace(rnd, 1 - q, q, x)) {
                wins++;
            }
        }
        return new Estimate(wins, trials);
    }

    private static double exponential(SplittableRandom rnd, double rate) {
        return -Math.log(1 - rnd.nextDouble()) / rate;
    }
}
