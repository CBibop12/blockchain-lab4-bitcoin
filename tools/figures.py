"""Графіки для звіту ЛР4 (дані — CSV з ./run.sh calc data)."""

from __future__ import annotations

import csv
from collections import defaultdict
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.lines import Line2D
from matplotlib.ticker import FuncFormatter

ROOT = Path(__file__).resolve().parent.parent
FIG, DATA = ROOT / "figures", ROOT / "data"

BLUE, ORANGE = "#257de0", "#f47230"
SEQ = ["#84b9f3", "#519ced", "#257de0", "#1b64be", "#0f4a96", "#0e3d7e"]  # синя послідовна шкала
GREY, GRID = "#b4b4b4", "#e6e6e6"
TEXT, TEXT2 = "#191919", "#666666"
BLUE_BG, ORANGE_BG = "#e8f1fc", "#fdeee6"
NODES = 20

plt.rcParams["font.family"] = "DejaVu Sans"


def read(name):
    with open(DATA / name, encoding="utf-8") as f:
        return list(csv.DictReader(f))


def comma(v, fmt="{:g}"):
    return fmt.format(v).replace(".", ",")


def style(ax, logy=False):
    for s in ("top", "right"):
        ax.spines[s].set_visible(False)
    for s in ("left", "bottom"):
        ax.spines[s].set_color(GREY)
    ax.tick_params(colors=TEXT2, labelsize=9)
    ax.grid(True, color=GRID, linewidth=0.6, which="major")
    ax.set_axisbelow(True)
    if logy:
        ax.set_yscale("log")


def q_axis(ax, qs):
    ax.set_xticks(qs)
    ax.set_xticklabels([f"{comma(q, '{:.2f}')}\n{round(q * NODES)} з {NODES}" for q in qs])
    ax.set_xlabel(f"Частка хеш-потужності зловмисника q  (кількість зловмисних вузлів з {NODES} рівних)",
                  color=TEXT, fontsize=10)


def int_log_ticks(ax, ticks):
    ax.set_yticks(ticks)
    ax.set_yticklabels([str(t) for t in ticks])
    ax.minorticks_off()


def end_label(ax, x, y, text, color, dy=0):
    ax.annotate(text, (x, y), xytext=(6, dy), textcoords="offset points", va="center", fontsize=9, color=TEXT)
    ax.plot([], [], color=color)


# --------------------------------------------------------------------------- 1. модель Накамото

def nakamoto_min_z():
    rows = read("nakamoto_min_z.csv")
    by = defaultdict(list)
    for r in rows:
        by[r["eps"]].append((float(r["q"]), int(r["z"])))
    fig, ax = plt.subplots(figsize=(10, 5.6), dpi=200)
    style(ax, logy=True)
    colors = {"1e-03": SEQ[1], "1e-04": SEQ[3], "1e-05": SEQ[5]}
    labels = {"1e-03": "P < 10⁻³", "1e-04": "P < 10⁻⁴", "1e-05": "P < 10⁻⁵"}
    qs = None
    for eps in ("1e-03", "1e-04", "1e-05"):
        pts = by[eps]
        qs = [q for q, _ in pts]
        zs = [z for _, z in pts]
        ax.plot(qs, zs, color=colors[eps], linewidth=2, marker="o", markersize=6, markeredgecolor="white",
                markeredgewidth=1.5, label=labels[eps], zorder=3)
        ax.annotate(f"{labels[eps]}: z = {zs[-1]}", (qs[-1], zs[-1]), xytext=(8, 0), textcoords="offset points",
                    va="center", fontsize=9, color=TEXT)
    for q, z in by["1e-03"]:
        ax.annotate(str(z), (q, z), xytext=(0, -14), textcoords="offset points", ha="center", fontsize=8,
                    color=TEXT2)
    int_log_ticks(ax, [5, 10, 20, 50, 100, 200, 500])
    ax.set_xlim(0.08, 0.53)
    q_axis(ax, qs)
    ax.set_ylabel("Мінімальна кількість блоків підтвердження z (лог. шкала)", color=TEXT, fontsize=10)
    ax.legend(loc="upper left", frameon=False, fontsize=9, labelcolor=TEXT)
    fig.tight_layout()
    fig.savefig(FIG / "nakamoto_min_z.png")
    plt.close(fig)


def nakamoto_curves():
    rows = read("nakamoto_curves.csv")
    by = defaultdict(list)
    for r in rows:
        by[float(r["q"])].append((int(r["z"]), float(r["p"])))
    show = [0.10, 0.20, 0.30, 0.40, 0.45]
    fig, ax = plt.subplots(figsize=(10, 5.2), dpi=200)
    style(ax, logy=True)
    for eps, lab in ((1e-3, "10⁻³"), (1e-4, "10⁻⁴"), (1e-5, "10⁻⁵")):
        ax.axhline(eps, color=GREY, linewidth=1, linestyle=(0, (4, 3)), zorder=1)
        ax.text(121, eps, lab, va="center", fontsize=8.5, color=TEXT2)
    for i, q in enumerate(show):
        pts = [(z, p) for z, p in by[q] if p > 1e-9]
        zs, ps = zip(*pts)
        color = SEQ[i + 1]
        ax.plot(zs, ps, color=color, linewidth=2, zorder=3)
        if zs[-1] < 120:
            ax.annotate(f"q = {comma(q, '{:.2f}')}", (zs[-1], ps[-1]), xytext=(5, 2), textcoords="offset points",
                        ha="left", va="bottom", fontsize=9, color=TEXT)
        else:
            ax.annotate(f"q = {comma(q, '{:.2f}')}", (zs[-1], ps[-1]), xytext=(-4, 8), textcoords="offset points",
                        ha="right", fontsize=9, color=TEXT)
    ax.set_xlim(0, 126)
    ax.set_ylim(1e-9, 1.5)
    ax.set_xlabel("Кількість блоків підтвердження z", color=TEXT, fontsize=10)
    ax.set_ylabel("Ймовірність успіху атаки P(z) (лог. шкала)", color=TEXT, fontsize=10)
    handles = [Line2D([], [], color=SEQ[i + 1], linewidth=2, label=f"q = {comma(q, '{:.2f}')}")
               for i, q in enumerate(show)]
    ax.legend(handles=handles, loc="lower right", bbox_to_anchor=(0.97, 0.04), frameon=False, fontsize=9,
              labelcolor=TEXT)
    fig.tight_layout()
    fig.savefig(FIG / "nakamoto_curves.png")
    plt.close(fig)


# --------------------------------------------------------------------------- 2. точна модель

def exact_vs_nakamoto():
    rows = [r for r in read("exact_min_z.csv") if r["eps"] == "1e-03"]
    qs = [float(r["q"]) for r in rows]
    zn = [int(r["z_nakamoto"]) for r in rows]
    ze = [int(r["z_exact"]) for r in rows]
    fig, ax = plt.subplots(figsize=(10, 5.0), dpi=200)
    style(ax, logy=True)
    for zs, color, label in ((zn, BLUE, "модель Накамото (апроксимація Пуассона)"),
                             (ze, ORANGE, "точна модель (від'ємний біноміальний розподіл)")):
        ax.plot(qs, zs, color=color, linewidth=2, marker="o", markersize=6, markeredgecolor="white",
                markeredgewidth=1.5, label=label, zorder=3)
    for q, a, b in zip(qs, zn, ze):
        ax.annotate(str(a), (q, a), xytext=(0, -14), textcoords="offset points", ha="center", fontsize=8, color=TEXT2)
        ax.annotate(str(b), (q, b), xytext=(0, 8), textcoords="offset points", ha="center", fontsize=8, color=TEXT)
    int_log_ticks(ax, [5, 10, 20, 50, 100, 200, 500])
    q_axis(ax, qs)
    ax.set_ylabel("Мінімальне z для P < 10⁻³ (лог. шкала)", color=TEXT, fontsize=10)
    ax.legend(loc="upper left", frameon=False, fontsize=9, labelcolor=TEXT)
    fig.tight_layout()
    fig.savefig(FIG / "exact_vs_nakamoto.png")
    plt.close(fig)


# --------------------------------------------------------------------------- 3. модель із затримкою

def threshold_curve():
    rows = read("threshold_curve.csv")
    xs = [float(r["x"]) for r in rows]
    qs = [float(r["q_star"]) for r in rows]
    fig, ax = plt.subplots(figsize=(10, 4.8), dpi=200)
    style(ax)
    ax.fill_between(xs, qs, 0.52, color=ORANGE_BG, zorder=0)
    ax.fill_between(xs, 0, qs, color=BLUE_BG, zorder=0)
    ax.plot(xs, qs, color=BLUE, linewidth=2, zorder=3)
    for x in (0, 0.05, 0.1, 0.25, 0.5, 1.0):
        q = next(v for u, v in zip(xs, qs) if abs(u - x) < 1e-9)
        ax.scatter([x], [q], s=42, color=BLUE, edgecolors="white", linewidths=1.5, zorder=4)
        ax.annotate(comma(q, "{:.3f}"), (x, q), xytext=(6, 6), textcoords="offset points", fontsize=8.5, color=TEXT)
    ax.text(1.35, 0.47, r"$p'_M \geq p'_H$: атака успішна за будь-якого z", fontsize=10, color=TEXT, ha="center")
    ax.text(0.55, 0.2, r"$p'_M < p'_H$: ймовірність атаки → 0 зі зростанням z", fontsize=10, color=TEXT,
            ha="center")
    ax.xaxis.set_major_formatter(FuncFormatter(lambda v, _: f"{v:.2f}".replace(".", ",")))
    ax.yaxis.set_major_formatter(FuncFormatter(lambda v, _: f"{v:.2f}".replace(".", ",")))
    ax.set_xlim(0, 2)
    ax.set_ylim(0.15, 0.52)
    ax.set_xlabel(r"Затримка поширення блоку $x = \alpha D_H$ (частка середнього інтервалу між блоками)",
                  color=TEXT, fontsize=10)
    ax.set_ylabel("Поріг безпеки q*", color=TEXT, fontsize=10)
    sec = ax.secondary_xaxis("top", functions=(lambda v: v * 600, lambda v: v / 600))
    sec.set_xlabel(r"$D_H$ для Bitcoin (середній інтервал 600 с), с", color=TEXT2, fontsize=9)
    sec.tick_params(colors=TEXT2, labelsize=8.5)
    sec.spines["top"].set_color(GREY)
    fig.tight_layout()
    fig.savefig(FIG / "threshold.png")
    plt.close(fig)


def delay_min_z():
    rows = [r for r in read("delay_min_z.csv") if r["eps"] == "1e-03"]
    by = defaultdict(list)
    for r in rows:
        by[float(r["x"])].append((float(r["q"]), int(r["z"])))
    fig, ax = plt.subplots(figsize=(10, 5.8), dpi=200)
    style(ax, logy=True)
    qs_all = sorted({float(r["q"]) for r in rows})
    for i, x in enumerate(sorted(by)):
        pts = [(q, z) for q, z in by[x] if 0 < z < 10 ** 6]
        qs, zs = zip(*pts)
        ax.plot(qs, zs, color=SEQ[i], linewidth=2, marker="o", markersize=5.5, markeredgecolor="white",
                markeredgewidth=1.2, zorder=3 + i)
        early = qs[-1] < 0.44
        ax.annotate(f"x = {comma(x)}: {zs[-1]}", (qs[-1], zs[-1]), xytext=(-6, 9) if early else (7, 0),
                    textcoords="offset points", ha="right" if early else "left", va="center", fontsize=8.5,
                    color=TEXT)
    int_log_ticks(ax, [5, 10, 20, 50, 100, 200, 500, 1000])
    ax.set_xlim(0.08, 0.53)
    q_axis(ax, qs_all)
    ax.set_ylabel("Мінімальне z для P < 10⁻³ (лог. шкала)", color=TEXT, fontsize=10)
    handles = [Line2D([], [], color=SEQ[i], linewidth=2, marker="o", markeredgecolor="white",
                      label=f"x = {comma(x)} ({x * 600:.0f} с для Bitcoin)") for i, x in enumerate(sorted(by))]
    ax.legend(handles=handles, loc="upper left", frameon=False, fontsize=9, labelcolor=TEXT)
    ax.text(0.53, 6, "лінія обривається, коли q ≥ q*(x)\n(атака успішна завжди)", ha="right", fontsize=8.5,
            color=TEXT2)
    fig.tight_layout()
    fig.savefig(FIG / "delay_min_z.png")
    plt.close(fig)


def delay_curves():
    rows = read("delay_curves.csv")
    by = defaultdict(list)
    for r in rows:
        by[float(r["x"])].append((int(r["z"]), float(r["p"])))
    fig, ax = plt.subplots(figsize=(10, 5.0), dpi=200)
    style(ax, logy=True)
    for eps, lab in ((1e-3, "10⁻³"), (1e-4, "10⁻⁴"), (1e-5, "10⁻⁵")):
        ax.axhline(eps, color=GREY, linewidth=1, linestyle=(0, (4, 3)), zorder=1)
        ax.text(121, eps, lab, va="center", fontsize=8.5, color=TEXT2)
    for i, x in enumerate(sorted(by)):
        zs, ps = zip(*by[x])
        ax.plot(zs, ps, color=SEQ[i], linewidth=2, zorder=3)
        if ps[-1] > 1e-7:
            ax.annotate(f"x = {comma(x)}", (zs[-1], ps[-1]), xytext=(-4, 12), textcoords="offset points",
                        ha="right", fontsize=8.5, color=TEXT)
    ax.set_xlim(0, 126)
    ax.set_ylim(1e-7, 1.5)
    ax.set_xlabel("Кількість блоків підтвердження z", color=TEXT, fontsize=10)
    ax.set_ylabel("Ймовірність успіху атаки P(z), q = 0,3 (лог. шкала)", color=TEXT, fontsize=10)
    handles = [Line2D([], [], color=SEQ[i], linewidth=2, label=f"x = {comma(x)}") for i, x in enumerate(sorted(by))]
    ax.legend(handles=handles, loc="upper center", bbox_to_anchor=(0.5, -0.13), frameon=False, fontsize=9,
              labelcolor=TEXT, ncol=6)
    fig.tight_layout()
    fig.savefig(FIG / "delay_curves.png")
    plt.close(fig)


def main():
    FIG.mkdir(exist_ok=True)
    nakamoto_min_z()
    nakamoto_curves()
    exact_vs_nakamoto()
    threshold_curve()
    delay_min_z()
    delay_curves()
    print("Рисунки збережено у", FIG)


if __name__ == "__main__":
    main()
