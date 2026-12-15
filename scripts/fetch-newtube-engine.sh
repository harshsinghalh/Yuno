#!/usr/bin/env bash
set -euo pipefail
# NewTube v1.17.2's exact gitlinks, not floating branch heads.
root="$(cd "$(dirname "$0")/.." && pwd)"
mkdir -p "$root/vendor/newtube"
checkout() {
  local name="$1" sha="$2" dest="$root/vendor/newtube/$1"
  mkdir -p "$dest"
  if [[ ! -d "$dest/.git" ]]; then git -C "$dest" init -q; git -C "$dest" remote add origin "https://github.com/aleixrodriala/$name.git"; fi
  test "$(git -C "$dest" remote get-url origin)" = "https://github.com/aleixrodriala/$name.git"
  git -C "$dest" fetch --depth=1 origin "$sha"
  git -C "$dest" checkout --detach "$sha"
  test "$(git -C "$dest" rev-parse HEAD)" = "$sha"
}
checkout SharedModules 252138054d130b19de9826e45592cfb893f44f86
checkout MediaServiceCore 52fecea0b697987739813cc747148671bed3f49e
