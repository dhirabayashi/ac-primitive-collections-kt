#!/bin/sh
# SPDX-License-Identifier: CC0-1.0
# Bundles Main.kt and makes the library's load factor and hash follow the variables in Main.kt.
#   ./build.sh <output.kt>
set -eu
here=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
out=$1
"$here/../../../bundle" -p -o "$out" "$here/Main.kt"
# Each rewrite must apply exactly once, or the measurement would not be of what it says.
rewrite() {
  count=$(grep -c -F -- "$1" "$out" || true)
  if [ "$count" != 1 ]; then echo "expected one line with: $1 (found $count)" >&2; exit 1; fi
  perl -pi -e "s/\Q$1\E/$2/" "$out"
}
rewrite 'private const val HASH_LOAD_EIGHTHS: Int = 4' 'private val HASH_LOAD_EIGHTHS: Int get() = experimentLoadEighths'
rewrite 'internal fun hashSlot(bits: Long, salt: Long, mask: Int): Int {' 'internal fun hashSlot(bits: Long, salt: Long, mask: Int): Int {\n    if (experimentHash == 1) return fibonacciSlot(bits, salt, mask)'
