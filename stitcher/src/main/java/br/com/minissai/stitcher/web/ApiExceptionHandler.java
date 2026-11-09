package br.com.minissai.stitcher.web;


import br.com.minissai.stitcher.manifest.exceptions.ChannelNotFoundException;
import br.com.minissai.stitcher.manifest.exceptions.EmptyManifestException;
import br.com.minissai.stitcher.manifest.exceptions.OriginUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;


@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ChannelNotFoundException.class)
    public ProblemDetail handleChannelNotFound(ChannelNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(OriginUnavailableException.class)
    public ProblemDetail handleOriginUnavailable(OriginUnavailableException ex) {
        log.warn("Origem indisponível: {}", ex.getMessage(), ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, ex.getMessage());
    }

    @ExceptionHandler(EmptyManifestException.class)
    public ProblemDetail handleEmptyManifest(EmptyManifestException ex) {
        log.warn("Origem devolveu manifesto vazio: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, ex.getMessage());
    }
}