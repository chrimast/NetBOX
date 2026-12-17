#!/bin/sh
# 下载并校验 app/libs/libbox.aar。
# 来源与哈希写在 app/libs/libbox.pin（两行：URL、SHA-256），AAR 由私有仓库 SingBoxOverlay 构建，
# 发布到本仓的公开 Release 后在这里取，不需要任何令牌。
# 用法: sh scripts/fetch-libbox.sh
#   已有 app/libs/libbox.aar 且哈希一致时不重复下载；哈希不一致一律失败。
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
PIN="$ROOT/app/libs/libbox.pin"
OUT="$ROOT/app/libs/libbox.aar"

[ -f "$PIN" ] || { echo "missing $PIN" >&2; exit 1; }
URL=$(sed -n 1p "$PIN")
SHA=$(sed -n 2p "$PIN")
case "$URL" in https://github.com/chrimast/NetBOX/releases/download/*) ;; *) echo "unexpected URL in $PIN" >&2; exit 1 ;; esac
case "$SHA" in *[!0-9a-f]*|'') echo "bad SHA-256 in $PIN" >&2; exit 1 ;; esac
[ "${#SHA}" -eq 64 ] || { echo "bad SHA-256 length in $PIN" >&2; exit 1; }

actual() { sha256sum "$1" | cut -d' ' -f1; }

if [ -f "$OUT" ] && [ "$(actual "$OUT")" = "$SHA" ]; then
  echo "libbox.aar already matches $SHA"
  exit 0
fi
mkdir -p "$ROOT/app/libs"
TMP=$(mktemp "$ROOT/app/libs/.libbox.XXXXXX")
trap 'rm -f "$TMP"' EXIT HUP INT TERM
curl --fail --silent --show-error --location --retry 3 --output "$TMP" "$URL"
GOT=$(actual "$TMP")
if [ "$GOT" != "$SHA" ]; then
  echo "libbox.aar SHA-256 mismatch: expected $SHA, got $GOT" >&2
  exit 1
fi
mv "$TMP" "$OUT"
trap - EXIT HUP INT TERM
echo "libbox.aar ready ($SHA)"
