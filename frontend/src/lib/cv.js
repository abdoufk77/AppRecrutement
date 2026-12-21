import { fichiers } from '../api/services';
import { nomComplet } from './format';

/** Fichiers importés pendant la session (non conservés après rechargement de la page). */
export const fichiersCv = new Map();

/** Vérifie un CV. Retourne un message d'erreur, ou null si le fichier est valide. */
export async function verifierPdf(fichier) {
  if (!fichier.name.toLowerCase().endsWith('.pdf')) return 'Le fichier doit être au format PDF.';
  if (fichier.size > 5 * 1024 * 1024) return 'Le fichier dépasse la taille maximale de 5 Mo.';
  const entete = await fichier.slice(0, 1024).text();
  return entete.includes('%PDF-') ? null : "Ce fichier n'est pas un PDF valide.";
}

/** Un PDF protégé par mot de passe ne peut pas être analysé. */
export const estProtege = async (fichier) => (await fichier.text()).includes('/Encrypt');

// --- Génération d'un PDF simple à partir du profil ------------------------
const WIN_ANSI = { '—': '\x97', '–': '\x96', '•': '\x95', '’': '\x92', œ: '\x9c', '…': '\x85' };
const encoder = (s) =>
  [...s].map((c) => WIN_ANSI[c] ?? (c.charCodeAt(0) < 256 ? c : '?')).join('').replace(/([\\()])/g, '\\$1');

function couper(texte, max) {
  const lignes = [''];
  texte.split(' ').forEach((mot) => {
    const i = lignes.length - 1;
    if (`${lignes[i]} ${mot}`.trim().length > max) lignes.push(mot);
    else lignes[i] = `${lignes[i]} ${mot}`.trim();
  });
  return lignes;
}

export function genererPdf(candidat, profil) {
  let y = 790;
  let contenu = '';
  const ecrire = (texte, { taille = 11, gras = false, couleur = '0.06 0.09 0.16', avant = 0 } = {}) => {
    y -= avant;
    couper(texte, Math.floor(950 / taille)).forEach((l) => {
      contenu += `BT /${gras ? 'F2' : 'F1'} ${taille} Tf ${couleur} rg 50 ${y} Td (${encoder(l)}) Tj ET\n`;
      y -= taille * 1.45;
    });
  };
  const rubrique = (titre, elements) => {
    if (!elements.length) return;
    ecrire(titre, { taille: 13, gras: true, couleur: '0.15 0.39 0.92', avant: 14 });
    elements.forEach((e) => {
      if (typeof e === 'string') return ecrire(e);
      ecrire([e.titre, e.periode].filter(Boolean).join(' — '), { gras: true, avant: 4 });
      if (e.lieu) ecrire(e.lieu);
      if (e.description) ecrire(e.description);
    });
  };
  ecrire(nomComplet(candidat), { taille: 22, gras: true });
  if (profil.titre) ecrire(profil.titre, { taille: 12 });
  ecrire([candidat.email, profil.telephone, profil.ville].filter(Boolean).join(' • '));
  rubrique('Formation', profil.formations);
  rubrique('Expérience', profil.experiences);
  rubrique('Projets', profil.projets);
  rubrique('Compétences', profil.competences.length ? [profil.competences.join(', ')] : []);

  const police = (n) => `<< /Type /Font /Subtype /Type1 /BaseFont /${n} /Encoding /WinAnsiEncoding >>`;
  const objets = [
    '<< /Type /Catalog /Pages 2 0 R >>',
    '<< /Type /Pages /Kids [3 0 R] /Count 1 >>',
    '<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R /F2 6 0 R >> >> >>',
    `<< /Length ${contenu.length} >>\nstream\n${contenu}\nendstream`,
    police('Helvetica'),
    police('Helvetica-Bold'),
  ];
  let pdf = '%PDF-1.4\n';
  const positions = objets.map((o, i) => {
    const p = pdf.length;
    pdf += `${i + 1} 0 obj\n${o}\nendobj\n`;
    return p;
  });
  const xref = pdf.length;
  pdf += `xref\n0 7\n0000000000 65535 f \n${positions.map((p) => `${String(p).padStart(10, '0')} 00000 n \n`).join('')}`;
  pdf += `trailer\n<< /Size 7 /Root 1 0 R >>\nstartxref\n${xref}\n%%EOF`;
  return new Blob([Uint8Array.from(pdf, (c) => c.charCodeAt(0))], { type: 'application/pdf' });
}

export function telechargerCv(candidat, profil, nom = profil.cv?.nom, cvId = profil.cv?.id) {
  // CV enregistré dans stockage-service : téléchargement direct, sauf si le fichier vient d'être importé ici.
  if (cvId && !(nom === profil.cv?.nom && fichiersCv.has(candidat.id))) {
    fichiers.telecharger(cvId, nom ?? 'CV.pdf').catch(() => {});
    return;
  }
  const blob =
    nom === profil.cv?.nom && fichiersCv.has(candidat.id)
      ? fichiersCv.get(candidat.id)
      : genererPdf(candidat, profil);
  const url = URL.createObjectURL(blob);
  const lien = document.createElement('a');
  lien.href = url;
  lien.download = nom ?? 'CV.pdf';
  lien.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
