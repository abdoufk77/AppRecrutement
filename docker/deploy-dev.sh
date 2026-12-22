#!/bin/bash
set -euo pipefail

app_dir=/home/azureuser/AppRecrutement
app_user=azureuser
target_tag="${1:?Le SHA du commit à déployer est requis}"

if [[ ! "$target_tag" =~ ^[0-9a-f]{40}$ ]]; then
    echo "Le SHA du commit est invalide."
    exit 1
fi

cd "$app_dir"
test -f .env

# Exécuter Git avec le propriétaire du dépôt, même depuis Azure Run Command.
runuser -u "$app_user" -- git diff --quiet
runuser -u "$app_user" -- git diff --cached --quiet
previous_commit=$(runuser -u "$app_user" -- git rev-parse HEAD)
previous_tag=$(sed -n 's/^IMAGE_TAG=//p' .env | tail -n 1)
if [[ ! "$previous_tag" =~ ^[0-9a-f]{40}$ ]]; then
    echo "La version précédente est absente ou invalide dans .env."
    exit 1
fi

runuser -u "$app_user" -- git fetch origin refs/heads/dev:refs/remotes/origin/dev
if [[ "$target_tag" != "$(runuser -u "$app_user" -- git rev-parse origin/dev)" ]]; then
    echo "Le commit demandé n'est plus la tête de la branche dev."
    exit 1
fi

runuser -u "$app_user" -- git checkout --detach "$target_tag"

compose=(docker compose --progress quiet -f docker-compose.yml -f docker-compose.dev.yml)
services=(config-server discovery-server gateway recruteur-service candidat-service administration-service offre-service ia-service notification-service stockage-service frontend keycloak postgres kafka kafka-ui minio mailpit)
export IMAGE_TAG="$target_tag"

echo "Déploiement DEV : $target_tag"
if "${compose[@]}" config --quiet \
    && "${compose[@]}" pull --policy missing --quiet \
    && "${compose[@]}" up -d --no-build --pull never --wait --wait-timeout 480 "${services[@]}" \
    && curl --fail --silent --show-error --max-time 10 --retry 20 --retry-delay 5 --retry-all-errors --output /dev/null http://127.0.0.1:8080/realms/recrutement/.well-known/openid-configuration \
    && curl --fail --silent --show-error --max-time 10 --output /dev/null http://127.0.0.1:3000/ \
    && "${compose[@]}" up -d --no-build --pull never seed \
    && timeout 660 "${compose[@]}" wait seed \
    && runuser -u "$app_user" -- sed -i "s/^IMAGE_TAG=.*/IMAGE_TAG=$target_tag/" .env; then
    echo "RECRUITAI_DEV_DEPLOYED=$target_tag"
else
    echo "Le déploiement a échoué. Retour aux images précédentes : $previous_tag"
    runuser -u "$app_user" -- git checkout --detach "$previous_commit"
    export IMAGE_TAG="$previous_tag"
    "${compose[@]}" up -d --no-build --pull never "${services[@]}"
    exit 1
fi
