package com.emsi.iaservice.assistant;

import com.emsi.iaservice.exception.ServiceExterneIndisponibleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Appel HTTP brut de l'API Gemini (Google AI Studio). La clé reste côté serveur (GEMINI_API_KEY). */
@Component
public class GeminiClient {

    private final RestClient client;
    private final String cle;
    private final String modele;

    public GeminiClient(@Value("${gemini.api-key:${GEMINI_API_KEY:}}") String cle,
                        @Value("${gemini.model:${GEMINI_MODEL:gemini-3.5-flash-lite}}") String modele) {
        SimpleClientHttpRequestFactory usine = new SimpleClientHttpRequestFactory();
        usine.setConnectTimeout(Duration.ofSeconds(3));
        usine.setReadTimeout(Duration.ofSeconds(45));
        this.client = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com").requestFactory(usine).build();
        this.cle = cle;
        this.modele = modele;
    }

    public boolean configure() {
        return cle != null && !cle.isBlank();
    }

    /** @return le texte généré (concaténation des parties de la première réponse) */
    @SuppressWarnings("unchecked")
    public String generer(String consignes, List<Map<String, Object>> contenus, Map<String, Object> configuration) {
        if (!configure()) {
            throw new ServiceExterneIndisponibleException("Assistant IA non configuré (GEMINI_API_KEY absente)");
        }
        Map<String, Object> corps = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", consignes))),
                "contents", contenus,
                "generationConfig", configuration);
        Map<String, Object> reponse = client.post()
                .uri("/v1beta/models/{m}:generateContent", modele)
                .header("x-goog-api-key", cle)
                .contentType(MediaType.APPLICATION_JSON).body(corps)
                .retrieve().body(new ParameterizedTypeReference<>() { });
        try {
            List<Map<String, Object>> candidats = (List<Map<String, Object>>) reponse.get("candidates");
            Map<String, Object> contenu = (Map<String, Object>) candidats.get(0).get("content");
            List<Map<String, Object>> parties = (List<Map<String, Object>>) contenu.get("parts");
            StringBuilder sb = new StringBuilder();
            parties.forEach(p -> sb.append(p.getOrDefault("text", "")));
            String texte = sb.toString().trim();
            if (texte.isEmpty()) {
                throw new ServiceExterneIndisponibleException("Réponse vide du moteur IA");
            }
            return texte;
        } catch (RuntimeException e) {
            if (e instanceof ServiceExterneIndisponibleException s) {
                throw s;
            }
            throw new ServiceExterneIndisponibleException("Réponse inattendue du moteur IA");
        }
    }
}
