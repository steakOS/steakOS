#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
# Copyright 2026 The steakOS Authors
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#     http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.

# Print / apply a Docker image tag from the version in build.gradle.
# The image is multi-stage: it does not need a prebuilt jar.
# Usage:
#   ./scripts/docker-tag.sh                 # print tag only
#   ./scripts/docker-tag.sh --build         # docker build -t steakos:<tag> .
#   ./scripts/docker-tag.sh --multiarch     # buildx linux/amd64,linux/arm64
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

LINE="${STEAKOS_PRODUCT_LINE:-SBM}"
R_MAJOR="${STEAKOS_RELEASE_MAJOR:-1}"
R_MINOR="${STEAKOS_RELEASE_MINOR:-0}"
GRADLE_V="$(grep -E '^\s*version\s*=' build.gradle | head -1 | sed -E 's/.*"([^"]+)".*/\1/' || true)"
if [[ -z "${GRADLE_V}" ]]; then
  echo "version = \"…\" not found in build.gradle" >&2
  exit 1
fi
# Normalize to major.minor.patch
IFS='.' read -r MA MI PA <<<"${GRADLE_V//-*/}"
MA="${MA:-0}"; MI="${MI:-0}"; PA="${PA:-0}"
V="V${MA}.${MI}.${PA}"
BUILD_ID="${STEAKOS_BUILD_ID:-$(date -u +%Y%m%dT%H%M)}"

# Docker tags cannot contain '+'
TAG="${LINE}-R${R_MAJOR}.${R_MINOR}-${V}-${BUILD_ID}"

BUILD=0
MULTI=0
for arg in "$@"; do
  case "$arg" in
    --build) BUILD=1 ;;
    --multiarch) MULTI=1 ;;
    -h|--help)
      sed -n '17,22p' "$0"
      exit 0
      ;;
    *)
      echo "Unknown option: $arg" >&2
      exit 2
      ;;
  esac
done

echo "$TAG"

common_args=(
  -f deploy/Dockerfile
  --build-arg "STEAKOS_VERSION=${MA}.${MI}.${PA}"
  -t "steakos:${TAG}"
  .
)

if [[ "$MULTI" == "1" ]]; then
  docker buildx build \
    --platform linux/amd64,linux/arm64 \
    "${common_args[@]}"
  echo "Built multi-arch steakos:${TAG} (linux/amd64, linux/arm64)"
elif [[ "$BUILD" == "1" ]]; then
  DOCKER_BUILDKIT=1 docker build "${common_args[@]}"
  echo "Built steakos:${TAG}"
fi
