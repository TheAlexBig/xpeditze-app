package com.big.dreamer.doccentral.document.church.template;

import com.big.dreamer.doccentral.document.template.EditableTemplateRepository;
import com.big.dreamer.doccentral.storage.ApplicationDirectories;
import org.springframework.stereotype.Component;

@Component
public class ChurchTemplateRepository extends EditableTemplateRepository {
    public ChurchTemplateRepository(ApplicationDirectories directories) {
        super(directories.templatesDirectory("church"), "church");
    }
}
