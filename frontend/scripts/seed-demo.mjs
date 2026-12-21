/**
 * Données de démonstration pour le backend (comptes, offres, événements, candidatures).
 *   node scripts/seed-demo.mjs                 -> utilise http://localhost:8889 (la gateway)
 *   node scripts/seed-demo.mjs http://hote:port
 * Idempotent : ce qui existe déjà (même e-mail) n'est pas recréé. Nécessite Node 18+.
 * Les comptes d'authentification (mot de passe « Passw0rd! ») viennent de docker/keycloak/recrutement-realm.json ;
 * le script s'y connecte (client « recrutement-cli ») pour appeler la gateway avec de vrais jetons.
 */
const GW = (process.argv[2] ?? process.env.API_URL ?? 'http://localhost:8889').replace(/\/$/, '');
const KC = (process.env.KEYCLOAK_URL ?? 'http://localhost:8080').replace(/\/$/, '');
const MOT_DE_PASSE = process.env.DEMO_PASSWORD ?? 'Passw0rd!';

async function jetonDe(email) {
  const r = await fetch(`${KC}/realms/recrutement/protocol/openid-connect/token`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({ grant_type: 'password', client_id: 'recrutement-cli', username: email, password: MOT_DE_PASSE }),
  });
  if (!r.ok) throw new Error(`Connexion Keycloak impossible pour ${email} (${r.status}) : ${await r.text()}`);
  return (await r.json()).access_token;
}
let jetonCourant = await jetonDe('karim.idrissi@recruitai.ma'); // administrateur
async function enTantQue(email, action) {
  const precedent = jetonCourant;
  jetonCourant = await jetonDe(email);
  try { return await action(); } finally { jetonCourant = precedent; }
}

async function appel(methode, chemin, corps, entetes = {}) {
  const options = { method: methode, headers: { Accept: 'application/json', Authorization: `Bearer ${jetonCourant}`, ...entetes } };
  if (corps instanceof FormData) options.body = corps;
  else if (corps !== undefined) { options.headers['Content-Type'] = 'application/json'; options.body = JSON.stringify(corps); }
  const r = await fetch(GW + chemin, options);
  const texte = await r.text();
  const json = texte ? JSON.parse(texte) : null;
  if (!r.ok) throw new Error(`${methode} ${chemin} -> ${r.status} ${json?.detail ?? texte}`);
  return json;
}
const get = (c) => appel('GET', c);
const post = (c, b, h) => appel('POST', c, b, h);
const dans = (jours) => new Date(Date.now() + jours * 86400000).toISOString().slice(0, 10);
const attendre = (ms) => new Promise((r) => setTimeout(r, ms));

// --- Comptes -----------------------------------------------------------------------
async function comptes(base, liste) {
  const existants = await get(base);
  const resultat = {};
  for (const c of liste) {
    const trouve = existants.find((e) => e.email.toLowerCase() === c.email.toLowerCase());
    resultat[c.cle] = trouve ?? (await post(base, { keycloakId: `demo-${c.cle}`, nom: c.nom, prenom: c.prenom, email: c.email, telephone: c.telephone, entreprise: c.entreprise }));
    console.log(`${trouve ? '=' : '+'} ${base} ${c.email}`);
  }
  return resultat;
}

const recruteurs = await comptes('/api/recruteurs', [
  { cle: 'nadia', prenom: 'Nadia', nom: 'Benali', email: 'nadia.benali@atlastech.ma', entreprise: 'AtlasTech Solutions' },
  { cle: 'hicham', prenom: 'Hicham', nom: 'Berrada', email: 'h.berrada@marocdigitallab.ma', entreprise: 'Maroc Digital Lab' },
  { cle: 'sara', prenom: 'Sara', nom: 'Alami', email: 's.alami@finserve.ma', entreprise: 'FinServe Maghreb' },
]);
await comptes('/api/admin/administrateurs', [
  { cle: 'karim', prenom: 'Karim', nom: 'Idrissi', email: 'karim.idrissi@recruitai.ma' },
]);
const candidats = await comptes('/api/candidats', [
  { cle: 'salma', prenom: 'Salma', nom: 'Bennani', email: 'salma.bennani@etu.um5.ac.ma' },
  { cle: 'youssef', prenom: 'Youssef', nom: 'El Amrani', email: 'youssef.elamrani@etu.inpt.ac.ma' },
  { cle: 'kenza', prenom: 'Kenza', nom: 'Tazi', email: 'kenza.tazi@etu.emi.ac.ma' },
  { cle: 'omar', prenom: 'Omar', nom: 'Chraibi', email: 'omar.chraibi@etu.ensem.ac.ma' },
]);

// --- Profil de Salma + CV -------------------------------------------------------------
const salma = candidats.salma;
await appel('PUT', `/api/candidats/${salma.id}`, {
  nom: salma.nom, prenom: salma.prenom, email: salma.email, telephone: '+212 6 61 45 89 12',
  titre: 'Élève-ingénieure en Génie Logiciel — ENSIAS Rabat', ville: 'Rabat',
  disponibilite: 'Disponible pour un stage PFE (6 mois)', lienProfil: 'https://github.com/salma-bennani',
  competences: ['Java 17', 'Spring Boot', 'React', 'Tailwind CSS', 'PostgreSQL', 'Docker', 'Keycloak'],
  formations: [{ titre: 'Cycle Ingénieur — Génie Logiciel', periode: '2023–2026', lieu: 'ENSIAS — Université Mohammed V, Rabat' }],
  experiences: [{ poste: 'Stagiaire Développeuse Full-Stack', entreprise: 'Maroc Digital Lab', periode: 'Juil–Août 2025', description: "Portail interne de suivi de tickets avec React et Spring Boot." }],
  projets: [{ titre: 'Plateforme de gestion des PFE', description: 'Microservices Spring Boot + React, Keycloak, MinIO.' }],
  notifStatuts: true, notifRecommandations: true,
});
const pdf = '%PDF-1.4\n1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n2 0 obj<</Type/Pages/Kids[3 0 R]/Count 1>>endobj\n'
  + '3 0 obj<</Type/Page/Parent 2 0 R/MediaBox[0 0 595 842]/Contents 4 0 R/Resources<</Font<</F1 5 0 R>>>>>>endobj\n'
  + '4 0 obj<</Length 52>>stream\nBT /F1 18 Tf 60 780 Td (CV - Salma Bennani) Tj ET\nendstream endobj\n'
  + '5 0 obj<</Type/Font/Subtype/Type1/BaseFont/Helvetica>>endobj\ntrailer<</Root 1 0 R/Size 6>>\n%%EOF';
if (!salma.cvId) {
  const f = new FormData();
  f.append('fichier', new Blob([pdf], { type: 'application/pdf' }), 'CV_Salma_Bennani_2026.pdf');
  f.append('type', 'CV');
  const fichier = await post('/api/fichiers', f);
  await appel('PUT', `/api/candidats/${salma.id}/cv`, { cvId: fichier.id });
  console.log('+ CV de Salma');
}

// --- Offres ----------------------------------------------------------------------------
const exigences = (competences, missions) => [
  ...competences.map((libelle) => ({ type: 'COMPETENCE', libelle })),
  ...missions.map((libelle) => ({ type: 'RESPONSABILITE', libelle })),
];
const offresDemo = [
  ['nadia', 'Stage PFE — Développeur Full-Stack React / Spring Boot', 'AtlasTech Solutions', 'Casablanca', 'STAGE_PFE', 'Développement logiciel', '6 mois', 30,
    ['Java 17', 'Spring Boot', 'React', 'Tailwind CSS', 'PostgreSQL', 'Docker'],
    ['Concevoir des interfaces réactives avec React.', 'Implémenter des API REST avec Spring Boot.', 'Rédiger les tests d’intégration.'], true],
  ['hicham', 'Stage PFE — Ingénieur Data & NLP', 'Maroc Digital Lab', 'Rabat', 'STAGE_PFE', 'Data & IA', '6 mois', 25,
    ['Python', 'PyTorch', 'PostgreSQL', 'NLP', 'SQL', 'Docker'], ['Préparer les jeux de données.', 'Entraîner et évaluer des modèles.'], true],
  ['sara', 'Développeur Backend Java Junior', 'FinServe Maghreb', 'Casablanca', 'CDI', 'Développement logiciel', 'Temps plein', 40,
    ['Java 17', 'Keycloak', 'Docker', 'Microservices', 'Spring Boot'], ['Développer des microservices.', 'Participer aux revues de code.'], true],
  ['nadia', 'Stage PFE — Ingénieur DevOps CI/CD', 'AtlasTech Solutions', 'Casablanca', 'STAGE_PFE', 'Cloud & DevOps', '6 mois', 35,
    ['Docker', 'CI/CD GitHub Actions', 'Linux', 'Kubernetes'], ['Automatiser les déploiements.', 'Superviser les environnements.'], true],
  ['sara', 'Stage PFE — Développeur Backend Microservices', 'FinServe Maghreb', 'Casablanca', 'STAGE_PFE', 'Développement logiciel', '6 mois', 28,
    ['Java 17', 'Spring Boot', 'Docker'], ['Concevoir des API REST.', 'Écrire des tests unitaires.'], true],
  ['hicham', 'Ingénieur Data Pipelines', 'Maroc Digital Lab', 'Rabat', 'CDI', 'Data & IA', 'Temps plein', 45,
    ['Python', 'SQL', 'Docker'], ['Construire des pipelines de données fiables.'], true],
  ['nadia', 'Stage — Sécurité applicative', 'AtlasTech Solutions', 'Casablanca', 'STAGE', 'Cybersécurité', '4 mois', 20,
    ['Keycloak', 'Java 17', 'Réseaux'], ['Auditer les applications.', 'Rédiger les rapports de sécurité.'], true],
  ['nadia', 'Stage PFE — Ingénieur QA Automatisation', 'AtlasTech Solutions', 'Casablanca', 'STAGE_PFE', 'Développement logiciel', '6 mois', 50,
    ['Java 17', 'Selenium', 'Tests JUnit / Mockito'], ['Automatiser les scénarios de test.'], false],
];
const deja = await get('/api/offres');
const offres = {};
for (const [rec, titre, entreprise, ville, typeContrat, domaine, duree, jours, competences, missions, publier] of offresDemo) {
  let o = deja.find((x) => x.titre === titre && x.entreprise === entreprise);
  if (!o) {
    o = await post('/api/offres', {
      recruteurId: recruteurs[rec].id, titre, entreprise, ville, typeContrat, domaine, duree,
      niveauEtude: 'Bac +5 (Ingénieur / Master)', dateLimite: dans(jours),
      description: `${entreprise} renforce ses équipes à ${ville}. Vous rejoindrez le pôle ${domaine} et contribuerez à un projet concret, encadré par un ingénieur expérimenté.`,
      exigences: exigences(competences, missions),
    });
    if (publier) o = await appel('PATCH', `/api/offres/${o.id}/publier`);
    console.log('+ offre', titre);
  } else console.log('= offre', titre);
  offres[titre] = o;
}

// --- Événements -----------------------------------------------------------------------------
const evts = await get('/api/evenements');
const evenementsDemo = [
  ['Forum ENSIAS Entreprises 2027', 'ENSIAS Rabat', 'FORUM', 12, '09:30', 'Campus ENSIAS, Rabat', false, "Rencontres et entretiens rapides avec plus de 35 entreprises partenaires."],
  ['Journée Carrière Technopark', 'Technopark Casablanca', 'JOB_DATING', 18, '10:00', 'Technopark, Casablanca', false, 'Sessions de recrutement pour les profils Java, React, Data et Cloud.'],
  ['Atelier Préparation CV & Entretien', 'AtlasTech Solutions', 'WEBINAIRE', 8, '18:00', 'En ligne', true, 'Conseils de recruteurs pour structurer votre CV technique.'],
  ['Salon Digital & Data Tanger', 'Tanger Med Tech', 'FORUM', 30, '09:00', 'Tanger', false, 'Rencontre des acteurs du Cloud, de la logistique intelligente et du logiciel.'],
];
for (const [titre, organisateur, type, jours, heure, lieu, enLigne, description] of evenementsDemo) {
  if (evts.some((e) => e.titre === titre)) { console.log('= événement', titre); continue; }
  await post('/api/evenements', { titre, organisateur, type, dateEvenement: `${dans(jours)}T${heure}:00`, lieu, enLigne, description });
  console.log('+ événement', titre);
}

// --- Candidatures (la saga s'exécute en arrière-plan) --------------------------------------------
const existantes = await get('/api/candidatures/vue');
const aDeposer = [
  ['salma', 'Stage PFE — Développeur Full-Stack React / Spring Boot', 'demo-salma-fullstack'],
  ['salma', 'Stage PFE — Ingénieur Data & NLP', 'demo-salma-nlp'],
  ['youssef', 'Stage PFE — Développeur Full-Stack React / Spring Boot', 'demo-youssef-fullstack'],
  ['kenza', 'Stage PFE — Ingénieur Data & NLP', 'demo-kenza-nlp'],
];
for (const [cle, titre, cleIdempotence] of aDeposer) {
  const c = candidats[cle];
  const o = offres[titre];
  if (existantes.some((x) => x.candidatId === c.id && x.offreId === o.id)) { console.log('= candidature', cle, titre); continue; }
  try {
    const cvId = cle === 'salma' ? (await get(`/api/candidats/${c.id}`)).cvId : null;
    await enTantQue(c.email, () => post('/api/candidatures', { candidatId: c.id, offreId: o.id, cvId, message: null }, { idempotencyKey: cleIdempotence }));
    console.log('+ candidature', cle, titre);
  } catch (e) { console.warn('! candidature', cle, e.message); }
}

// Résultat d'analyse simulé pour les candidatures dont l'analyse a démarré (rôle du moteur IA externe)
console.log("… attente de la saga (analyses démarrées par ia-service)");
for (let essai = 0; essai < 20; essai += 1) {
  const analyses = await get('/api/ia/analyses?statut=EN_COURS').catch(() => []);
  const vues = await get('/api/candidatures/vue');
  for (const a of analyses) {
    const v = vues.find((x) => x.id === a.candidatureId);
    const score = 55 + (a.candidatureId.charCodeAt(1) % 40);
    try {
      await appel('PUT', `/api/ia/analyses/${a.id}/resultat`, {
        competences: ['Java 17', 'Spring Boot', 'React', 'PostgreSQL', 'Docker'].slice(0, 3 + (score % 3)),
        score,
        justification: `Le CV couvre une grande partie des compétences demandées pour « ${v?.offreTitre ?? "l'offre"} ».`,
      });
      console.log('+ résultat d’analyse', a.id, score);
    } catch (e) { console.warn('! analyse', e.message); }
  }
  if (aDeposer.every(([cle, titre]) => vues.some((x) => x.candidatId === candidats[cle].id && x.offreId === offres[titre].id && x.statut !== 'EN_ATTENTE_OFFRE'))) break;
  await attendre(2000);
}
console.log('\nTerminé. Comptes de démonstration : nadia.benali@atlastech.ma (recruteur), salma.bennani@etu.um5.ac.ma (candidat), karim.idrissi@recruitai.ma (administrateur).');
