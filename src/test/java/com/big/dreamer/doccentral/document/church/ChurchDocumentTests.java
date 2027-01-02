package com.big.dreamer.doccentral.document.church;

import com.big.dreamer.doccentral.document.DocumentFormat;
import com.big.dreamer.doccentral.document.DocumentGenerationCoordinator;
import com.big.dreamer.doccentral.document.carsale.model.LegalAgentDetails;
import com.big.dreamer.doccentral.document.church.api.ChurchDocumentController;
import com.big.dreamer.doccentral.document.church.api.ChurchDocumentController.GenerationRequest;
import com.big.dreamer.doccentral.document.church.model.ChurchRequest;
import com.big.dreamer.doccentral.document.church.model.ChurchRequest.*;
import com.big.dreamer.doccentral.document.church.service.ChurchDocumentService;
import com.big.dreamer.doccentral.document.church.service.ChurchValidationException;
import com.big.dreamer.doccentral.document.church.template.ChurchTemplateRepository;
import com.big.dreamer.doccentral.document.history.api.DocumentHistoryController;
import com.big.dreamer.doccentral.document.history.service.GeneratedDocumentHistoryRepository;
import com.big.dreamer.doccentral.document.render.LegalDocumentRenderer;
import com.big.dreamer.doccentral.license.service.LicenseService;
import com.big.dreamer.doccentral.storage.ApplicationDirectories;
import com.big.dreamer.doccentral.storage.GeneratedDocumentStorage;
import com.big.dreamer.doccentral.storage.StorageBackupService;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.ObjectMapper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ChurchDocumentTests {
    private static final Place PLACE = new Place("San Salvador", "San Salvador Centro", "San Salvador");
    private static final LocalDate MEETING = LocalDate.of(2026, 12, 10);
    private static final LocalDate ISSUE = MEETING.plusDays(2);
    private static final String FIRST_MEMBER = "Elena García";
    private static final String LAST_MEMBER = "Carlos Núñez";
    @TempDir
    Path temporary;
    private ObjectMapper mapper;
    private ApplicationDirectories directories;
    private ChurchTemplateRepository templates;
    private ChurchDocumentService service;

    @BeforeEach
    void prepare() {
        mapper = new ObjectMapper();
        directories = directories("original");
        templates = new ChurchTemplateRepository(directories);
        templates.initializeTemplates();
        service = new ChurchDocumentService(templates, new LegalDocumentRenderer());
    }

    @Test
    void constitutionHistoryKeepsPublishedContentInBothFormatsAfterTemplateChangesAndBackup() throws IOException {
        var storage = new GeneratedDocumentStorage(directories);
        var history = new GeneratedDocumentHistoryRepository(directories, mapper);
        history.initialize();
        var license = mock(LicenseService.class);
        var controller = new ChurchDocumentController(service, new DocumentGenerationCoordinator(storage), history, license);
        ChurchRequest request = request(Mode.FOUNDATION, true, 5, 52, false);
        var response = controller.generate(new GenerationRequest(request, Output.DOSSIER, Map.of("mode", "FOUNDATION")), "docx");
        verify(license).requireActive();
        String original = wordText(response.getBody());
        var entry = history.findAll().getFirst();
        assertThat(entry.draft()).containsEntry("mode", "FOUNDATION");
        assertThat(original).contains("CERTIFICACIÓN DEL ACTA DE CONSTITUCIÓN", "Artículo 16.", "treinta y dos artículos",
                "artículo dieciséis", "CONSTANCIA DE NÓMINA DE MIEMBROS", FIRST_MEMBER, LAST_MEMBER,
                "Persona de prueba número 52", "cero cero cero cero cero cero cero uno - uno");
        assertThat(original).doesNotContain("a quien conozco");
        String current = templates.findAll().get("statutes.txt");
        templates.save("statutes.txt", current
                .replace("La iglesia se constituye por tiempo indefinido.", "La iglesia subsistirá por tiempo indefinido."));
        var restored = directories("restored");
        new StorageBackupService(restored, mapper).restoreBackup(new StorageBackupService(directories, mapper).exportBackup());
        var restoredTemplates = new ChurchTemplateRepository(restored);
        assertThat(restoredTemplates.findAll().get("statutes.txt")).contains("La iglesia subsistirá");
        var restoredHistory = new GeneratedDocumentHistoryRepository(restored, mapper);
        var restoredController = new DocumentHistoryController(restoredHistory, new GeneratedDocumentStorage(restored),
                null, null, null, new ChurchDocumentService(restoredTemplates, new LegalDocumentRenderer()));
        assertThat(restoredController.downloadHistoryFile(entry.id(), "docx").getBody()).isEqualTo(response.getBody());
        String historicalPdf = pdfText(restoredController.downloadHistoryFile(entry.id(), "pdf").getBody());
        assertThat(historicalPdf).contains("La iglesia se constituye por tiempo indefinido.",
                "artículo dieciséis", "CONSTANCIA DE NÓMINA DE MIEMBROS", FIRST_MEMBER, LAST_MEMBER,
                "Persona de prueba número 52");
        assertThat(historicalPdf).doesNotContain("La iglesia subsistirá");
    }

    @Test
    void separateStatutesUseSameNumberedTextAsCertification() {
        ChurchRequest request = request(Mode.FOUNDATION, false, 9, 9, true);
        var statutes = service.assemble(request, Output.STATUTES);
        var certificate = service.assemble(request, Output.CERTIFICATE);
        assertThat(certificate.sections().getFirst().text()).contains(statutes.sections().getFirst().text());
        assertThat(certificate.sections().get(1).text()).contains("DOY FE", "a quien conozco");
        assertThat(service.assemble(request, Output.APPLICATION).sections()).hasSize(2);
        assertThat(service.assemble(request, Output.DOSSIER).sections()).noneMatch(section -> section.table() != null);
    }

    @Test
    void electionAndRosterOnlyUseDifferentRequestsAndPreserveTableAndElectionTerms() throws IOException {
        ChurchRequest request = request(Mode.ELECTION, false, 5, 9, true);
        var dossier = service.assemble(request, Output.DOSSIER);
        byte[] pdf = service.render(dossier, DocumentFormat.from("pdf"));
        String contents = pdfText(pdf);
        assertThat(contents).contains("CERTIFICACIÓN DEL PUNTO DE ACTA DE ELECCIÓN", "primera convocatoria",
                "diez votos", "respaldo digital", "Acuerdo Ejecutivo", LAST_MEMBER);
        assertThat(contents).doesNotContain("APROBACIÓN DE ESTATUTOS");
        assertThat(service.assemble(request, Output.ROSTER_APPLICATION).sections().getFirst().text())
                .contains("certifique la constancia de nómina")
                .doesNotContain("credencial de elección", "Adjunto también la constancia");
        var roster = service.assemble(request, Output.ROSTER);
        assertThat(roster.sections().getFirst().table().rows().getFirst())
                .containsExactly(FIRST_MEMBER, "DUI 00000001-1", "Salvadoreña");
        assertThatThrownBy(() -> service.assemble(request, Output.STATUTES))
                .isInstanceOf(ChurchValidationException.class);
    }

    @Test
    void invalidQuorumAndDuplicateAssignmentsAreRejectedBeforeRendering() {
        ChurchRequest request = request(Mode.FOUNDATION, true, 5, 5, false);
        request.board().removeLast();
        request.board().removeLast();
        ChurchRequest invalid = request;
        assertThatThrownBy(() -> service.assemble(invalid, Output.DOSSIER))
                .isInstanceOf(ChurchValidationException.class).hasMessageContaining("quórum");
        ChurchRequest election = request(Mode.ELECTION, true, 5, 5, false);
        BoardSeat first = election.board().getFirst();
        election.board().set(2, new BoardSeat("Tesorería", first.identity(), false, false, "Administrar fondos"));
        assertThatThrownBy(() -> service.assemble(election, Output.DOSSIER))
                .isInstanceOf(ChurchValidationException.class).hasMessageContaining("un solo cargo");
    }

    private ChurchRequest request(Mode mode, boolean inPerson, int seats, int memberCount, boolean recognized) {
        boolean foundation = mode == Mode.FOUNDATION;
        List<Member> members = new ArrayList<>();
        List<BoardSeat> board = new ArrayList<>();
        for (int index = 1; index <= memberCount; index++) {
            String identity = "%08d-1".formatted(index);
            String name = switch (index) {
                case 1 -> FIRST_MEMBER;
                case 2 -> LAST_MEMBER;
                default -> "Persona de prueba número " + index;
            };
            boolean founder = foundation && index <= seats;
            members.add(new Member(name, identity, "DUI", index % 2 == 0 ? "Salvadoreño" : "Salvadoreña",
                    founder ? 45 : null, founder ? "Docente" : "", founder ? PLACE : null,
                    founder, founder ? "firma legible" : "", index == 2 && recognized));
            if (index <= seats) {
                String title = switch (index) {
                    case 1 -> "Presidencia";
                    case 2 -> "Secretaría";
                    case 3 -> "Tesorería";
                    default -> "Vocalía " + index;
                };
                board.add(new BoardSeat(title, identity, index == 1, index == 2, "Participar en las sesiones."));
            }
        }
        Meeting meeting = new Meeting(PLACE, MEETING, LocalTime.of(14, 30), "1", "2-3",
                "Sede principal", "Libro de Actas", "4", "ordinaria", 1, 12, 8, 10, "",
                foundation ? "" : "Plataforma de reunión", foundation ? null : true,
                foundation ? null : MEETING, foundation ? null : MEETING.plusYears(2));
        Filing filing = new Filing("avisos@example.com", inPerson, memberCount > 9, recognized,
                recognized, recognized, "", "", false, List.of(), "");
        return new ChurchRequest(mode, new LegalAgentDetails("María", "Notaria", "San Salvador",
                "distrito de San Salvador, Municipio de San Salvador Centro", "Femenino", "Notario"),
                "Iglesia Ejemplo", "IE", "Calle de muestra", PLACE, meeting, new Issuance(PLACE, ISSUE), new Issuance(PLACE, ISSUE.plusDays(1)), null,
                members, board, foundation ? new Statutes(List.of("Fomentar la formación religiosa"), true, 2, 4, true) : null,
                foundation ? null : new Publication("100", "80", "440", MEETING.minusYears(1), null), filing);
    }

    private ApplicationDirectories directories(String folder) {
        var result = new ApplicationDirectories(temporary.resolve(folder + "/data").toString(),
                temporary.resolve(folder + "/documents").toString());
        result.initialize();
        return result;
    }

    private String wordText(byte[] bytes) throws IOException {
        try (var document = new XWPFDocument(new ByteArrayInputStream(bytes));
             var extractor = new XWPFWordExtractor(document)) {
            return extractor.getText().replaceAll("\\s+", " ");
        }
    }

    private String pdfText(byte[] bytes) throws IOException {
        try (var document = Loader.loadPDF(bytes)) {
            return new PDFTextStripper().getText(document).replaceAll("\\s+", " ");
        }
    }
}
