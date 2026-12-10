#!/usr/bin/env bash
# Copia para site/ as telas (geradas pelos testes de screenshot), as fontes e o logo do app, sem duplicá-los no git.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p site/imagens site/fontes
telas=app/src/test/screenshots
cp "$telas/inicio_escuro.png" site/imagens/inicio.png
cp "$telas/regra_503020.png" site/imagens/regra.png
cp "$telas/visao_geral_carregada.png" site/imagens/relatorios.png
cp "$telas/contas.png" site/imagens/contas.png
cp docs/imagens/logo.svg docs/imagens/compartilhar.png site/imagens/
cp app/src/main/res/font/dm_sans.ttf app/src/main/res/font/inter.ttf site/fontes/
