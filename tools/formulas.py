"""Формули звіту ЛР4: рендеринг mathtext у PNG (шрифт STIX, близький до Times New Roman)."""

from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt

OUT = Path(__file__).resolve().parent.parent / "figures" / "eq"
plt.rcParams["mathtext.fontset"] = "stix"

FORMULAS = {
    "nakamoto": r"$P(z) = 1 - \sum_{k=0}^{z} \frac{\lambda^k e^{-\lambda}}{k!}\left(1 - \left(\frac{q}{p}\right)^{z-k}\right),"
                r"\quad \lambda = z\,\frac{q}{p}$",
    "qz": r"$q_z = 1 \;\; (p \leq q), \qquad q_z = \left(\frac{q}{p}\right)^{z} \;\; (p > q)$",
    "stable": r"$P(z) = \sum_{k=z+1}^{\infty} \pi_k + \sum_{k=0}^{z} \pi_k \left(\frac{q}{p}\right)^{z-k},"
              r"\quad \pi_k = \frac{\lambda^k e^{-\lambda}}{k!}$",
    "ph": r"$p_H = \frac{\alpha_H}{\alpha_H + \alpha_M}, \quad p_M = \frac{\alpha_M}{\alpha_H + \alpha_M}$",
    "pprime": r"$p_M^{\prime} = 1 - e^{-\alpha_M D_H}\, p_H, \quad p_H^{\prime} = e^{-\alpha_M D_H}\, p_H$",
    "pzk": r"$P_z(k) = \frac{p_H^{\,z}}{(z-1)!} \cdot \frac{e^{-\alpha_M z D_H} (\alpha_M z D_H)^k}{k!} \cdot "
           r"\sum_{i=0}^{k} \frac{(z+i-1)!\; C_k^i}{(\alpha z D_H)^i}$",
    "conv": r"$P_z(k) = \sum_{j=0}^{k} \frac{e^{-\mu}\mu^j}{j!} \cdot C_{z+k-j-1}^{\,k-j}\, p_H^{\,z}\, p_M^{\,k-j},"
            r"\quad \mu = \alpha_M z D_H$",
    "delay": r"$P(z) = 1 - \sum_{k=0}^{z} P_z(k)\left(1 - \left(\frac{p_M^{\prime}}{p_H^{\prime}}\right)^{z-k}\right)$",
    "threshold": r"$(1 - q^*)\, e^{-q^* x} = \frac{1}{2}, \quad x = \alpha D_H$",
}


def render(name: str, tex: str, size: float = 15):
    fig = plt.figure(figsize=(0.01, 0.01))
    fig.text(0, 0, tex, fontsize=size)
    OUT.mkdir(parents=True, exist_ok=True)
    fig.savefig(OUT / f"{name}.png", dpi=300, bbox_inches="tight", pad_inches=0.03, transparent=False)
    plt.close(fig)


def main():
    for name, tex in FORMULAS.items():
        render(name, tex)
    print("Формули збережено у", OUT)


if __name__ == "__main__":
    main()
