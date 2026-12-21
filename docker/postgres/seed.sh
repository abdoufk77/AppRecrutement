#!/bin/sh
# Insère les données de démonstration une fois que les services ont créé leurs tables (Hibernate).
# Rejouable sans risque : le script SQL n'ajoute que ce qui manque.
export PGPASSWORD="${PGPASSWORD:-postgres}"
H="${PGHOST:-postgres}"
attendre() { # base table
  psql -h "$H" -U postgres -d "$1" -tAc "select to_regclass('public.$2')" 2>/dev/null | grep -q "$2"
}
echo "seed : attente des tables créées par les services..."
i=0
while [ $i -lt 120 ]; do
  if attendre recruteurs_db recruteur && attendre administration_db administrateur \
     && attendre candidats_db candidat && attendre candidats_db candidat_competence \
     && attendre offres_db offre && attendre offres_db exigence_offre && attendre offres_db evenement; then
    echo "seed : tables prêtes, insertion des données de démonstration"
    psql -h "$H" -U postgres -v ON_ERROR_STOP=0 -f /seed/seed-demo.sql && echo "seed : terminé" && exit 0
    exit 1
  fi
  i=$((i+1)); sleep 5
done
echo "seed : tables introuvables après 10 minutes (les services sont-ils démarrés ?)"
exit 1
