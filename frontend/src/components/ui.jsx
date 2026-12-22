import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { ChevronRight, Inbox, Search, TriangleAlert } from 'lucide-react';
import { TONS } from '../data/constantes';

const cx = (...c) => c.filter(Boolean).join(' ');

// --- Boutons ---------------------------------------------------------------
const VARIANTES = {
  primaire: 'bg-primary text-on-primary hover:bg-primary-hover',
  secondaire: 'border border-outline bg-surface text-on-surface hover:bg-surface-muted',
  ia: 'border border-primary bg-primary-soft text-on-primary-soft hover:bg-primary hover:text-on-primary',
  succes: 'bg-success text-on-success hover:opacity-90',
  danger: 'bg-error text-on-error hover:opacity-90',
};
const TAILLES = {
  sm: 'px-3 py-1.5 text-label-sm',
  md: 'px-3.5 py-2 text-label-md',
  lg: 'px-4 py-2.5 text-label-lg',
};

/** Bouton, ou lien si `to` est fourni. */
export function Bouton({ to, variante = 'primaire', taille = 'md', icone: Icone, className, children, ...props }) {
  const classes = cx(
    'inline-flex items-center justify-center gap-2 rounded shrink-0',
    'disabled:bg-surface-muted disabled:text-text-muted disabled:border-outline disabled:cursor-not-allowed disabled:opacity-100',
    VARIANTES[variante],
    TAILLES[taille],
    className,
  );
  const contenu = (
    <>
      {Icone && <Icone className="w-4 h-4" aria-hidden="true" />}
      {children}
    </>
  );
  return to ? (
    <Link to={to} className={classes} {...props}>{contenu}</Link>
  ) : (
    <button type="button" className={classes} {...props}>{contenu}</button>
  );
}

const TONS_ICONE = {
  neutre: 'text-text-secondary hover:bg-surface-muted hover:text-on-surface',
  alerte: 'text-warning hover:bg-warning-soft',
  succes: 'text-success hover:bg-success-soft',
  erreur: 'text-error hover:bg-error-soft',
};

export function BoutonIcone({ to, icone: Icone, label, ton = 'neutre', ...props }) {
  const classes = cx('inline-flex p-1.5 rounded disabled:opacity-40 disabled:pointer-events-none', TONS_ICONE[ton]);
  const contenu = <Icone className="w-4 h-4" aria-hidden="true" />;
  return to ? (
    <Link to={to} aria-label={label} title={label} className={classes}>{contenu}</Link>
  ) : (
    <button type="button" aria-label={label} title={label} className={classes} {...props}>{contenu}</button>
  );
}

export const Lien = ({ className, ...props }) => (
  <Link className={cx('text-label-md text-primary hover:underline shrink-0', className)} {...props} />
);

// --- Surfaces ----------------------------------------------------------------
export function Carte({ as: Balise = 'section', className, ...props }) {
  return <Balise className={cx('bg-surface border border-outline rounded shadow-sm', className)} {...props} />;
}

const FONDS = {
  neutre: 'bg-surface-muted text-on-surface-muted',
  primaire: 'bg-primary-soft text-on-primary-soft',
  info: 'bg-info-soft text-on-info-soft',
  succes: 'bg-success-soft text-on-success-soft',
  alerte: 'bg-warning-soft text-on-warning-soft',
  erreur: 'bg-error-soft text-on-error-soft',
};

/** Pastille de statut : la couleur est déduite du libellé, ou imposée par `ton`. */
export function Badge({ children, ton, className }) {
  return (
    <span className={cx('inline-flex items-center px-2.5 py-0.5 rounded-full text-label-sm whitespace-nowrap', FONDS[ton ?? TONS[children] ?? 'neutre'], className)}>
      {children}
    </span>
  );
}

export function Etiquettes({ items, ton = 'neutre', petites = false }) {
  return (
    <ul className={cx('flex flex-wrap', petites ? 'gap-1.5' : 'gap-2')}>
      {items.map((c) => (
        <li key={c} className={cx(FONDS[ton], petites ? 'text-label-sm px-2 py-0.5 rounded-sm' : 'text-label-md px-3 py-1 rounded')}>
          {c}
        </li>
      ))}
    </ul>
  );
}

export function IconeFond({ icone: Icone, ton = 'primaire', taille = 'md', rond = false, className }) {
  const dims = { sm: 'w-8 h-8', md: 'w-10 h-10', lg: 'w-12 h-12' }[taille];
  const picto = { sm: 'w-4 h-4', md: 'w-5 h-5', lg: 'w-6 h-6' }[taille];
  return (
    <span className={cx('inline-flex items-center justify-center shrink-0', rond ? 'rounded-full' : 'rounded', dims, ton === 'primaire' ? 'bg-primary-soft text-primary' : FONDS[ton], className)}>
      <Icone className={picto} aria-hidden="true" />
    </span>
  );
}

export function Statistiques({ items }) {
  return (
    <section aria-label="Indicateurs" className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      {items.map(({ libelle, valeur, icone, ton }) => (
        <Carte as="article" key={libelle} className="p-5 flex flex-col gap-2">
          <div className="flex items-center justify-between gap-2">
            <h3 className="text-label-md text-text-secondary">{libelle}</h3>
            <IconeFond icone={icone} ton={ton} taille="sm" />
          </div>
          <p className="text-headline-lg text-on-surface tabular-nums">{valeur}</p>
        </Carte>
      ))}
    </section>
  );
}

export function CarteLien({ to, icone, titre, texte }) {
  return (
    <Link to={to} className="bg-surface border border-outline rounded p-5 shadow-sm hover:border-primary flex items-center justify-between gap-4">
      <span className="flex items-center gap-4 min-w-0">
        <IconeFond icone={icone} />
        <span className="min-w-0">
          <span className="block text-title-md text-on-surface">{titre}</span>
          <span className="block text-body-sm text-text-secondary break-words">{texte}</span>
        </span>
      </span>
      <ChevronRight className="w-5 h-5 text-text-muted shrink-0" aria-hidden="true" />
    </Link>
  );
}

export function Alerte({ ton = 'primaire', icone: Icone, titre, children, role }) {
  return (
    <div role={role} className={cx('p-4 rounded border border-outline flex items-start gap-3 animate-entree', FONDS[ton])}>
      <Icone className="w-5 h-5 shrink-0 mt-0.5" aria-hidden="true" />
      <div>
        {titre && <p className="text-label-md">{titre}</p>}
        <div className="text-body-sm">{children}</div>
      </div>
    </div>
  );
}

export function Vide({ titre, children }) {
  return (
    <div className="p-10 flex flex-col items-center text-center gap-2">
      <IconeFond icone={Inbox} ton="neutre" rond taille="lg" />
      <p className="text-title-md text-on-surface">{titre}</p>
      {children && <div className="text-body-sm text-text-secondary">{children}</div>}
    </div>
  );
}

export function Progression({ valeur, label }) {
  return (
    <div role="progressbar" aria-valuenow={valeur} aria-valuemin={0} aria-valuemax={100} aria-label={label} className="w-full h-2 rounded-full bg-surface-muted overflow-hidden">
      <div className="h-full bg-primary rounded-full" style={{ width: `${valeur}%` }} />
    </div>
  );
}

export function FilAriane({ items }) {
  return (
    <nav aria-label="Fil d'Ariane" className="flex flex-wrap items-center gap-2 text-body-sm text-text-muted">
      {items.map(({ label, to }, i) => (
        <span key={label} className="inline-flex items-center gap-2">
          {i > 0 && <ChevronRight className="w-4 h-4 shrink-0" aria-hidden="true" />}
          {to ? <Link to={to} className="hover:text-primary">{label}</Link> : <span aria-current="page" className="text-on-surface">{label}</span>}
        </span>
      ))}
    </nav>
  );
}

// --- Formulaires ---------------------------------------------------------------
const CHAMP =
  'w-full py-2.5 rounded border border-outline bg-surface text-on-surface placeholder:text-text-muted text-body-md focus:border-primary focus:ring-2 focus:ring-primary/20 focus:outline-none';

export function Saisie({ icone: Icone, className, ...props }) {
  if (!Icone) return <input className={cx(CHAMP, 'px-3', className)} {...props} />;
  return (
    <span className={cx('relative flex items-center', className)}>
      <Icone className="absolute left-3 w-4 h-4 text-text-muted pointer-events-none" aria-hidden="true" />
      <input className={cx(CHAMP, 'pl-9 pr-3')} {...props} />
    </span>
  );
}

export const Recherche = ({ valeur, onChange, label, className, ...props }) => (
  <Saisie type="search" icone={Search} aria-label={label} value={valeur} onChange={(e) => onChange(e.target.value)} className={className} {...props} />
);

export function Selection({ options, vide, className, onChange, ...props }) {
  return (
    <select className={cx(CHAMP, 'pl-3 pr-9', className)} onChange={(e) => onChange?.(e.target.value)} {...props}>
      {vide && <option value="">{vide}</option>}
      {options.map((o) => {
        const [valeur, libelle] = Array.isArray(o) ? o : [o, o];
        return <option key={valeur} value={valeur}>{libelle}</option>;
      })}
    </select>
  );
}

export const ZoneTexte = ({ className, ...props }) => <textarea rows={4} className={cx(CHAMP, 'px-3', className)} {...props} />;

export function Champ({ label, erreur, className, children }) {
  return (
    <label className={cx('flex flex-col gap-1.5', className)}>
      <span className="text-label-md text-on-surface">{label}</span>
      {children}
      {erreur && <span role="alert" className="text-body-sm text-error">{erreur}</span>}
    </label>
  );
}

/** Lit un formulaire non contrôlé sous forme d'objet (textes sans espaces superflus). */
export const lireFormulaire = (form) =>
  Object.fromEntries([...new FormData(form)].map(([k, v]) => [k, typeof v === 'string' ? v.trim() : v]));

// --- Tableau -------------------------------------------------------------------
/** colonnes : [{ titre, rendu(ligne), classe?, droite? }] */
export function Tableau({ colonnes, lignes, vide, parPage }) {
  const [page, setPage] = useState(1);
  const pages = parPage ? Math.max(1, Math.ceil(lignes.length / parPage)) : 1;
  const courante = Math.min(page, pages);
  const visibles = parPage ? lignes.slice((courante - 1) * parPage, courante * parPage) : lignes;
  return (
    <div className="flex flex-col gap-4">
      <Carte as="div" className="overflow-x-auto">
        {lignes.length === 0 ? (
          <Vide titre={vide ?? 'Aucun résultat'} />
        ) : (
          <table style={{ minWidth: colonnes.length * 130 }} className="w-full text-left border-collapse">
            <thead className="bg-background border-b border-outline">
              <tr>
                {colonnes.map((c) => (
                  <th key={c.titre} scope="col" className={cx('px-4 py-3 text-label-md text-text-secondary whitespace-nowrap', c.droite && 'text-right', c.centre && 'text-center')}>
                    {c.titre}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y divide-outline">
              {visibles.map((l) => (
                <tr key={l.id} className="hover:bg-background">
                  {colonnes.map((c) => (
                    <td key={c.titre} className={cx('px-4 py-3.5 text-body-md', c.classe ?? 'text-text-secondary', c.droite && 'text-right whitespace-nowrap', c.centre && 'text-center')}>
                      {c.rendu(l)}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </Carte>
      {pages > 1 && <Pagination page={courante} pages={pages} total={lignes.length} parPage={parPage} onChange={setPage} />}
    </div>
  );
}

export function Pagination({ page, pages, total, parPage, onChange, nom = '' }) {
  const numeros = [...new Set([1, page - 1, page, page + 1, pages])].filter((n) => n >= 1 && n <= pages);
  const bouton = 'px-3 py-1.5 rounded border border-outline bg-surface text-on-surface hover:bg-surface-muted text-label-md tabular-nums disabled:bg-surface-muted disabled:text-text-muted disabled:cursor-not-allowed';
  return (
    <nav aria-label="Pagination" className="flex flex-wrap items-center justify-between gap-3 bg-surface border border-outline rounded px-4 py-3 shadow-sm">
      <span className="text-body-sm text-text-secondary tabular-nums">
        Affichage {(page - 1) * parPage + 1}–{Math.min(page * parPage, total)} sur {total} {nom}
      </span>
      <div className="flex flex-wrap items-center gap-1.5">
        <button type="button" className={bouton} disabled={page === 1} onClick={() => onChange(page - 1)}>Précédent</button>
        {numeros.map((n, i) => (
          <span key={n} className="inline-flex items-center gap-1.5">
            {i > 0 && n - numeros[i - 1] > 1 && <span className="text-text-muted">…</span>}
            {n === page ? (
              <button type="button" aria-current="page" className="px-3 py-1.5 rounded border border-primary bg-primary text-on-primary text-label-md tabular-nums">{n}</button>
            ) : (
              <button type="button" aria-label={`Page ${n}`} className={bouton} onClick={() => onChange(n)}>{n}</button>
            )}
          </span>
        ))}
        <button type="button" className={bouton} disabled={page === pages} onClick={() => onChange(page + 1)}>Suivant</button>
      </div>
    </nav>
  );
}

// --- Fenêtres modales -------------------------------------------------------------
export function Modale({ titre, onFermer, large = false, plein = false, children }) {
  const ref = useRef(null);
  useEffect(() => {
    const dialogue = ref.current;
    dialogue.showModal();
    // Sans champ à remplir, le focus reste sur la fenêtre pour que la touche Échap fonctionne.
    (dialogue.querySelector('input, textarea, select') ?? dialogue).focus();
    return () => dialogue.close();
  }, []);
  return (
    <dialog
      ref={ref}
      tabIndex={-1}
      aria-label={titre}
      onCancel={(e) => { e.preventDefault(); onFermer(); }}
      onMouseDown={(e) => e.target === ref.current && onFermer()}
      className={cx('w-[calc(100%-2rem)] rounded border border-outline bg-surface text-on-surface shadow-lg outline-none backdrop:bg-on-surface/40 animate-entree', plein ? 'max-w-5xl' : large ? 'max-w-2xl' : 'max-w-md')}
    >
      <div className="p-6 flex flex-col gap-4">
        <h2 className="text-title-md">{titre}</h2>
        {children}
      </div>
    </dialog>
  );
}

export function Confirmation({ titre, children, action = 'Confirmer', danger = false, onConfirmer, onFermer }) {
  return (
    <Modale titre={titre} onFermer={onFermer}>
      <div className="flex items-start gap-3">
        {danger && <IconeFond icone={TriangleAlert} ton="erreur" rond />}
        <p className="text-body-sm text-text-secondary">{children}</p>
      </div>
      <div className="flex flex-wrap items-center justify-end gap-3 pt-2">
        <Bouton variante="secondaire" onClick={onFermer}>Annuler</Bouton>
        <Bouton variante={danger ? 'danger' : 'primaire'} onClick={() => { onConfirmer(); onFermer(); }}>{action}</Bouton>
      </div>
    </Modale>
  );
}
