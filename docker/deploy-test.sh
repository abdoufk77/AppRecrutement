#!/usr/bin/env bash
[ -n "${BASH_VERSION:-}" ] || exec bash "$0" "$@"
set -euo pipefail
umask 077
storage=${1:?}
release=${2:?}
checksum=${3:?}
registry=${4:?}
identity=${5:?}
[[ $release =~ ^[a-f0-9]{40}$ && $checksum =~ ^[a-f0-9]{64}$ ]]
[[ $registry =~ ^[a-z0-9-]+\.azurecr\.io$ && $storage =~ ^[a-z0-9]+$ ]]
timeout 900 cloud-init status --wait
test -f /var/lib/recruitai-ready
az login --identity --client-id "$identity" --allow-no-subscriptions -o none
mkdir -p /opt/recruitai-test
cd /opt/recruitai-test
az storage blob download --auth-mode login --account-name "$storage" -c releases \
  -n "$checksum.tar.gz" -f release.tar.gz --overwrite --no-progress -o none
echo "$checksum  release.tar.gz" | sha256sum -c -
mkdir -p "$checksum"
tar xzf release.tar.gz -C "$checksum"
cd "$checksum"
chmod -R a+rX config docker
chown -R 100:101 config
if [[ ! -f ../test.env ]]; then
  echo "KEYCLOAK_ADMIN_PASSWORD=$(openssl rand -hex 24)" > ../test.env
fi
cp ../test.env .env
printf 'IMAGE_TAG=%s\nACR_LOGIN_SERVER=%s\n' "$release" "$registry" >> .env
compose=(docker compose -p recruitai-test -f docker-compose.yml -f docker-compose.dev.yml -f docker-compose.test.yml)
trap 'echo "Échec du déploiement TEST"; "${compose[@]}" ps -a' ERR
"${compose[@]}" config --quiet
export DOCKER_CONFIG
DOCKER_CONFIG=$(mktemp -d /run/recruitai-login.XXXXXXXX)
trap 'rm -rf "$DOCKER_CONFIG"' EXIT
az storage blob download --auth-mode login --account-name "$storage" -c releases \
  -n "pull-$checksum" -f "$DOCKER_CONFIG/password" --no-progress --output none
docker login "$registry" -u recruitai-test-pull --password-stdin < "$DOCKER_CONFIG/password"
"${compose[@]}" pull --policy missing --quiet
"${compose[@]}" pull --policy missing --quiet seed
docker logout "$registry" >/dev/null
rm -f "$DOCKER_CONFIG/password"
"${compose[@]}" up -d --no-build --pull never --wait --wait-timeout 600
curl -fsS --max-time 10 --retry 20 --retry-delay 5 --retry-all-errors -o /dev/null http://127.0.0.1:8080/realms/recrutement/.well-known/openid-configuration
curl -fsS --max-time 10 -o /dev/null http://127.0.0.1:3000/
if [[ ! -f ../seeded ]]; then
  timeout 660 "${compose[@]}" run --rm --no-deps seed
  touch ../seeded
fi
echo "RECRUITAI_TEST_DEPLOYED=$release"
