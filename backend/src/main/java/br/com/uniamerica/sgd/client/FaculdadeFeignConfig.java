package br.com.uniamerica.sgd.client;

import java.util.concurrent.TimeUnit;

import org.springframework.context.annotation.Bean;

import feign.Request;
import feign.Retryer;

/** Timeouts só deste client (sem @Configuration de propósito). */
public class FaculdadeFeignConfig {

    private static final long CONNECT_TIMEOUT_SEGUNDOS = 3;
    private static final long READ_TIMEOUT_SEGUNDOS = 5;

    @Bean
    Request.Options faculdadeRequestOptions() {
        return new Request.Options(CONNECT_TIMEOUT_SEGUNDOS, TimeUnit.SECONDS,
                READ_TIMEOUT_SEGUNDOS, TimeUnit.SECONDS, true);
    }

    /** Login não deve ser repetido automaticamente. */
    @Bean
    Retryer faculdadeRetryer() {
        return Retryer.NEVER_RETRY;
    }
}
