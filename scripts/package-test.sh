#!/usr/bin/env bash
set -euo pipefail
: "${IMAGE_TAG:?}" "${ACR_LOGIN_SERVER:?}"
[[ $IMAGE_TAG =~ ^[0-9a-f]{40}$ ]]
bundle=$(mktemp -d)
trap 'rm -rf "$bundle"' EXIT
git archive "$IMAGE_TAG" docker-compose.yml docker-compose.dev.yml docker/keycloak docker/postgres | tar -x -C "$bundle"
cp docker-compose.test.yml "$bundle/"
git init -q -b configRepo "$bundle/config"
git archive origin/configRepo config-repo | tar -x -C "$bundle/config"
test -s "$bundle/config/config-repo/application.properties"
echo "Configuration TEST : $(git rev-parse origin/configRepo)"
if grep -REin '([[:alnum:]-]+\.cloudapp\.azure\.com|\.database\.azure\.com|\.blob\.core\.windows\.net|recruitai-dev|smtps?://)' "$bundle/config/config-repo" -l; then
  echo "Destination externe dans configRepo. Vérifier avant déploiement."
  exit 1
fi
git -C "$bundle/config" add config-repo
git -C "$bundle/config" -c user.name=TEST -c user.email=test@localhost commit -qm configRepo
git clone -q --bare --no-local "$bundle/config" "$bundle/config.git"
rm -rf "$bundle/config"
cd "$bundle"
compose=(docker compose -f docker-compose.yml -f docker-compose.dev.yml -f docker-compose.test.yml)
"${compose[@]}" config --quiet
"${compose[@]}" config --images | grep -F "$ACR_LOGIN_SERVER/recruitai/" | sort -u > images.txt
test "$(wc -l < images.txt)" -eq 11
while read -r image; do
  docker manifest inspect "$image" >/dev/null
done < images.txt
tar czf "$RUNNER_TEMP/test.tar.gz" docker-compose*.yml docker config.git
