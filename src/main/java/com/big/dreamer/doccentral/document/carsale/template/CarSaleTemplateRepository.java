package com.big.dreamer.doccentral.document.carsale.template;

import com.big.dreamer.doccentral.document.template.EditableTemplateRepository;
import com.big.dreamer.doccentral.storage.ApplicationDirectories;
import org.springframework.stereotype.Component;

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
        migrateCatalogDefaults("car-sale", 5, "legal-authentic.txt");
        var templates = list().stream().collect(Collectors.toMap(TemplateView::name, Function.identity()));
        migrateQualityPlacement(templates.get("car-document.txt"), templates.get("terms-document.txt"));
        migrateQualityPlacement(templates.get("car-authentic.txt"), templates.get("terms-authentic.txt"));
    }

    private void migrateQualityPlacement(TemplateView vehicle, TemplateView terms) {
        String previousVehicle = previousDefault("car-sale", "v4/" + vehicle.name());
        String previousTerms = previousDefault("car-sale", "v4/" + terms.name());
        // The quality wording moves between these blocks. A customized block keeps its companion.
        if ((vehicle.usingDefault() || vehicle.content().equals(previousVehicle))
                && (terms.usingDefault() || terms.content().equals(previousTerms))) {
            migrateDefault(vehicle.name(), previousVehicle);
            migrateDefault(terms.name(), previousTerms);
        }
    }
}
