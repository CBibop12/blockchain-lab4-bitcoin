package lab4;

/**
 * Модель атаки подвійної витрати з ненульовою затримкою поширення блоків
 * (Kovalchuk, Rodinko, Oliynykov et al., 2020–2022).
 *
 * <p>Час нормовано так, що загальна інтенсивність генерації блоків α = α_H + α_M = 1,
 * тобто одиниця часу — середній інтервал між блоками мережі. Тоді α_H = p_H = 1 − q,
 * α_M = p_M = q, а затримка задається безрозмірною величиною x = α·D_H
 * (частка середнього інтервалу між блоками). Для зловмисника D_M = 0.
 *
 * <ul>
 *   <li>p'_H = e^{−α_M D_H} · p_H, p'_M = 1 − p'_H (формула (3));</li>
 *   <li>P_z(k) — ймовірність того, що зловмисник знайде k блоків, поки чесні майнери
 *       знаходять і поширюють z блоків;</li>
 *   <li>P(z) = 1, якщо p'_M ≥ p'_H, інакше 1 − Σ_{k=0..z} P_z(k)·(1 − (p'_M/p'_H)^{z−k})
 *       (формула (4)).</li>
 * </ul>
 *
 * <p>Виведення P_z(k): z чесних блоків потребують часу T = z·D_H + G, де G має гамма-розподіл
 * Gamma(z, α_H); кількість блоків зловмисника за час T — Пуассонова з параметром α_M·T.
 * Інтегрування дає
 * <pre>  P_z(k) = p_H^z/(z−1)! · e^{−α_M zD_H}(α_M zD_H)^k/k! · Σ_{i=0..k} (z+i−1)!·C(k,i) / (α zD_H)^i,</pre>
 * що еквівалентно згортці Пуассонового розподілу Poisson(α_M·zD_H) (блоки зловмисника,
 * знайдені за сумарний час поширення) і від'ємного біноміального NB(z, p_H)
 * (блоки зловмисника, знайдені за час майнінгу). При D_H → 0 залишається NB(z, p_H).
 */
public final class DelayModel {
    private DelayModel() {
    }

    /** p'_H — чесні майнери знайдуть і поширять блок раніше, ніж зловмисник знайде свій. */
    public static double pHPrime(double q, double x) {
        return Math.exp(-q * x) * (1 - q);
    }

    public static double pMPrime(double q, double x) {
        return 1 - pHPrime(q, x);
    }

    /**
     * Поріг безпеки: найменша частка зловмисника q*, за якої p'_M ≥ p'_H, тобто атака
     * успішна з імовірністю 1. Розв'язок рівняння (1 − q)·e^{−q·x} = 1/2 методом бісекції.
     */
    public static double securityThreshold(double x) {
        double lo = 0;
        double hi = 0.5;
        for (int it = 0; it < 100; it++) {
            double mid = (lo + hi) / 2;
            if (pHPrime(mid, x) > 0.5) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return (lo + hi) / 2;
    }

    /**
     * ln P_z(k) безпосередньо за формулою з методичних вказівок (у логарифмах,
     * щоб уникнути переповнення факторіалів і степенів).
     */
    public static double logPzFormula(double q, double x, int z, int k) {
        double pH = 1 - q;
        if (x == 0) {
            return Mathx.logChoose(z + k - 1, k) + z * Math.log(pH) + k * Math.log(q);
        }
        double zx = z * x;                 // α·z·D_H
        double qzx = q * zx;               // α_M·z·D_H
        double inner = Double.NEGATIVE_INFINITY;
        for (int i = 0; i <= k; i++) {
            inner = Mathx.logSumExp(inner,
                    Mathx.logChoose(k, i) + Mathx.logFactorial(z + i - 1) - i * Math.log(zx));
        }
        return z * Math.log(pH) - Mathx.logFactorial(z - 1)
                - qzx + k * Math.log(qzx) - Mathx.logFactorial(k) + inner;
    }

    public static double pzFormula(double q, double x, int z, int k) {
        return Math.exp(logPzFormula(q, x, z, k));
    }

    /**
     * Розподіл P_z(0..kMax) через згортку Poisson(q·z·x) * NB(z, 1 − q) — та сама величина,
     * що й у формулі, але обчислюється за O(kMax²) простих множень.
     */
    public static double[] distribution(double q, double x, int z, int kMax) {
        double logQ = Math.log(q);
        double zLogPH = z * Math.log(1 - q);
        double[] nb = new double[kMax + 1];
        for (int m = 0; m <= kMax; m++) {
            nb[m] = Math.exp(Mathx.logChoose(z + m - 1, m) + zLogPH + m * logQ);
        }
        double mu = q * z * x;
        if (mu == 0) {
            return nb;
        }
        double logMu = Math.log(mu);
        double[] poisson = new double[kMax + 1];
        for (int j = 0; j <= kMax; j++) {
            poisson[j] = Math.exp(-mu + j * logMu - Mathx.logFactorial(j));
        }
        double[] out = new double[kMax + 1];
        for (int j = 0; j <= kMax; j++) {
            double pj = poisson[j];
            if (pj == 0) {
                continue;
            }
            for (int k = j; k <= kMax; k++) {
                out[k] += pj * nb[k - j];
            }
        }
        return out;
    }

    /**
     * Ймовірність успіху атаки подвійної витрати після z підтверджень (формула (4)),
     * обчислена у стійкому вигляді P(z) = Σ_{k&gt;z} P_z(k) + Σ_{k≤z} P_z(k)·(p'_M/p'_H)^{z−k}
     * (усі доданки додатні; хвіст Σ_{k&gt;z} підсумовується до k = 2z + 100, далі він зникомо малий).
     */
    public static double probability(double q, double x, int z) {
        if (z == 0) {
            return 1.0;
        }
        double pHp = pHPrime(q, x);
        double pMp = 1 - pHp;
        if (pMp >= pHp) {
            return 1.0;
        }
        double logRatio = Math.log(pMp / pHp);
        int kMax = 2 * z + 100;
        double[] pz = distribution(q, x, z, kMax);
        double result = 0;
        for (int k = 0; k <= kMax; k++) {
            result += k <= z ? pz[k] * Math.exp((z - k) * logRatio) : pz[k];
        }
        return Math.min(1.0, result);
    }

    /** Те саме, але P_z(k) обчислюється безпосередньо за формулою (повільніше; для перевірки). */
    public static double probabilityByFormula(double q, double x, int z) {
        if (z == 0) {
            return 1.0;
        }
        double pHp = pHPrime(q, x);
        double pMp = 1 - pHp;
        if (pMp >= pHp) {
            return 1.0;
        }
        double ratio = pMp / pHp;
        double sum = 0;
        for (int k = 0; k <= z; k++) {
            sum += pzFormula(q, x, z, k) * (1 - Math.pow(ratio, z - k));
        }
        return Math.max(0.0, 1 - sum);
    }

    /**
     * Мінімальна кількість підтверджень z, за якої P(z) &lt; epsilon. P(z) спадає за z,
     * тому межу знаходимо подвоєнням, а точне значення — двійковим пошуком.
     *
     * @return z; −1, якщо q ≥ q* (атака успішна завжди); Integer.MAX_VALUE, якщо z &gt; zMax
     */
    public static int minConfirmations(double q, double x, double epsilon, int zMax) {
        if (pMPrime(q, x) >= pHPrime(q, x)) {
            return -1;
        }
        int hi = 1;
        while (probability(q, x, hi) >= epsilon) {
            if (hi >= zMax) {
                return Integer.MAX_VALUE;
            }
            hi = Math.min(zMax, hi * 2);
        }
        int lo = hi / 2; // P(lo) ≥ epsilon (або lo = 0)
        while (hi - lo > 1) {
            int mid = (lo + hi) >>> 1;
            if (probability(q, x, mid) < epsilon) {
                hi = mid;
            } else {
                lo = mid;
            }
        }
        return hi;
    }
}
