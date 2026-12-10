package com.tgv.tgv_workfloor.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Optional;
import java.util.function.Function;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriBuilder;

/**
 * Position (latitude, longitude) d'une adresse, demandée au géocodeur d'OpenStreetMap (Nominatim).
 *
 * <p>Règles d'usage du service public nominatim.openstreetmap.org : une requête par seconde au plus,
 * un User-Agent qui identifie l'application, pas d'autocomplétion (seulement à l'enregistrement d'un client).
 * Configuration : tgv.geocodage.url, tgv.geocodage.user-agent, tgv.geocodage.actif (false dans les tests).
 *
 * <p>Le service ne bloque jamais l'enregistrement : s'il ne répond pas ou ne trouve pas l'adresse,
 * le résultat est vide et le client est enregistré sans position.
 */
@Service
public class GeocodageService {

    private static final Logger LOG = LoggerFactory.getLogger(GeocodageService.class);
    private static final Duration DELAI_MAXIMAL = Duration.ofSeconds(5);

    /** Position d'une adresse, arrondie à 6 décimales (colonnes DECIMAL(9,6)). */
    public record Coordonnees(BigDecimal latitude, BigDecimal longitude) {
    }

    /** Résultat Nominatim (format jsonv2) : lat et lon sont des textes. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ResultatNominatim(String lat, String lon) {
    }

    private final RestClient client;
    private final boolean actif;

    @Autowired
    public GeocodageService(@Value("${tgv.geocodage.url:https://nominatim.openstreetmap.org}") String url,
                            @Value("${tgv.geocodage.user-agent:TGV-WorkFloor/1.0 (SAE BUT3, IUT de Rodez)}") String userAgent,
                            @Value("${tgv.geocodage.actif:true}") boolean actif) {
        SimpleClientHttpRequestFactory delais = new SimpleClientHttpRequestFactory();
        delais.setConnectTimeout(DELAI_MAXIMAL);
        delais.setReadTimeout(DELAI_MAXIMAL);
        this.client = RestClient.builder()
                .baseUrl(url)
                .requestFactory(delais)
                .defaultHeader(HttpHeaders.USER_AGENT, userAgent)
                .defaultHeader(HttpHeaders.ACCEPT_LANGUAGE, "fr")
                .build();
        this.actif = actif;
    }

    /** Pour les tests : client HTTP fourni (serveur simulé). */
    GeocodageService(RestClient client, boolean actif) {
        this.client = client;
        this.actif = actif;
    }

    /**
     * Position de l'adresse, en France.
     * D'abord une recherche structurée (voie, code postal, ville), puis, si elle ne trouve rien, une recherche
     * libre sur l'adresse complète (utile pour un lieu-dit, que Nominatim ne connaît pas comme une voie).
     * @return vide si l'adresse n'est pas trouvée, si le service ne répond pas ou s'il est désactivé
     */
    public Optional<Coordonnees> localiser(String voie, String codePostal, String ville) {
        if (!actif) {
            return Optional.empty();
        }
        try {
            Optional<Coordonnees> trouvee = chercher(uri -> uri
                    .queryParam("street", voie)
                    .queryParam("postalcode", codePostal)
                    .queryParam("city", ville));
            if (trouvee.isEmpty()) {
                String adresse = voie.replaceFirst("(?i)^lieu[- ]dit\\s+", "") + ", " + codePostal + " " + ville;
                trouvee = chercher(uri -> uri.queryParam("q", adresse));
            }
            if (trouvee.isEmpty()) {
                LOG.info("Géocodage : adresse non trouvée ({}, {} {})", voie, codePostal, ville);
            }
            return trouvee;
        } catch (RestClientException | IllegalArgumentException e) {
            LOG.warn("Géocodage indisponible pour « {}, {} {} » : {}", voie, codePostal, ville, e.getMessage());
            return Optional.empty();
        }
    }

    private Optional<Coordonnees> chercher(Function<UriBuilder, UriBuilder> criteres) {
        ResultatNominatim[] resultats = client.get()
                .uri(uri -> criteres.apply(uri.path("/search"))
                        .queryParam("countrycodes", "fr")
                        .queryParam("format", "jsonv2")
                        .queryParam("limit", 1)
                        .build())
                .retrieve()
                .body(ResultatNominatim[].class);
        if (resultats == null || resultats.length == 0) {
            return Optional.empty();
        }
        return Optional.of(new Coordonnees(arrondir(resultats[0].lat()), arrondir(resultats[0].lon())));
    }

    private static BigDecimal arrondir(String valeur) {
        return new BigDecimal(valeur).setScale(6, RoundingMode.HALF_UP);
    }
}
