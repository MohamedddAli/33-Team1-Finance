package com.team33.financetracker.account.client;

import com.team33.financetracker.account.exception.RemoteResourceNotFoundException;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.stereotype.Component;

@Component
public class FeignErrorDecoder implements ErrorDecoder {

    private final ErrorDecoder defaultDecoder = new Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        if (response.status() == 404) {
            return new RemoteResourceNotFoundException(
                    "Remote resource not found (404) for: " + methodKey);
        }
        return defaultDecoder.decode(methodKey, response);
    }
}
