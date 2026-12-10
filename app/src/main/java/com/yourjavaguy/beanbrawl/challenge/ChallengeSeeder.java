package com.yourjavaguy.beanbrawl.challenge;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import com.yourjavaguy.beanbrawl.game.Mode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

/** Seeds the challenge library from classpath:challenges/{slug}/, inserting the ones not seeded yet. */
@Component
class ChallengeSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ChallengeSeeder.class);

    private final ChallengeRepository challengeRepository;
    private final PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

    ChallengeSeeder(ChallengeRepository challengeRepository) {
        this.challengeRepository = challengeRepository;
    }

    @Override
    public void run(ApplicationArguments arguments) throws IOException {
        for (Resource descriptor : resolver.getResources("classpath*:challenges/*/challenge.properties")) {
            var folder = descriptor.createRelative(".");
            var slug = folder.getURI().toString().replaceAll("/$", "").replaceAll(".*/", "");
            if (challengeRepository.existsBySlug(slug)) {
                continue;
            }
            challengeRepository.save(load(slug, descriptor));
            log.info("Seeded challenge '{}'", slug);
        }
    }

    private Challenge load(String slug, Resource descriptor) throws IOException {
        var properties = new Properties();
        try (InputStream input = descriptor.getInputStream()) {
            properties.load(input);
        }
        var fileName = properties.getProperty("file");
        var testFileName = properties.getProperty("testFile");
        return new Challenge(null, slug,
                Mode.valueOf(properties.getProperty("mode")),
                properties.getProperty("title"),
                properties.getProperty("description"),
                Difficulty.valueOf(properties.getProperty("difficulty")),
                fileName,
                read(descriptor, fileName),
                testFileName,
                testFileName == null ? null : read(descriptor, testFileName));
    }

    private static String read(Resource descriptor, String fileName) throws IOException {
        return descriptor.createRelative(fileName).getContentAsString(StandardCharsets.UTF_8);
    }
}
