package com.big.dreamer.doccentral.document.mutual.template;

import com.big.dreamer.doccentral.document.template.EditableTemplateRepository;
import com.big.dreamer.doccentral.storage.ApplicationDirectories;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

@Component
public class MutualTemplateRepository extends EditableTemplateRepository {
    public MutualTemplateRepository(ApplicationDirectories directories) {
        super(directories.templatesDirectory("mutual"), "mutual");
    }

    @Override
    @PostConstruct
    public synchronized void initializeTemplates() {
        super.initializeTemplates();
        migrateDefault("payment.txt", previousDefault("mutual", "payment-v3.txt"));
        migrateCatalogDefaults("mutual", 5, "authentic.txt", "contract.txt", "person.txt",
                "identified-person.txt", "public-deed.txt", "jurisdiction.txt");
    }
}
