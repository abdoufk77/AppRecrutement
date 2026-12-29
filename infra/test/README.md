# Démonstration Terraform TEST

Depuis la racine du dépôt, sur `terraform-test`, utiliser PowerShell, Git, SSH, Docker Compose v2.24.4 ou plus récent, Azure CLI et GitHub CLI. Terraform tourne dans GitHub Actions. Les trois documents Markdown locaux hors Git ne sont pas nécessaires.

## Préparation unique

La région par défaut est **France Centre** (`-Region francecentral`). Le script lit la taille de la VM DEV et contrôle le quota dans la région TEST. Il crée sur le registre existant une autorisation `recruitai-test-read` et un jeton `recruitai-test-pull` limité à la lecture des 11 dépôts. Chaque préparation renouvelle son premier mot de passe pour sept jours. Attendre la fin des déploiements avant de relancer le script.

Les 11 manifestes sont vérifiés avant la création des groupes. GitHub conserve le mot de passe dans le secret d’environnement `TEST_PULL_PASSWORD`. Pendant le déploiement, le workflow le transmet à la VM via un blob privé temporaire, supprimé en fin d’étape. En cas d’interruption brutale, vérifier les blobs `pull-*` du conteneur `releases`. Après la démo, désactiver le jeton avec `az acr token update -r <nom-acr> -n recruitai-test-pull --status disabled` si l’environnement est abandonné.

Se connecter avec un compte administrateur du dépôt et un compte Azure autorisé à attribuer des rôles. Vérifier que l’abonnement est celui de DEV. Le script lit la taille de la VM DEV. Il crée les groupes TEST, le stockage, les droits de lecture sur le registre existant, les identités et l’environnement GitHub `test`. Les coûts de stockage commencent dès cette préparation.

```powershell
az login
gh auth login
az account list -o table
az acr list -o table
gh run list --branch dev --status success --limit 5 --json headSha,displayTitle
ssh-keygen -t rsa -b 4096 -f "$HOME/.ssh/recruitai-test"
```

Remplacer les valeurs entre chevrons. Utiliser le SHA complet d’une exécution CI de DEV ayant publié ses 11 images. Fournir l’IPv4 publique de la connexion depuis laquelle le tunnel sera ouvert.

```powershell
./scripts/bootstrap-test.ps1 -Subscription '<GUID>' -AcrName '<nom-sans-azurecr.io>' -SshIp '<IPv4>' -PublicKey "$HOME/.ssh/recruitai-test.pub" -ImageTag '<SHA-40>'
```

En cas d’échec de la vérification ACR, contrôler les droits de lecture des dépôts et les restrictions réseau. Le jeton de publication DEV reste réservé à la CI existante. Si les droits viennent d’être attribués, attendre leur propagation puis réessayer. Protéger les tags `test-deploy-*` et `test-destroy-*` dans les règles GitHub pour réserver leur création aux responsables de la démo.

## Déploiement

Pousser la branche avec les fichiers TEST validés dans Git. Attendre le succès de la validation dans Actions > Terraform TEST. Lancer ensuite un tag unique depuis cette branche. Cette opération crée une VM facturable.

```powershell
git push -u origin terraform-test
git tag test-deploy-demo1
git push origin test-deploy-demo1
```

Le résumé du workflow donne l’IP de TEST. Fermer le tunnel DEV si les ports locaux sont occupés. Garder la fenêtre SSH ouverte.

```powershell
ssh -N -i "$HOME/.ssh/recruitai-test" -L 3000:127.0.0.1:3000 -L 8080:127.0.0.1:8080 azureuser@<IP_TEST>
```

Ouvrir http://localhost:3000 dans une fenêtre privée, se connecter avec un compte de démonstration et créer une offre « Démo Terraform TEST ». Vérifier son absence sur DEV avec un autre profil de navigateur. Relancer avec un tag neuf sur le même commit et vérifier que le plan indique zéro changement et que l’offre existe toujours.

Pour actualiser l’IP SSH, modifier TEST_SSH_IP dans les variables de l’environnement GitHub test puis redéployer. Pour changer la version applicative, modifier TEST_IMAGE_TAG. Le service IA reste sans clé Gemini par défaut. La configuration Spring est archivée depuis configRepo à chaque déploiement.

## Diagnostic et suppression

En cas d’échec, consulter le journal Actions, puis sur la VM `sudo cloud-init status --long`, `sudo tail -100 /var/log/cloud-init-output.log` et `sudo docker ps -a`. Corriger et pousser un nouveau tag. Les volumes persistent entre déploiements. Une modification imposant de remplacer la VM sera bloquée.

Après la soutenance, ces commandes suppriment la VM, le réseau et les données TEST. Exécuter depuis le dernier commit TEST validé.

```powershell
git tag test-destroy-demo1
git push origin test-destroy-demo1
```

Après succès, vérifier avec `az resource list -g rg-recruitai-test -o table`. Le groupe vide, le stockage privé, les archives, l’état et les identités du groupe de préparation sont conservés pour une prochaine démo. Le stockage reste facturable.
