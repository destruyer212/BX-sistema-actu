#!/usr/bin/env bash
set -u

BASE_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRC_DIR="$BASE_DIR/src/main/resources/static/frontend/assets/js/deprecated"
DEST_DIR="$BASE_DIR/src/main/resources/static/frontend/assets/js"

files=(
  "Comprobantes.js"
  "FacturasBoletas.js"
  "InventarioProductos.js"
  "ListaClientes.js"
  "NotasCredito.js"
  "auth_guard.js"
  "calculos.js"
  "cobranza_form.js"
  "detalle.js"
  "estados.js"
  "factura_form.js"
  "listado_pedidos_logic.js"
  "listado_productos_logic.js"
  "movimiento_logic.js"
  "nota_pedido_form.js"
  "nota_pedido_modal.js"
  "nota_pedido_v2.js"
)

restored=0
skipped=0

for f in "${files[@]}"; do
  src="$SRC_DIR/$f"
  dest="$DEST_DIR/$f"
  if [ ! -e "$src" ]; then
    echo "skipped: $f (missing in deprecated)"
    skipped=$((skipped+1))
    continue
  fi
  if [ -e "$dest" ]; then
    echo "skipped: $f (already exists in destination)"
    skipped=$((skipped+1))
    continue
  fi
  mv "$src" "$dest"
  echo "restored: $f"
  restored=$((restored+1))
done

echo "restored: $restored"
echo "skipped: $skipped"
