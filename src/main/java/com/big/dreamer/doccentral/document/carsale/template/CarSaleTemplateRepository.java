package com.big.dreamer.doccentral.document.carsale.template;

import com.big.dreamer.doccentral.document.DocumentGenerationException;
import com.big.dreamer.doccentral.document.template.EditableTemplateRepository;
import com.big.dreamer.doccentral.storage.ApplicationDirectories;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class CarSaleTemplateRepository extends EditableTemplateRepository {
    public CarSaleTemplateRepository(ApplicationDirectories directories) {
        super(directories.templatesDirectory("car-sale"), "car-sale");
    }

    @Override
    public synchronized void initializeTemplates() {
        super.initializeTemplates();
        var templates = list().stream().collect(Collectors.toMap(TemplateView::name, Function.identity()));
        migrateQualityPlacement(templates.get("car-document.txt"), templates.get("terms-document.txt"));
        migrateQualityPlacement(templates.get("car-authentic.txt"), templates.get("terms-authentic.txt"));
    }

    private void migrateQualityPlacement(TemplateView vehicle, TemplateView terms) {
        String previousVehicle = previousDefault(vehicle.name());
        String previousTerms = previousDefault(terms.name());
        // The quality wording moves between these blocks. A customized block keeps its companion.
        if ((vehicle.usingDefault() || vehicle.content().equals(previousVehicle))
                && (terms.usingDefault() || terms.content().equals(previousTerms))) {
            migrateDefault(vehicle.name(), previousVehicle);
            migrateDefault(terms.name(), previousTerms);
        }
    }

    private String previousDefault(String name) {
        try {
            return new ClassPathResource("document-templates/car-sale/obsolete/v4/" + name)
                    .getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new DocumentGenerationException("No se pudo leer la plantilla predeterminada anterior.", exception);
        }
    }
}
