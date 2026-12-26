package com.big.dreamer.doccentral.document.carsale.template;

import com.big.dreamer.doccentral.storage.ApplicationDirectories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CarSaleTemplateRepositoryTests {
    @TempDir Path directory;

    @Test
    void initializesTheResourceCatalogAndExposesItsMetadata() {
        CarSaleTemplateRepository repository = repository();
        repository.initializeTemplates();

        assertThat(repository.list()).hasSize(9)
                .allSatisfy(template -> {
                    assertThat(template.version()).isEqualTo(6);
                    assertThat(template.section()).isNotBlank();
                    assertThat(template.content()).isNotBlank();
                });
        assertThat(repository.findAll().get("parties-document.txt"))
                .contains(":sellerDocumentAppearance", ":buyerDocumentAppearance")
                .doesNotContain(":givenName");
    }

    @Test
    void validatesExactVariablesAndCanResetTemplate() {
        CarSaleTemplateRepository repository = repository();
        repository.initializeTemplates();
        String original = repository.findAll().get("terms-document.txt");

        assertThatThrownBy(() -> repository.save("terms-document.txt", original.replace(":price", "")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(":price");
        assertThatThrownBy(() -> repository.save("terms-document.txt", original + " :invented"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(":invented");

        repository.save("terms-document.txt", original + " Texto personalizado.");
        assertThat(repository.reset("terms-document.txt").usingDefault()).isTrue();
    }

    @Test
    void migratesTheStockPairAndPreservesACustomizedPair() throws IOException {
        ApplicationDirectories directories = directories();
        Path templates = directories.templatesDirectory("car-sale");
        Files.createDirectories(templates);
        for (String name : new String[]{"car-document.txt", "terms-document.txt", "car-authentic.txt", "terms-authentic.txt"}) {
            Files.writeString(templates.resolve(name), previousDefault(name));
        }
        String customTerms = previousDefault("terms-authentic.txt") + " Texto personalizado.";
        Files.writeString(templates.resolve("terms-authentic.txt"), customTerms);

        CarSaleTemplateRepository repository = new CarSaleTemplateRepository(directories);
        repository.initializeTemplates();

        var updated = repository.findAll();
        assertThat(updated.get("car-document.txt")).contains("DOMINIO: :domain; EN CALIDAD DE :garment");
        assertThat(updated.get("terms-document.txt")).startsWith("II)").doesNotContain(":garment");
        assertThat(updated.get("car-authentic.txt")).isEqualTo(previousDefault("car-authentic.txt"));
        assertThat(updated.get("terms-authentic.txt")).isEqualTo(customTerms);
    }

    private String previousDefault(String name) throws IOException {
        return new ClassPathResource("document-templates/car-sale/obsolete/v4/" + name)
                .getContentAsString(StandardCharsets.UTF_8).stripTrailing();
    }

    private CarSaleTemplateRepository repository() {
        return new CarSaleTemplateRepository(directories());
    }

    private ApplicationDirectories directories() {
        ApplicationDirectories directories = new ApplicationDirectories(
                directory.resolve("data").toString(), directory.resolve("documents").toString());
        directories.initialize();
        return directories;
    }
}
