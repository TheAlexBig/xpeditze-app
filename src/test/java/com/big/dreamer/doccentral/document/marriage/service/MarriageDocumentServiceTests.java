package com.big.dreamer.doccentral.document.marriage.service;

import com.big.dreamer.doccentral.document.marriage.model.MarriageDetails;
import com.big.dreamer.doccentral.document.marriage.model.MarriageDocumentRequest;
import com.big.dreamer.doccentral.document.marriage.model.MarriageParent;
import com.big.dreamer.doccentral.document.marriage.model.MarriageParty;
import com.big.dreamer.doccentral.document.marriage.model.RecognizedChild;
import com.big.dreamer.doccentral.document.marriage.template.MarriageTemplateRepository;
import com.big.dreamer.doccentral.document.render.LegalDocumentRenderer;
import com.big.dreamer.doccentral.storage.ApplicationDirectories;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static com.big.dreamer.doccentral.document.marriage.service.MarriageRulesServiceTests.*;
import static org.assertj.core.api.Assertions.assertThat;

class MarriageDocumentServiceTests {
    @TempDir Path directory;

    @Test
    void generatesPremaritalActMarriageInstrumentAndRegistrationControlInWordAndPdf() throws Exception {
        MarriageTemplateRepository templates = new MarriageTemplateRepository(new ApplicationDirectories(
                directory.resolve("data").toString(), directory.resolve("documents").toString()));
        templates.initializeTemplates();
        MarriageDocumentService service = new MarriageDocumentService(
                templates, new MarriageRulesService(), new LegalDocumentRenderer());
        var locations = new MarriageDetails(
                LocalDate.of(2026, 9, 8), "DIEZ HORAS", "San Salvador", "San Salvador",
                LocalDate.of(2026, 9, 10), "DIECISÉIS HORAS", "Santa Tecla", "La Libertad",
                12, null, false, "", "", false, "", null);
        MarriageDocumentRequest request = request(
                party("Femenino", "SINGLE", LocalDate.of(1990, 1, 1)),
                party("Masculino", "SINGLE", LocalDate.of(1990, 1, 1)),
                witnesses(), locations, List.of(
                        new RecognizedChild("HIJO UNO", "PARTIDA UNO"),
                        new RecognizedChild("HIJO DOS", "PARTIDA DOS")));

        assertThat(service.assemble(request).sections()).extracting(section -> section.text())
                .anySatisfy(text -> assertThat(text).contains(
                        "ACTA PREMATRIMONIAL", "COMUNIDAD DIFERIDA", "HIJO UNO", "HIJO DOS",
                        "MADRE, EMPLEADA, del domicilio del distrito de San Salvador, departamento de San Salvador")
                        .doesNotContain("temporalmente en el departamento"))
                .anySatisfy(text -> assertThat(text).contains(
                        "NÚMERO DOCE", "SÍ, QUIERO", "TESTIGO UNO", "HIJO UNO", "HIJO DOS",
                        "del departamento de San Salvador, y temporalmente en el departamento de La Libertad"))
                .anySatisfy(text -> assertThat(text).contains("HOJA DE CONTROL", "quince días hábiles"));
        assertThat(service.assemble(request).sections().getFirst().signatures())
                .extracting(signature -> signature.title())
                .contains("NOTARIO AUTORIZANTE");
        try (var word = new XWPFDocument(new ByteArrayInputStream(service.createDocument(request)));
             var pdf = Loader.loadPDF(service.createPdfDocument(request))) {
            assertThat(word.getParagraphs()).anySatisfy(paragraph ->
                    assertThat(paragraph.getText()).contains("del domicilio del distrito de San Salvador"));
            assertThat(new PDFTextStripper().getText(pdf).replaceAll("\\s+", " "))
                    .contains("del domicilio del distrito de San Salvador");
        }
    }

    @Test
    void rendersForeignParentDomicileWithoutSalvadoranDepartmentWording() {
        MarriageTemplateRepository templates = new MarriageTemplateRepository(new ApplicationDirectories(
                directory.resolve("data").toString(), directory.resolve("documents").toString()));
        templates.initializeTemplates();
        MarriageDocumentService service = new MarriageDocumentService(
                templates, new MarriageRulesService(), new LegalDocumentRenderer());
        MarriageParty original = party("Femenino", "SINGLE", LocalDate.of(1990, 1, 1));
        MarriageParty foreignParent = new MarriageParty(
                original.person(), original.birthDate(), original.familyStatus(), original.nationality(),
                original.birthPlace(), original.identityType(),
                new MarriageParent("MADRE", "EMPLEADA", "Guatemala", "", "Ciudad de Guatemala"),
                original.father(), original.birthCertificate(), original.familyStatusDocument(),
                original.currentMarriage(), original.canConsent(), original.prohibitedKinship(),
                original.prohibitedAdoptionRelationship(), original.spouseHomicideRestriction(),
                original.tutorRestriction(), original.speaksSpanish());

        MarriageDocumentRequest request = request(
                foreignParent,
                party("Masculino", "SINGLE", LocalDate.of(1990, 1, 1)),
                witnesses(), details(null), List.of());

        assertThat(service.assemble(request).sections()).extracting(section -> section.text())
                .anySatisfy(text -> assertThat(text).contains(
                        "MADRE, EMPLEADA, del domicilio de Ciudad de Guatemala, Guatemala"));
    }
}
