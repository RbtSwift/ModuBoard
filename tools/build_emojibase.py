#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Gera o índice offline de emojis do ModuBoard a partir do Emojibase.

Baixa os dados oficiais (https://github.com/milesj/emojibase, pacote `emojibase-data`)
em português e inglês, mescla labels, tags e shortcodes e escreve um JSON compacto em
`app/src/main/assets/emojibase/emojibase.json`.

Uso:  python3 tools/build_emojibase.py [versão]
"""

from __future__ import annotations

import json
import os
import sys
import unicodedata
import urllib.request

VERSION = sys.argv[1] if len(sys.argv) > 1 else "18.0.0"
BASE = f"https://cdn.jsdelivr.net/npm/emojibase-data@{VERSION}"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "src", "main", "assets", "emojibase", "emojibase.json")

GROUP_NAMES = [
    "Rostos e Emoções",
    "Pessoas e Corpo",
    "Componentes",
    "Animais e Natureza",
    "Comidas e Bebidas",
    "Viagens e Lugares",
    "Atividades",
    "Objetos",
    "Símbolos",
    "Bandeiras",
]

SKIN_EMOJI = ["🏻", "🏼", "🏽", "🏾", "🏿"]

# Palavras comuns em PT-BR que não aparecem nas tags oficiais do CLDR/Emojibase.
EXTRA_TOKENS = {
    "1F602": ["risada", "gargalhada", "rir"],
    "1F525": ["fogo", "chama"],
    "2764": ["coracao", "amor"],
    "1F60D": ["amor", "paixao"],
    "1F622": ["tristeza", "chorar"],
    "1F621": ["raiva", "bravo", "irritado"],
    "1F44D": ["joinha", "curtir"],
    "1F64F": ["obrigado", "oracao"],
    "26BD": ["futebol", "bola"],
    "1F3B5": ["musica"],
    "1F436": ["cachorro", "cao"],
    "1F431": ["gato", "gatinho"],
    "1F354": ["hamburguer", "lanche"],
    "1F355": ["pizza"],
    "1F4B0": ["dinheiro", "grana"],
    "1F680": ["foguete"],
    "1F389": ["festa", "comemoracao"],
    "1F4F1": ["celular", "telefone"],
}


def fetch(path: str):
    url = f"{BASE}/{path}"
    with urllib.request.urlopen(url, timeout=120) as resp:
        return json.load(resp)


def normalize(text: str) -> str:
    """Minúsculas sem acentos, para busca PT-BR/EN normalizada."""
    decomposed = unicodedata.normalize("NFD", text.lower())
    return "".join(c for c in decomposed if unicodedata.category(c) != "Mn").strip()


def main() -> None:
    pt = fetch("pt/compact.json")
    en = fetch("en/compact.json")
    data = fetch("en/data.json")
    shortcodes = fetch("en/shortcodes/emojibase.json")

    pt_by_hex = {item["hexcode"]: item for item in pt}
    skins_by_hex = {item["hexcode"]: item.get("skins") or [] for item in data}

    emojis = []
    for item in en:
        hexcode = item["hexcode"]
        if "group" not in item:
            # bandeiras regionais isoladas (indicadores) não são emojis utilizáveis
            continue
        pt_item = pt_by_hex.get(hexcode, {})
        tokens: list[str] = []

        def add(values):
            for value in values:
                value = (value or "").strip()
                if not value or len(value) > 32:
                    continue
                norm = normalize(value)
                if norm and norm not in tokens:
                    tokens.append(norm)

        add([pt_item.get("label", "")])
        add([item.get("label", "")])
        add((pt_item.get("tags") or [])[:10])
        add((item.get("tags") or [])[:10])
        codes = shortcodes.get(hexcode) or []
        if isinstance(codes, str):
            codes = [codes]
        add([c.replace("_", " ").replace("-", " ") for c in codes[:6]])
        add(EXTRA_TOKENS.get(hexcode, []))

        entry = {
            "e": item.get("emoji") or item.get("unicode"),
            "h": hexcode,
            "pt": pt_item.get("label") or item.get("label", ""),
            "en": item.get("label", ""),
            "t": " ".join(tokens),
            "g": item["group"],
        }
        variants = [skin["emoji"] for skin in skins_by_hex.get(hexcode, []) if skin.get("emoji")]
        if variants:
            entry["k"] = variants[: len(SKIN_EMOJI)]
        emojis.append(entry)

    payload = {
        "source": f"Emojibase {VERSION}",
        "groups": GROUP_NAMES,
        "emojis": emojis,
    }
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as fh:
        json.dump(payload, fh, ensure_ascii=False, separators=(",", ":"))
    size = os.path.getsize(OUT)
    print(f"{len(emojis)} emojis -> {OUT} ({size / 1024:.0f} KB)")


if __name__ == "__main__":
    main()
