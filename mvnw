#!/usr/bin/env sh
set -eu

BASE_DIR=$(CDPATH='' cd -- "$(dirname -- "$0")" && pwd)
WRAPPER_DIR="$BASE_DIR/.mvn/wrapper"
PROPERTIES_FILE="$WRAPPER_DIR/maven-wrapper.properties"

if [ ! -f "$PROPERTIES_FILE" ]; then
  echo "Cannot find $PROPERTIES_FILE" >&2
  exit 1
fi

DISTRIBUTION_URL=$(sed -n 's/^distributionUrl=//p' "$PROPERTIES_FILE" | tail -n 1)
if [ -z "$DISTRIBUTION_URL" ]; then
  echo "distributionUrl is missing in $PROPERTIES_FILE" >&2
  exit 1
fi

ARCHIVE_NAME=${DISTRIBUTION_URL##*/}
DIST_NAME=${ARCHIVE_NAME%-bin.zip}
ARCHIVE_PATH="$WRAPPER_DIR/$ARCHIVE_NAME"
DIST_DIR="$WRAPPER_DIR/$DIST_NAME"
MVN_BIN="$DIST_DIR/bin/mvn"

if [ ! -x "$MVN_BIN" ]; then
  mkdir -p "$WRAPPER_DIR"
  if [ ! -f "$ARCHIVE_PATH" ]; then
    echo "Downloading Maven from $DISTRIBUTION_URL"
    if command -v curl >/dev/null 2>&1; then
      curl -fL "$DISTRIBUTION_URL" -o "$ARCHIVE_PATH"
    elif command -v wget >/dev/null 2>&1; then
      wget -O "$ARCHIVE_PATH" "$DISTRIBUTION_URL"
    else
      echo "curl or wget is required to download Maven." >&2
      exit 1
    fi
  fi
  unzip -q -o "$ARCHIVE_PATH" -d "$WRAPPER_DIR"
fi

exec "$MVN_BIN" "$@"
