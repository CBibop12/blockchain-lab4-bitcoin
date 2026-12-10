package lab4;

/**
 * Модель Накамото: зловмисник із часткою хеш-потужності q намагається наздогнати
 * чесний ланцюг, що випередив його на z блоків підтвердження.
 *
 * <p>Прогрес зловмисника за час, поки чесні майнери знаходять z блоків, апроксимується
 * розподілом Пуассона з λ = z·q/p, а ймовірність коли-небудь наздогнати відставання
 * в m блоків дорівнює (q/p)^m (задача про розорення гравця). Ймовірність успіху
 * атаки подвійної витрати (формула (1)):
 * <pre>  P(z) = 1 − Σ_{k=0..z} λ^k e^{−λ} / k! · (1 − (q/p)^{z−k})</pre>
 */
public final class NakamotoModel {
    private NakamotoModel() {
    }

    /**
     * Ймовірність успіху атаки після z підтверджень — безпосередній переклад коду
     * з методичних вказівок (та з whitepaper Bitcoin, розділ 11).
     */
    public static double attackerSuccessProbability(double q, int z) {
        double p = 1.0 - q;
        if (q >= p) {
            return 1.0; // q_z = 1: більшість потужності — у зловмисника
        }
        double lambda = z * (q / p);
        double sum = 1.0;
        for (int k = 0; k <= z; k++) {
            double poisson = Math.exp(-lambda);
            for (int i = 1; i <= k; i++) {
                poisson *= lambda / i;
            }
            sum -= poisson * (1 - Math.pow(q / p, z - k));
        }
        return sum;
    }

    /**
     * Та сама формула (1) у стійкому до округлень вигляді. Оскільки Σ_k π_k = 1,
     * <pre>  P(z) = Σ_{k&gt;z} π_k + Σ_{k≤z} π_k·(q/p)^{z−k},</pre>
     * де π_k = λ^k e^{−λ}/k!. Усі доданки додатні, тож немає віднімання близьких
     * чисел і ймовірність обчислюється точно навіть для P ≪ 10⁻¹⁶; π_k рахуються
     * в логарифмах (немає антипереповнення e^{−λ} при λ &gt; 745).
     */
    public static double probability(double q, int z) {
        double p = 1.0 - q;
        if (q >= p) {
            return 1.0;
        }
        if (z == 0) {
            return 1.0;
        }
        double lambda = z * (q / p);
        double logLambda = Math.log(lambda);
        double logRatio = Math.log(q / p);
        double result = 0;
        for (int k = 0; ; k++) {
            double logPoisson = -lambda + k * logLambda - Mathx.logFactorial(k);
            if (k <= z) {
                result += Math.exp(logPoisson + (z - k) * logRatio);
            } else {
                double term = Math.exp(logPoisson);
                result += term;
                if (term < result * 1e-17 || term == 0) {
                    break;
                }
            }
        }
        return Math.min(1.0, result);
    }

    /**
     * Алгоритм з методичних вказівок: ітеративний перебір z, доки ймовірність атаки
     * не стане ≤ epsilon (у методичці epsilon = 0.001).
     */
    public static int minConfirmationsLiteral(double q, double epsilon) {
        double p = 1.0 - q;
        int z = 0;
        while (true) {
            double lambda = z * (q / p);
            double sum = 1.0;
            int i, k;
            for (k = 0; k <= z; k++) {
                double poisson = Math.exp(-lambda);
                for (i = 1; i <= k; i++) {
                    poisson *= lambda / i;
                }
                sum -= poisson * (1 - Math.pow(q / p, z - k));
            }
            if (Math.abs(sum) > epsilon) {
                z++;
            } else {
                return z;
            }
        }
    }

    /**
     * Мінімальна кількість підтверджень z, за якої P(z) &lt; epsilon.
     *
     * @return z або −1, якщо q ≥ 0.5 (атака успішна за будь-якого z)
     */
    public static int minConfirmations(double q, double epsilon) {
        if (q >= 0.5) {
            return -1;
        }
        int z = 0;
        while (probability(q, z) >= epsilon) {
            z++;
        }
        return z;
    }
}
