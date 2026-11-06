package br.com.minissai.stitcher;

import br.com.minissai.stitcher.manifest.CueMarkerInjector;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;
import java.util.List;

@SpringBootApplication
public class StitcherApplication {

	public static void main(String[] args) throws IOException {
        SpringApplication.run(StitcherApplication.class, args

        );
	}

}
