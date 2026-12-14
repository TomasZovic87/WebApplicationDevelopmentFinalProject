package com.zovic.clublocker.fitting;

import com.zovic.clublocker.fitting.FittingDtos.ApiError;
import com.zovic.clublocker.fitting.FittingDtos.FittingRequest;
import com.zovic.clublocker.fitting.FittingDtos.FittingSession;
import com.zovic.clublocker.fitting.FittingDtos.FittingSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Every call Club Locker makes to the Fitting Service goes through here, using RestTemplate.
 *
 * Nothing in this class throws. Each method returns a ServiceResult:
 *  - HttpStatusCodeException (the service answered 4xx/5xx) becomes "rejected" with its message;
 *  - any other RestClientException (connection refused, timeout, bad response) becomes "offline".
 * The pages then show a status banner and the rest of Club Locker keeps working.
 */
@Service
public class FittingClient {

    private static final Logger log = LoggerFactory.getLogger(FittingClient.class);
    private static final String FITTINGS = "/api/fittings";

    private final RestTemplate rest;
    private final String baseUrl;

    public FittingClient(RestTemplate fittingRestTemplate,
                         @Value("${fitting.service.url}") String baseUrl) {
        this.rest = fittingRestTemplate;
        this.baseUrl = baseUrl;
    }

    /** Shown in the offline banner so it is clear which address was tried. */
    public String getBaseUrl() {
        return baseUrl;
    }

    // ---------- reads ----------

    /** GET /api/fittings/summary - grouped statistics worked out by the service. */
    public ServiceResult<FittingSummary> summary(String golfer, String clubType) {
        URI uri = UriComponentsBuilder.fromHttpUrl(baseUrl).path(FITTINGS + "/summary")
                .queryParamIfPresent("golfer", blankToEmpty(golfer))
                .queryParamIfPresent("clubType", blankToEmpty(clubType))
                .encode().build().toUri();
        return call("load the fitting summary", () -> rest.getForObject(uri, FittingSummary.class));
    }

    /** GET /api/fittings - newest first, optionally filtered and limited. */
    public ServiceResult<List<FittingSession>> search(String golfer, String clubType, Long clubId, Integer limit) {
        // A full, encoded URI (not a template), so text typed into a filter is always sent as plain data
        URI uri = UriComponentsBuilder.fromHttpUrl(baseUrl).path(FITTINGS)
                .queryParamIfPresent("golfer", blankToEmpty(golfer))
                .queryParamIfPresent("clubType", blankToEmpty(clubType))
                .queryParamIfPresent("clubId", Optional.ofNullable(clubId))
                .queryParamIfPresent("limit", Optional.ofNullable(limit))
                .encode().build().toUri();
        return call("load fitting sessions", () -> {
            FittingSession[] body = rest.getForObject(uri, FittingSession[].class);
            return body == null ? List.of() : Arrays.asList(body);
        });
    }

    /** Sessions recorded for one Club Locker club. */
    public ServiceResult<List<FittingSession>> forClub(Long clubId) {
        return search(null, null, clubId, null);
    }

    // ---------- writes ----------

    /** POST /api/fittings - the service scores the session and returns it. */
    public ServiceResult<FittingSession> create(FittingRequest request) {
        return call("save the fitting", () -> rest.postForObject(FITTINGS, request, FittingSession.class));
    }

    /** DELETE /api/fittings/{id} */
    public ServiceResult<Boolean> delete(Long id) {
        return call("delete the fitting", () -> {
            rest.delete(FITTINGS + "/{id}", id);
            return Boolean.TRUE;
        });
    }

    // ---------- error handling ----------

    private <T> ServiceResult<T> call(String action, RemoteCall<T> remoteCall) {
        try {
            return ServiceResult.ok(remoteCall.run());
        } catch (HttpStatusCodeException e) {
            // The service is up but said no (400 validation, 404 not found, 500...)
            ApiError body = readError(e);
            String message = body != null && body.message() != null
                    ? body.message()
                    : "The Fitting Service answered " + e.getStatusCode().value() + ".";
            log.warn("Fitting Service refused to {}: {} {}", action, e.getStatusCode(), message);
            if (e.getStatusCode().is5xxServerError()) {
                return ServiceResult.offline("The Fitting Service had an internal error and could not " + action + ".");
            }
            Map<String, String> fields = body != null ? body.fieldErrors() : Map.of();
            return ServiceResult.rejected(message, fields);
        } catch (RestClientException e) {
            // Connection refused, timeout, unreadable response: treat the service as offline
            log.warn("Fitting Service unreachable at {} ({}): {}", baseUrl, action, e.getMessage());
            return ServiceResult.offline("Could not " + action + ": the Fitting Service at " + baseUrl + " is not responding.");
        }
    }

    private static ApiError readError(HttpStatusCodeException e) {
        try {
            return e.getResponseBodyAs(ApiError.class);
        } catch (RuntimeException ignored) {
            return null;   // not JSON - fall back to the status code
        }
    }

    private static Optional<String> blankToEmpty(String value) {
        return value == null || value.isBlank() ? Optional.empty() : Optional.of(value.trim());
    }

    @FunctionalInterface
    private interface RemoteCall<T> {
        T run();
    }
}
