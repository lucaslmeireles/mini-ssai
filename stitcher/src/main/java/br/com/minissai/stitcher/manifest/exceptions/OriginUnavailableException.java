package br.com.minissai.stitcher.manifest.exceptions;

public class OriginUnavailableException extends RuntimeException {
    public OriginUnavailableException() {
        super("Origin did not response");
    }
}
