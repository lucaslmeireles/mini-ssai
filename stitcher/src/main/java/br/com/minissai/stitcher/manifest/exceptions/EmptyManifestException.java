package br.com.minissai.stitcher.manifest.exceptions;

public class EmptyManifestException extends RuntimeException {
    public EmptyManifestException() {
        super("Empty manifest from origin");
    }
}
