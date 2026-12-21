package com.emsi.notificationservice.pagination;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;

import java.util.List;

/**
 * Pagination côté serveur des listes : paramètres optionnels page (0, 1, 2…) et taille (100 par défaut, 200 maximum).
 * Le total est renvoyé dans l'en-tête X-Total-Count (et X-Total-Pages), le corps reste un tableau JSON.
 */
public final class Pagination {

    public static final int TAILLE_DEFAUT = 100;
    public static final int TAILLE_MAX = 200;

    private Pagination() {
    }

    public static Pageable de(Integer page, Integer taille, Sort tri) {
        int p = page == null || page < 0 ? 0 : page;
        int t = taille == null || taille < 1 ? TAILLE_DEFAUT : Math.min(taille, TAILLE_MAX);
        return PageRequest.of(p, t, tri);
    }

    public static <T> ResponseEntity<List<T>> reponse(Page<T> page) {
        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(page.getTotalElements()))
                .header("X-Total-Pages", String.valueOf(page.getTotalPages()))
                .header("X-Page", String.valueOf(page.getNumber()))
                .header("X-Page-Size", String.valueOf(page.getSize()))
                .body(page.getContent());
    }
}
