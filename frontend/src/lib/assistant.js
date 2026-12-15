import { analyser } from './analyse';
import { nomComplet } from './format';

/**
 * Réponses de démonstration des assistants, calculées à partir des données affichées.
 * Remplacez repondreCandidat / repondreRecruteur par un appel à votre API.
 * Format d'un message : { texte, points?: string[] } — **gras** accepté.
 */
export const QUESTIONS_CANDIDAT = [
  'Comment améliorer mon CV ?',
  'Quelles compétences me manquent ?',
  'Trouve-moi des stages PFE adaptés à mon profil.',
  'Explique-moi la correspondance entre mon CV et cette offre.',
];

export const QUESTIONS_RECRUTEUR = [
  'Résume cette candidature.',
  'Explique le score de correspondance de ce candidat.',
  'Quelles compétences correspondent aux exigences de cette offre ?',
  'Compare les compétences des candidats à cette offre.',
];

const liste = (t) => (t.length ? t.join(', ') : 'aucune');
const HORS_SUJET = (questions) => ({
  texte: 'Cette version de démonstration répond uniquement aux questions suivantes :',
  points: questions,
});

export function repondreCandidat(question, { profil, offres, candidatures }) {
  const q = question.toLowerCase();
  const derniere = candidatures[0];
  const offre = derniere && offres.find((o) => o.id === derniere.offreId);

  if (q.includes('stage') && (q.includes('trouve') || q.includes('adapté'))) {
    const deja = candidatures.map((c) => c.offreId);
    const top = offres
      .filter((o) => o.statut === 'Publiée' && o.contrat === 'Stage PFE' && !deja.includes(o.id))
      .map((o) => ({ o, a: analyser(profil, o) }))
      .sort((x, y) => y.a.score - x.a.score)
      .slice(0, 3);
    if (!top.length) return { texte: "Aucun stage PFE ouvert auquel vous n'avez pas déjà postulé." };
    return {
      texte: 'Voici les stages PFE ouverts les plus proches de votre profil :',
      points: top.map(({ o, a }) => `**${o.titre}** — ${o.entreprise}, ${o.ville} (${a.score} %)`),
    };
  }
  if (q.includes('améliorer') || q.includes('ameliorer')) {
    return {
      texte: 'Trois pistes pour renforcer votre CV :',
      points: [
        "**Résultats :** précisez l'impact de chaque projet (utilisateurs, délais, volumes).",
        '**Tests :** mentionnez vos tests unitaires et d’intégration, souvent demandés par les recruteurs.',
        profil.projets.length > 1
          ? '**Projets :** placez en premier celui qui se rapproche le plus de l’offre visée.'
          : '**Projets :** ajoutez un deuxième projet académique à votre profil.',
      ],
    };
  }
  if (q.includes('compétence') || q.includes('manque')) {
    const compte = {};
    offres
      .filter((o) => o.statut === 'Publiée' && o.contrat === 'Stage PFE')
      .forEach((o) => analyser(profil, o).manquantes.forEach((c) => (compte[c] = (compte[c] ?? 0) + 1)));
    const top = Object.entries(compte).sort((a, b) => b[1] - a[1]).slice(0, 4);
    return {
      texte: 'Compétences absentes de votre profil et demandées dans les stages PFE ouverts :',
      points: top.map(([c, n]) => `**${c}** — ${n} offre${n > 1 ? 's' : ''}`),
    };
  }
  if (q.includes('correspondance') || q.includes('score')) {
    if (!offre) return { texte: 'Postulez à une première offre pour obtenir une analyse de correspondance.' };
    const a = { ...analyser(profil, offre), ...derniere.analyse };
    return {
      texte: `Pour le poste **${offre.titre}** chez ${offre.entreprise}, votre profil correspond à **${a.score} %** des critères :`,
      points: [
        `**Points forts :** ${liste(a.correspondantes)}.`,
        `**À renforcer :** ${liste(a.manquantes)}.`,
      ],
    };
  }
  return HORS_SUJET(QUESTIONS_CANDIDAT);
}

export function repondreRecruteur(question, { offre, lignes }) {
  if (!offre || !lignes.length) return { texte: "Aucune candidature ne vous est assignée pour l'instant." };
  const q = question.toLowerCase();
  const notees = lignes.filter((l) => l.analyse);
  const { candidat, profil, analyse: a, candidature } = notees[0] ?? lignes[0];
  const nom = nomComplet(candidat);

  if (q.includes('compare')) {
    return {
      texte: `Voici une synthèse comparative pour l'offre **${offre.titre}** :`,
      points: [...notees]
        .sort((x, y) => y.analyse.score - x.analyse.score)
        .slice(0, 4)
        .map((l) => `**${nomComplet(l.candidat)} (${l.analyse.score} %) :** ${liste(l.analyse.correspondantes)}.`),
    };
  }
  if (q.includes('résume') || q.includes('resume')) {
    return {
      texte: `**${nom}** a postulé à l'offre **${offre.titre}**. Statut actuel : ${candidature.statut}.`,
      points: [
        `**Formation :** ${profil.formations[0]?.titre ?? 'non renseignée'}${profil.formations[0] ? `, ${profil.formations[0].lieu}` : ''}.`,
        `**Expérience :** ${profil.experiences[0] ? `${profil.experiences[0].titre}, ${profil.experiences[0].lieu}` : 'non renseignée'}.`,
        `**Compétences :** ${liste(profil.competences)}.`,
      ],
    };
  }
  if (!a) return { texte: `L'analyse du CV de ${nom} est indisponible.` };
  if (q.includes('score')) {
    return {
      texte: `Le score de **${nom}** est de **${a.score} %** pour l'offre ${offre.titre} :`,
      points: [
        `**Compétences techniques :** ${a.technique} / 60 pts`,
        `**Formation et niveau :** ${a.formation} / 20 pts`,
        `**Expérience et projets :** ${a.experience} / 20 pts`,
      ],
    };
  }
  if (q.includes('compétence')) {
    return {
      texte: `Compétences de **${nom}** au regard de l'offre ${offre.titre} :`,
      points: [`**Correspondantes :** ${liste(a.correspondantes)}.`, `**Manquantes :** ${liste(a.manquantes)}.`],
    };
  }
  return HORS_SUJET(QUESTIONS_RECRUTEUR);
}
