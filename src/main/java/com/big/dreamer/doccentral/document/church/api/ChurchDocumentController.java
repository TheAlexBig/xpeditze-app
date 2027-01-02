package com.big.dreamer.doccentral.document.church.api;

import com.big.dreamer.doccentral.document.DocumentDownloadResponse;
import com.big.dreamer.doccentral.document.DocumentFormat;
import com.big.dreamer.doccentral.document.DocumentGenerationCoordinator;
import com.big.dreamer.doccentral.document.church.model.ChurchRequest;
import com.big.dreamer.doccentral.document.church.model.ChurchRequest.Output;
import com.big.dreamer.doccentral.document.church.service.ChurchDocumentService;
import com.big.dreamer.doccentral.document.history.model.GeneratedDocumentMetadata.ChurchArtifact;
import com.big.dreamer.doccentral.document.history.service.GeneratedDocumentHistoryRepository;
import com.big.dreamer.doccentral.license.service.LicenseService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/documents/church")
public class ChurchDocumentController {
    private final ChurchDocumentService service;
    private final DocumentGenerationCoordinator coordinator;
    private final GeneratedDocumentHistoryRepository history;
    private final LicenseService license;

    public ChurchDocumentController(ChurchDocumentService service, DocumentGenerationCoordinator coordinator,
                                    GeneratedDocumentHistoryRepository history, LicenseService license) {
        this.service = service;
        this.coordinator = coordinator;
        this.history = history;
        this.license = license;
    }

    @PostMapping("/history")
    public ResponseEntity<byte[]> generate(@Valid @RequestBody GenerationRequest request,
                                           @RequestParam(defaultValue = "docx") String format) {
        license.requireActive();
        DocumentFormat selected = DocumentFormat.from(format);
        var document = service.assemble(request.documento(), request.output());
        var artifact = new ChurchArtifact(request.documento(), request.output(), document);
        return DocumentDownloadResponse.from(coordinator.generate("iglesia", "", selected,
                () -> service.render(document, selected),
                (fileName, createdAt) -> history.saveChurch(fileName, createdAt, artifact, request.borrador())));
    }

    public record GenerationRequest(@NotNull @Valid ChurchRequest documento,
                                    @NotNull Output output, Map<String, Object> borrador) {}
}
