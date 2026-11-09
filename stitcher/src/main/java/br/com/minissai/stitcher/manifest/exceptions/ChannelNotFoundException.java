package br.com.minissai.stitcher.manifest.exceptions;

public class ChannelNotFoundException extends RuntimeException {
    public ChannelNotFoundException(String channel) {
        super("Channel" + channel + " was not found in the origin");
    }
}
