import { CircleCheck, Clock, FileUp, Send, Sparkles, Star } from 'lucide-react';
import { Page } from '../../components/Layouts';
import { CarteOffre } from '../../components/offres';
import { Badge, Carte, CarteLien, Lien, Progression, Statistiques, Tableau, Vide } from '../../components/ui';
import { useCandidat } from '../../context/StoreContext';
import { analyser } from '../../lib/analyse';
import { formatDate, nomComplet } from '../../lib/format';

/** Chaque élément renseigné compte pour 20 %. Deux projets sont attendus. */
function completion(profil) {
  const criteres = [
    [profil.titre && profil.telephone && profil.ville, 'Renseignez vos coordonnées pour avancer.'],
    [profil.cv, 'Importez votre CV pour avancer.'],
    [profil.formations.length, 'Ajoutez votre formation pour avancer.'],
    [profil.competences.length, 'Ajoutez vos compétences pour avancer.'],
    [profil.projets.length > 1, 'Ajoutez vos projets académiques pour atteindre 100 %.'],
  ];
  return {
    taux: criteres.filter(([ok]) => ok).length * 20,
    conseil: criteres.find(([ok]) => !ok)?.[1] ?? 'Votre profil est complet.',
  };
}

export default function TableauDeBord() {
  const { utilisateur, profil, mesCandidatures, offres, offreDe, estOuverte } = useCandidat();
  const { taux, conseil } = completion(profil);
  const compter = (...statuts) => mesCandidatures.filter((c) => statuts.includes(c.statut)).length;
  const deja = new Set(mesCandidatures.map((c) => c.offreId));
  const recommandees = offres
    .filter((o) => estOuverte(o) && o.contrat === 'Stage PFE' && !deja.has(o.id))
    .map((o) => ({ o, score: analyser(profil, o).score }))
    .sort((a, b) => b.score - a.score)
    .slice(0, 2);

  return (
    <Page titre="Tableau de bord">
      <Carte className="p-6 flex flex-col md:flex-row md:items-center justify-between gap-6">
        <div className="flex flex-col gap-1">
          <h2 className="text-headline-lg text-on-surface">Bonjour, {nomComplet(utilisateur)}</h2>
          <p className="text-body-md text-text-secondary">
            {[profil.titre || 'Bienvenue sur RecruitAI', profil.disponibilite].filter(Boolean).join('. ')}.
          </p>
        </div>
        <div className="w-full md:w-80 flex flex-col gap-2">
          <div className="flex items-center justify-between text-label-md">
            <span className="text-on-surface">Complétion du profil</span>
            <span className="text-primary tabular-nums">{taux} %</span>
          </div>
          <Progression valeur={taux} label="Complétion du profil" />
          <div className="flex items-center justify-between gap-3">
            <span className="text-body-sm text-text-muted">{conseil}</span>
            {taux < 100 && <Lien to={profil.cv ? '/candidat/profil' : '/candidat/cv'} className="text-label-sm">Compléter</Lien>}
          </div>
        </div>
      </Carte>

      <Statistiques
        items={[
          { libelle: 'Candidatures soumises', valeur: mesCandidatures.length, icone: Send },
          { libelle: "En cours d'analyse", valeur: compter('En analyse', 'En évaluation'), icone: Clock, ton: 'alerte' },
          { libelle: 'Présélectionnées', valeur: compter('Présélectionnée'), icone: Star },
          { libelle: 'Acceptées', valeur: compter('Acceptée'), icone: CircleCheck, ton: 'succes' },
        ]}
      />

      <section aria-label="Accès rapides" className="grid grid-cols-1 md:grid-cols-2 gap-4">
        <CarteLien to="/candidat/cv" icone={FileUp} titre="Gérer mon CV (PDF)" texte={profil.cv ? `CV actuel : ${profil.cv.nom}` : 'Aucun CV importé pour le moment'} />
        <CarteLien to="/candidat/assistant" icone={Sparkles} titre="Ouvrir l'Assistant IA" texte="Améliorez votre CV et identifiez les stages PFE adaptés" />
      </section>

      <section className="flex flex-col gap-4">
        <div className="flex items-center justify-between">
          <h2 className="text-headline-md text-on-surface">Candidatures récentes</h2>
          <Lien to="/candidat/candidatures">Voir tout</Lien>
        </div>
        <Tableau
          vide="Vous n'avez pas encore postulé"
          lignes={mesCandidatures.slice(0, 3)}
          colonnes={[
            { titre: 'Offre', classe: 'text-on-surface', rendu: (c) => offreDe(c.offreId)?.titre },
            { titre: 'Entreprise', rendu: (c) => offreDe(c.offreId)?.entreprise },
            { titre: 'Date de soumission', classe: 'text-text-muted tabular-nums', rendu: (c) => formatDate(c.date) },
            { titre: 'Statut', rendu: (c) => <Badge>{c.statut}</Badge> },
            { titre: 'Action', droite: true, rendu: (c) => <Lien to={`/candidat/candidatures/${c.id}`}>Voir détails</Lien> },
          ]}
        />
      </section>

      <section className="flex flex-col gap-4">
        <div className="flex items-center justify-between gap-4">
          <h2 className="text-headline-md text-on-surface">Offres de stage PFE recommandées</h2>
          <Lien to="/candidat/offres">Parcourir les offres</Lien>
        </div>
        {recommandees.length ? (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {recommandees.map(({ o }) => <CarteOffre key={o.id} offre={o} compacte />)}
          </div>
        ) : (
          <Carte as="div"><Vide titre="Aucune nouvelle offre de stage PFE" /></Carte>
        )}
      </section>
    </Page>
  );
}
