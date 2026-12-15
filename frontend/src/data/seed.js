import { ajouterJours, isoJour } from '../lib/format';
import { analyser } from '../lib/analyse';

/**
 * Données de démonstration. Les maquettes se situent mi-décembre 2026 : les dates sont
 * décalées au premier lancement pour que les offres restent ouvertes plus tard.
 */
const REFERENCE = '2026-12-15';
const decalage = Math.max(0, Math.round((new Date(isoJour()) - new Date(REFERENCE)) / 86400000));
const d = (iso) => iso && ajouterJours(iso, decalage);

// --- Entreprises ------------------------------------------------------------
export const ENTREPRISES = {
  'AtlasTech Solutions': {
    description:
      'Éditeur de logiciels SaaS basé au Technopark de Casablanca, spécialisé dans la transformation numérique des PME et grands comptes au Maroc.',
    secteur: 'Logiciels & Services IT',
    taille: '50–150 collaborateurs',
  },
  'Maroc Digital Lab': {
    description: 'Laboratoire d’innovation de Rabat dédié aux projets de données et de traitement du langage.',
    secteur: 'Data & Intelligence artificielle',
    taille: '20–50 collaborateurs',
  },
  'FinServe Maghreb': {
    description: 'Fournisseur de solutions de paiement et de services bancaires numériques.',
    secteur: 'Services financiers',
    taille: '150–300 collaborateurs',
  },
  'Maghreb Cloud Services': {
    description: 'Hébergeur et intégrateur d’infrastructures cloud implanté à Tanger.',
    secteur: 'Cloud & Infrastructure',
    taille: '50–150 collaborateurs',
  },
  'Rabat CyberDefense': {
    description: 'Centre opérationnel de sécurité au service des organisations publiques et privées.',
    secteur: 'Cybersécurité',
    taille: '20–50 collaborateurs',
  },
  'GreenEnergy Maroc': {
    description: 'Opérateur d’outils de pilotage pour les installations d’énergie renouvelable.',
    secteur: 'Énergie',
    taille: '150–300 collaborateurs',
  },
  'MedTech Casablanca': {
    description: 'Éditeur d’applications de suivi médical pour cliniques et cabinets.',
    secteur: 'Santé numérique',
    taille: '20–50 collaborateurs',
  },
  'Tanger Med Tech': {
    description: 'Solutions logicielles pour la logistique et les opérations portuaires.',
    secteur: 'Logistique',
    taille: '50–150 collaborateurs',
  },
};

// --- Offres -----------------------------------------------------------------
const MISSIONS = {
  'Développement logiciel': [
    'Concevoir et développer de nouvelles fonctionnalités.',
    'Rédiger les tests unitaires et d’intégration.',
    'Participer aux revues de code et aux cérémonies agiles.',
  ],
  'Data & IA': [
    'Collecter, nettoyer et structurer les jeux de données.',
    'Entraîner et évaluer des modèles d’apprentissage automatique.',
    'Présenter les résultats aux équipes métier.',
  ],
  'Cloud & DevOps': [
    'Automatiser les déploiements et la supervision.',
    'Maintenir les environnements conteneurisés.',
    'Documenter les procédures d’exploitation.',
  ],
  Cybersécurité: [
    'Surveiller les alertes et qualifier les incidents.',
    'Contribuer aux analyses de vulnérabilités.',
    'Rédiger les rapports de sécurité.',
  ],
};

const offre = (id, titre, entreprise, ville, contrat, domaine, duree, publication, limite, competences, extra = {}) => ({
  id,
  titre,
  entreprise,
  ville,
  contrat,
  domaine,
  duree,
  niveau: 'Bac +5 (Ingénieur / Master)',
  publication: d(publication),
  limite: d(limite),
  competences,
  statut: 'Publiée',
  assignes: [],
  description: `${entreprise} renforce ses équipes à ${ville}. Vous rejoindrez le pôle ${domaine} et contribuerez à un projet concret, encadré par un ingénieur expérimenté.`,
  responsabilites: MISSIONS[domaine],
  ...extra,
});

const DEV = 'Développement logiciel';
const DATA = 'Data & IA';
const CLOUD = 'Cloud & DevOps';
const SECU = 'Cybersécurité';
const archivee = { statut: 'Archivée' };

const offres = [
  offre('full-stack', 'Stage PFE — Développeur Full-Stack React / Spring Boot', 'AtlasTech Solutions', 'Casablanca', 'Stage PFE', DEV, '6 mois', '2026-12-02', '2026-12-22',
    ['Java 17', 'Spring Boot', 'React', 'Tailwind CSS', 'PostgreSQL', 'Docker'], {
      assignes: ['nadia'],
      tags: ['React', 'Spring Boot', 'PostgreSQL'],
      competencesBonus: ['Tests JUnit / Mockito', 'CI/CD GitHub Actions'],
      description:
        'AtlasTech Solutions accompagne les entreprises marocaines dans la modernisation de leurs plateformes SaaS. Au sein de notre équipe produit à Casablanca, vous participerez au développement de nouveaux modules web en React et microservices Spring Boot.',
      responsabilites: [
        'Concevoir et développer des interfaces réactives avec React et Tailwind CSS.',
        'Implémenter des API REST sécurisées avec Spring Boot et Keycloak.',
        "Modéliser les schémas relationnels sous PostgreSQL et rédiger les tests d'intégration.",
        'Participer aux revues de code et aux cérémonies agiles hebdomadaires.',
      ],
    }),
  offre('data-nlp', 'Stage PFE — Ingénieur Data & NLP', 'Maroc Digital Lab', 'Rabat', 'Stage PFE', DATA, '6 mois', '2026-12-01', '2026-12-28',
    ['Python', 'PyTorch', 'PostgreSQL', 'NLP', 'SQL', 'Docker'], { assignes: ['hicham', 'nadia'] }),
  offre('java-junior', 'Développeur Backend Java Junior', 'FinServe Maghreb', 'Casablanca', 'CDI', DEV, 'Temps plein', '2026-11-29', '2027-01-15',
    ['Java 17', 'Keycloak', 'Docker', 'Microservices', 'Spring Boot'], { assignes: ['sara', 'nadia'] }),
  offre('cloud-k8s', 'Stage PFE — Ingénieur Cloud & Kubernetes', 'Maghreb Cloud Services', 'Tanger', 'Stage PFE', CLOUD, '6 mois', '2026-11-27', '2026-12-30',
    ['Docker', 'Kubernetes', 'Linux']),
  offre('soc', 'Stage — Analyste Cybersécurité SOC', 'Rabat CyberDefense', 'Rabat', 'Stage', SECU, '4 mois', '2026-11-25', '2026-12-18',
    ['SIEM', 'Réseaux', 'Python']),
  offre('front-green', 'Développeur Frontend React / TypeScript', 'GreenEnergy Maroc', 'Marrakech', 'CDD', DEV, '12 mois', '2026-11-22', '2027-01-10',
    ['React', 'TypeScript', 'Tailwind CSS']),
  offre('microservices', 'Stage PFE — Développeur Backend Microservices', 'FinServe Maghreb', 'Casablanca', 'Stage PFE', DEV, '6 mois', '2026-11-21', '2026-12-31',
    ['Java 17', 'Spring Boot', 'Docker'], { assignes: ['sara'] }),
  offre('front-medtech', 'Stage PFE — Développeur Frontend React / TypeScript', 'MedTech Casablanca', 'Casablanca', 'Stage PFE', DEV, '6 mois', '2026-11-20', '2026-12-29',
    ['React', 'Tailwind CSS', 'REST API']),
  offre('devops-atlas', 'Stage PFE — Ingénieur DevOps CI/CD', 'AtlasTech Solutions', 'Casablanca', 'Stage PFE', CLOUD, '6 mois', '2026-11-20', '2027-01-05',
    ['Docker', 'CI/CD GitHub Actions', 'Linux', 'Kubernetes'], { assignes: ['nadia'] }),
  offre('secu-atlas', 'Stage — Sécurité applicative', 'AtlasTech Solutions', 'Casablanca', 'Stage', SECU, '4 mois', '2026-11-19', '2027-01-08',
    ['Keycloak', 'Java 17', 'Réseaux'], { assignes: ['nadia'] }),
  offre('java-senior', 'Ingénieur Logiciel Java confirmé', 'AtlasTech Solutions', 'Casablanca', 'CDI', DEV, 'Temps plein', '2026-11-18', '2027-01-20',
    ['Java 17', 'Spring Boot', 'PostgreSQL', 'Microservices'], { assignes: ['nadia'] }),
  offre('bi-finserve', 'Data Analyst Reporting', 'FinServe Maghreb', 'Casablanca', 'CDD', DATA, '12 mois', '2026-11-18', '2027-01-06',
    ['SQL', 'Python', 'Power BI'], { assignes: ['sara'] }),
  offre('vision', 'Stage PFE — Vision par ordinateur', 'Tanger Med Tech', 'Tanger', 'Stage PFE', DATA, '6 mois', '2026-11-17', '2027-01-04',
    ['Python', 'PyTorch', 'OpenCV']),
  offre('sre', 'Ingénieur Fiabilité Cloud', 'Maghreb Cloud Services', 'Tanger', 'CDI', CLOUD, 'Temps plein', '2026-11-16', '2027-01-18',
    ['Linux', 'Kubernetes', 'Terraform']),
  offre('pentest', 'Stage PFE — Tests d’intrusion', 'Rabat CyberDefense', 'Rabat', 'Stage PFE', SECU, '6 mois', '2026-11-16', '2026-12-30',
    ['Réseaux', 'Linux', 'Python']),
  offre('iot', 'Stage PFE — Plateforme IoT énergie', 'GreenEnergy Maroc', 'Marrakech', 'Stage PFE', DEV, '6 mois', '2026-11-14', '2027-01-09',
    ['Node.js', 'React', 'MQTT']),
  offre('mobile-medtech', 'Stage — Développeur Mobile React Native', 'MedTech Casablanca', 'Fès', 'Stage', DEV, '3 mois', '2026-11-13', '2026-12-28',
    ['React', 'TypeScript', 'REST API']),
  offre('data-eng', 'Ingénieur Data Pipelines', 'Maroc Digital Lab', 'Rabat', 'CDI', DATA, 'Temps plein', '2026-11-12', '2027-01-12',
    ['Python', 'SQL', 'Docker'], { assignes: ['hicham'] }),
  offre('qa', 'Stage PFE — Ingénieur QA Automatisation', 'AtlasTech Solutions', 'Casablanca', 'Stage PFE', DEV, '6 mois', null, '2027-01-10',
    ['Java 17', 'Selenium', 'Tests JUnit / Mockito'], { assignes: ['nadia'], statut: 'Brouillon' }),
  offre('flutter', 'Stage — Développeur Mobile Flutter', 'FinServe Maghreb', 'Casablanca', 'Stage', DEV, '4 mois', '2026-10-05', '2026-11-15',
    ['Flutter', 'Dart', 'REST API'], { ...archivee, assignes: ['sara', 'nadia'], candidaturesArchivees: 31 }),
  offre('devops-mcs', 'Stage PFE — Ingénieur DevOps & Cloud', 'Maghreb Cloud Services', 'Tanger', 'Stage PFE', CLOUD, '6 mois', '2026-10-28', '2026-11-30',
    ['Docker', 'Linux', 'Terraform'], archivee),
  offre('medtech-react', 'Stage PFE — Développeur Frontend React', 'MedTech Casablanca', 'Casablanca', 'Stage PFE', DEV, '6 mois', '2026-10-26', '2026-11-28',
    ['React', 'Tailwind CSS', 'Git'], archivee),
  offre('api-green', 'Stage PFE — Développeur API REST', 'GreenEnergy Maroc', 'Marrakech', 'Stage PFE', DEV, '6 mois', '2026-10-20', '2026-11-25',
    ['Java 17', 'REST API', 'PostgreSQL'], archivee),
  offre('web-tanger', 'Stage PFE — Application web logistique', 'Tanger Med Tech', 'Tanger', 'Stage PFE', DEV, '6 mois', '2026-10-18', '2026-11-24',
    ['React', 'Spring Boot', 'PostgreSQL'], archivee),
  offre('portail-cloud', 'Stage PFE — Portail client cloud', 'Maghreb Cloud Services', 'Tanger', 'Stage PFE', DEV, '6 mois', '2026-10-15', '2026-11-20',
    ['React', 'Docker', 'Node.js'], archivee),
  offre('iam', 'Stage PFE — Gestion des identités Keycloak', 'Rabat CyberDefense', 'Rabat', 'Stage PFE', SECU, '6 mois', '2026-10-12', '2026-11-18',
    ['Keycloak', 'Java 17', 'Réseaux'], archivee),
  offre('paiement', 'Stage PFE — Module de paiement', 'FinServe Maghreb', 'Casablanca', 'Stage PFE', DEV, '6 mois', '2026-10-10', '2026-11-15',
    ['Java 17', 'Microservices', 'PostgreSQL'], { ...archivee, assignes: ['sara'] }),
  offre('dataviz', 'Stage — Tableaux de bord data', 'Maroc Digital Lab', 'Rabat', 'Stage', DATA, '3 mois', '2026-10-08', '2026-11-12',
    ['SQL', 'Power BI', 'Python'], { ...archivee, assignes: ['hicham'] }),
];

// --- Utilisateurs -------------------------------------------------------------
const utilisateur = (id, prenom, nom, email, role, inscription, extra = {}) => ({
  id, prenom, nom, email, role, inscription: d(inscription), actif: true, ...extra,
});

const utilisateurs = [
  utilisateur('salma', 'Salma', 'Bennani', 'salma.bennani@etu.um5.ac.ma', 'candidat', '2026-12-04'),
  utilisateur('nadia', 'Nadia', 'Benali', 'nadia.benali@atlastech.ma', 'recruteur', '2026-12-02', { entreprise: 'AtlasTech Solutions' }),
  utilisateur('youssef', 'Youssef', 'El Amrani', 'youssef.elamrani@etu.inpt.ac.ma', 'candidat', '2026-12-01'),
  utilisateur('kenza', 'Kenza', 'Tazi', 'kenza.tazi@etu.emi.ac.ma', 'candidat', '2026-11-28'),
  utilisateur('omar', 'Omar', 'Chraibi', 'omar.chraibi@etu.ensem.ac.ma', 'candidat', '2026-11-26'),
  utilisateur('mehdi', 'Mehdi', 'El Fassi', 'm.elfassi@finserve.ma', 'recruteur', '2026-11-15', { entreprise: 'FinServe Maghreb', actif: false }),
  utilisateur('hicham', 'Hicham', 'Berrada', 'h.berrada@marocdigitallab.ma', 'recruteur', '2026-11-12', { entreprise: 'Maroc Digital Lab' }),
  utilisateur('sara', 'Sara', 'Alami', 's.alami@finserve.ma', 'recruteur', '2026-11-10', { entreprise: 'FinServe Maghreb' }),
  utilisateur('karim', 'Karim', 'Idrissi', 'karim.idrissi@recruitai.ma', 'admin', '2026-09-01'),
];

const PRENOMS = ['Amine', 'Imane', 'Hamza', 'Ghita', 'Anas', 'Meryem', 'Reda', 'Hajar', 'Ilyas', 'Zineb', 'Othmane', 'Chaimae', 'Ayoub', 'Houda', 'Yassine', 'Asmae', 'Bilal', 'Loubna', 'Walid', 'Nour'];
const NOMS = ['Bouzidi', 'Lahlou', 'Mansouri', 'Kabbaj', 'Sefrioui', 'Ouazzani', 'Cherkaoui', 'Bennis', 'Filali', 'Naciri', 'Belhaj', 'Rami', 'Skalli', 'Zouiten', 'Hakimi', 'Jabri', 'Daoudi', 'Squalli', 'Mernissi'];
const ECOLES = [
  ['ENSIAS', 'Génie Logiciel', 'ENSIAS — Université Mohammed V, Rabat', 'Rabat'],
  ['INPT', 'Systèmes Distribués', 'INPT, Rabat', 'Rabat'],
  ['EMI', 'Génie Informatique', 'EMI — Université Mohammed V, Rabat', 'Rabat'],
  ['ENSEM', 'Développement Web', 'ENSEM — Université Hassan II, Casablanca', 'Casablanca'],
  ['ENSA Tanger', 'Génie Informatique', 'ENSA — Université Abdelmalek Essaâdi, Tanger', 'Tanger'],
  ['ENSA Marrakech', 'Réseaux et Télécoms', 'ENSA — Université Cadi Ayyad, Marrakech', 'Marrakech'],
];

// 342 comptes au total : 298 candidats, 41 recruteurs, 3 administrateurs.
for (let i = 0; utilisateurs.length < 342; i += 1) {
  const prenom = PRENOMS[i % 20];
  const nom = NOMS[(i + Math.floor(i / 380)) % 19];
  const role = i < 294 ? 'candidat' : i < 331 ? 'recruteur' : 'admin';
  const entreprise = role === 'recruteur' ? Object.keys(ENTREPRISES)[i % 8] : undefined;
  const domaine = { candidat: 'etu.example.ma', recruteur: 'entreprise.example.ma', admin: 'recruitai.example.ma' }[role];
  utilisateurs.push(
    utilisateur(`u${i}`, prenom, nom, `${prenom}.${nom}@${domaine}`.toLowerCase(), role,
      ajouterJours('2026-11-09', -Math.floor(i / 4)), { actif: i % 17 !== 16, entreprise }),
  );
}

// --- Profils candidats ----------------------------------------------------------
export const profilVide = () => ({
  titre: '', disponibilite: '', telephone: '', ville: '', lien: '',
  formations: [], experiences: [], projets: [], competences: [], cv: null,
  preferences: { statuts: true, recommandations: true },
});

const profilEcole = (ecole, competences, extra = {}) => {
  const [sigle, filiere, lieu, ville] = ECOLES[ecole];
  return {
    ...profilVide(),
    titre: `Élève-ingénieur(e) en ${filiere} — ${sigle}`,
    ville,
    formations: [{ titre: `Cycle Ingénieur — ${filiere}`, periode: '2023–2026', lieu }],
    competences,
    ...extra,
  };
};

const profils = {
  salma: {
    ...profilVide(),
    titre: 'Élève-ingénieure en Génie Logiciel — ENSIAS Rabat',
    disponibilite: 'Disponible pour un stage PFE (6 mois)',
    telephone: '+212 6 61 45 89 12',
    ville: 'Rabat',
    lien: 'https://github.com/salma-bennani',
    formations: [
      { titre: 'Cycle Ingénieur — Génie Logiciel', periode: '2023–2026', lieu: 'ENSIAS — Université Mohammed V, Rabat' },
      { titre: 'Classes Préparatoires (MP)', periode: '2021–2023', lieu: 'Lycée Moulay Youssef, Rabat' },
    ],
    experiences: [
      {
        titre: 'Stagiaire Développeuse Full-Stack', periode: 'Juil–Août 2025', lieu: 'Maroc Digital Lab • Rabat',
        description: "Développement d'un portail interne de suivi de tickets avec React et Spring Boot.",
      },
    ],
    projets: [
      {
        titre: 'Plateforme de gestion des PFE',
        description: 'Application microservices Spring Boot + React avec authentification Keycloak et stockage MinIO.',
      },
    ],
    competences: ['Java 17', 'Spring Boot', 'React', 'Tailwind CSS', 'PostgreSQL', 'Docker', 'Keycloak'],
    cv: {
      nom: 'CV_Salma_Bennani_2026.pdf', date: d('2026-11-29'), taille: 420 * 1024, etat: 'ok',
      competences: ['Java 17', 'Spring Boot', 'React', 'Tailwind CSS', 'PostgreSQL', 'Docker', 'REST API', 'Git'],
    },
  },
  youssef: profilEcole(1, ['Java 17', 'Spring Boot', 'PostgreSQL', 'React', 'Docker', 'CI/CD GitHub Actions'], {
    experiences: [{ titre: 'Stagiaire Développeur Backend', periode: 'Juil–Août 2025', lieu: 'Tanger Med Tech • Tanger' }],
    projets: [{ titre: 'Système de réservation distribué', description: 'Microservices Spring Boot et PostgreSQL.' }],
  }),
  kenza: profilEcole(2, ['Python', 'PostgreSQL', 'SQL', 'NLP'], {
    experiences: [{ titre: 'Stagiaire Data', periode: 'Été 2025', lieu: 'MedTech Casablanca • Casablanca' }],
    projets: [{ titre: 'Classification de textes en darija', description: 'Prétraitement et modèles de classification en Python.' }],
  }),
  omar: profilEcole(3, ['Java 17', 'Spring Boot', 'Docker'], {
    projets: [{ titre: 'Boutique en ligne', description: 'Application web Java avec panier et paiement simulé.' }],
  }),
};

// --- Candidatures -----------------------------------------------------------------
const parId = Object.fromEntries(offres.map((o) => [o.id, o]));
const candidatures = [];

const candidature = (candidatId, offreId, date, statut, extra = {}) => {
  const u = utilisateurs.find((x) => x.id === candidatId);
  candidatures.push({
    id: `${candidatId}-${offreId}`,
    candidatId,
    offreId,
    date: d(date),
    statut,
    cv: profils[candidatId].cv?.nom ?? `CV_${u.prenom}_${u.nom}_2026.pdf`.replaceAll(' ', '_'),
    message: '',
    analyse: analyser(profils[candidatId], parId[offreId]),
    historique: [
      ...(statut === 'Soumise' ? [] : [{ statut, date: d(ajouterJours(date, 2)) }]),
      { statut: 'Soumise', date: d(date) },
    ],
    ...extra,
  });
};

candidature('salma', 'full-stack', '2026-12-01T14:20', 'Présélectionnée', {
  analyse: {
    ...analyser(profils.salma, parId['full-stack']), score: 86, technique: 52,
    resume:
      'La candidate maîtrise 6 des 8 compétences techniques demandées (Java 17, Spring Boot, React, Tailwind CSS, PostgreSQL et Docker). Son expérience de stage d’été chez Maroc Digital Lab et son projet académique de plateforme microservices confirment une pratique directe de la pile technique cible.',
  },
  historique: [
    { statut: 'Présélectionnée', date: d('2026-12-04T09:45'), note: 'Votre profil a été présélectionné par la recruteuse (Nadia Benali) pour un entretien technique.' },
    { statut: 'En évaluation', date: d('2026-12-02T16:10') },
    { statut: 'En analyse', date: d('2026-12-01T14:22'), note: 'Extraction automatique des compétences et vérification du CV terminées.' },
    { statut: 'Soumise', date: d('2026-12-01T14:20') },
  ],
});
candidature('youssef', 'full-stack', '2026-11-30T17:12', 'En évaluation');
candidature('kenza', 'data-nlp', '2026-11-29T10:05', 'En analyse');
candidature('salma', 'data-nlp', '2026-11-28T11:30', 'En évaluation');
candidature('omar', 'java-junior', '2026-11-27T15:40', 'Soumise', { analyse: null });
candidature('salma', 'devops-mcs', '2026-11-24T09:10', 'En analyse');
candidature('salma', 'medtech-react', '2026-11-20T16:00', 'Acceptée');
candidature('salma', 'soc', '2026-11-18T10:45', 'Soumise');
candidature('salma', 'java-junior', '2026-11-12T13:25', 'Refusée');
candidature('salma', 'api-green', '2026-11-10T09:30', 'Présélectionnée');
candidature('salma', 'web-tanger', '2026-11-08T18:05', 'En évaluation');
candidature('salma', 'portail-cloud', '2026-11-06T12:15', 'Refusée');
candidature('salma', 'iam', '2026-11-04T08:50', 'En analyse');
candidature('salma', 'paiement', '2026-11-02T14:35', 'Refusée');
candidature('salma', 'dataviz', '2026-10-30T11:20', 'Refusée');

// 42 candidatures supplémentaires sur les offres de Nadia (48 au total pour l'espace recruteur).
const repartition = [...Array(20).fill('full-stack'), ...Array(13).fill('data-nlp'), ...Array(9).fill('java-junior')];
const aDistribuer = [...Array(10).fill(null), ...Array(8).fill('Présélectionnée'), ...Array(4).fill('Acceptée'), ...Array(20).fill('Refusée')];
repartition.forEach((offreId, i) => {
  const exigences = parId[offreId].competences;
  const id = `u${i}`;
  const rang = (i * 17) % 42;
  const maitrise = rang < 22 ? exigences.length - (i % 3) : 1 + (i % 3);
  profils[id] = profilEcole(i % ECOLES.length, Array.from({ length: maitrise }, (_, k) => exigences[(i + k) % exigences.length]), {
    experiences: i % 2 ? [{ titre: 'Stage d’application', periode: 'Été 2025', lieu: `${Object.keys(ENTREPRISES)[i % 8]}` }] : [],
    projets: [{ titre: 'Projet de fin d’année', description: 'Application réalisée en équipe de quatre étudiants.' }],
  });
  const heure = `${String(9 + (i % 9)).padStart(2, '0')}:${String((i * 7) % 60).padStart(2, '0')}`;
  candidature(id, offreId, `${ajouterJours('2026-11-26', -Math.floor(i / 3))}T${heure}`,
    aDistribuer[rang] ?? ['Soumise', 'En analyse', 'En évaluation'][i % 3]);
});

// --- Notifications -------------------------------------------------------------------
const notifications = [
  { id: 'n1', userId: 'salma', type: 'statut', titre: 'Statut mis à jour : Présélectionnée', date: d('2026-12-04T09:45'), lue: false,
    texte: 'Votre candidature pour « Stage PFE — Développeur Full-Stack React / Spring Boot » chez AtlasTech Solutions est passée au statut Présélectionnée.' },
  { id: 'n2', userId: 'salma', type: 'confirmation', titre: 'Confirmation de candidature', date: d('2026-11-28T11:30'), lue: true,
    texte: 'Votre candidature pour « Stage PFE — Ingénieur Data & NLP » chez Maroc Digital Lab a bien été enregistrée.' },
  { id: 'n3', userId: 'nadia', type: 'candidature', titre: 'Nouvelle candidature reçue', date: d('2026-11-30T17:12'), lue: false,
    texte: 'Youssef El Amrani a postulé à votre offre « Stage PFE — Développeur Full-Stack React / Spring Boot ».' },
  { id: 'n4', userId: 'karim', type: 'compte', titre: 'Nouveau compte candidat', date: d('2026-12-04T08:30'), lue: false,
    texte: 'Salma Bennani a créé un compte candidat.' },
];

// --- Événements --------------------------------------------------------------------------
export const creerEvenements = () => [
  { id: 'ensias', titre: 'Forum ENSIAS Entreprises 2026', organisateur: 'ENSIAS Rabat', type: 'Forum', date: d('2026-12-14T09:30'), lieu: 'Campus ENSIAS, Rabat',
    description: "Journée de rencontres et d'entretiens rapides entre étudiants ingénieurs et plus de 35 entreprises partenaires." },
  { id: 'technopark', titre: 'Journée Carrière Technopark', organisateur: 'Technopark Casablanca', type: 'Job Dating', date: d('2026-12-19T10:00'), lieu: 'Technopark, Casablanca',
    description: 'Sessions de recrutement dédiées aux profils Java, React, Data et Cloud pour les stages PFE et premiers emplois.' },
  { id: 'atelier-cv', titre: 'Atelier Préparation CV & Entretien', organisateur: 'AtlasTech Solutions', type: 'Webinaire', date: d('2026-12-22T18:00'), lieu: 'En ligne', enLigne: true,
    description: 'Conseils pratiques des recruteurs pour structurer votre CV technique et réussir vos entretiens de stage PFE.' },
  { id: 'salon-tanger', titre: 'Salon Digital & Data Tanger', organisateur: 'Tanger Med Tech', type: 'Forum', date: d('2027-01-08T09:00'), lieu: 'Tanger',
    description: "Rencontre annuelle des acteurs du Cloud, de la logistique intelligente et de l'ingénierie logicielle du nord du Maroc." },
];

export const creerDonnees = () => ({
  session: null,
  offres,
  utilisateurs,
  profils,
  candidatures: [...candidatures].sort((a, b) => b.date.localeCompare(a.date)),
  notifications,
  evenements: creerEvenements(),
  inscriptions: {},
});
