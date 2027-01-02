package com.big.dreamer.doccentral.document.church.service;

import com.big.dreamer.doccentral.document.DocumentFormat;
import com.big.dreamer.doccentral.document.church.model.ChurchRequest;
import com.big.dreamer.doccentral.document.church.model.ChurchRequest.*;
import com.big.dreamer.doccentral.document.church.template.ChurchTemplateRepository;
import com.big.dreamer.doccentral.document.render.LegalDocument;
import com.big.dreamer.doccentral.document.render.LegalDocument.*;
import com.big.dreamer.doccentral.document.render.LegalDocumentRenderer;
import com.big.dreamer.doccentral.document.template.EditableTemplateRepository;
import com.big.dreamer.doccentral.document.text.LegalDocumentText;
import com.big.dreamer.doccentral.document.text.NotarialIdentificationText;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ChurchDocumentService {
    private static final Locale SPANISH = Locale.forLanguageTag("es-SV");
    private static final String ARTICLE_MARKER = "Artículo. ";
    private final ChurchTemplateRepository templates;
    private final LegalDocumentRenderer renderer;

    public ChurchDocumentService(ChurchTemplateRepository templates, LegalDocumentRenderer renderer) {
        this.templates = templates;
        this.renderer = renderer;
    }

    public byte[] render(LegalDocument document, DocumentFormat format) {
        return format.isPdf() ? renderer.pdf(document) : renderer.word(document);
    }

    public LegalDocument assemble(ChurchRequest request, Output output) {
        validate(request, output);
        boolean foundation = request.mode() == Mode.FOUNDATION;
        Map<String, String> blocks = templates.findAll();
        Map<String, Member> members = request.members().stream()
                .collect(Collectors.toMap(member -> member.identity().strip(), Function.identity()));
        BoardSeat representative = request.board().stream().filter(BoardSeat::representative).findFirst().orElseThrow();
        BoardSeat certifier = request.board().stream().filter(BoardSeat::certifier).findFirst().orElseThrow();
        Member representativeMember = members.get(representative.identity().strip());
        Member certifierMember = members.get(certifier.identity().strip());
        Map<String, String> values = documentValues(request, output, members, representative, certifier);
        List<Section> sections = new ArrayList<>();
        String variant = foundation ? "foundation" : "election";
        if (output == Output.STATUTES) {
            return new LegalDocument(List.of(new Section(statutes(blocks, values), List.of())));
        }
        if (output == Output.DOSSIER || output == Output.APPLICATION || output == Output.ROSTER_APPLICATION) {
            setIssuance(values, request.applicationIssuance() == null ? request.issuance() : request.applicationIssuance());
            String block = output == Output.ROSTER_APPLICATION ? "roster-application" : variant + "-application";
            String text = template(blocks, block, values) + "\n\n" + template(blocks, "filing", values);
            sections.add(signed(text, representativeMember, representative));
            if (!request.filing().inPerson()) {
                sections.add(authentication(request, blocks, values, representativeMember,
                        request.filing().requestRecognized()));
            }
        }
        if (output == Output.DOSSIER || output == Output.CERTIFICATE) {
            setIssuance(values, request.issuance());
            if (foundation) values.put("Estatutos", statutes(blocks, values));
            sections.add(signed(template(blocks, variant + "-certificate", values), certifierMember, certifier));
            sections.add(authentication(request, blocks, values, certifierMember,
                    request.filing().certificateRecognized()));
        }
        if (output == Output.ROSTER || (output == Output.DOSSIER && request.filing().includeRoster())) {
            setIssuance(values, request.rosterIssuance() == null ? request.issuance() : request.rosterIssuance());
            Table table = new Table(List.of("Nombre completo", "Documento de identidad", "Nacionalidad"),
                    request.members().stream().map(member -> List.of(
                            member.name().strip(), member.identityType() + " " + member.identity().strip(),
                            member.nationality().strip())).toList());
            sections.add(new Section(template(blocks, "roster", values), List.of(), table, true));
            sections.add(new Section(template(blocks, "roster-closing", values),
                    List.of(new Signature(certifierMember.name().strip(), certifier.title().strip())), null, false));
            sections.add(authentication(request, blocks, values, certifierMember,
                    request.filing().rosterRecognized()));
        }
        return new LegalDocument(sections);
    }

    private void validate(ChurchRequest request, Output output) {
        require("Notario".equalsIgnoreCase(request.notary().role()), "Seleccione un notario para las auténticas.");
        require(request.members().stream().map(member -> member.identity().strip().toUpperCase(SPANISH))
                .distinct().count() == request.members().size(), "Hay documentos de identidad duplicados en la nómina.");
        require(request.members().stream().allMatch(member -> !"DUI".equals(member.identityType())
                || member.identity().strip().matches("[0-9]{8}-[0-9]")), "Ingrese cada DUI en el formato 00000000-0.");
        var memberIds = request.members().stream().map(member -> member.identity().strip()).collect(Collectors.toSet());
        require(request.board().stream().allMatch(seat -> memberIds.contains(seat.identity().strip())),
                "Seleccione una persona de la nómina para cada cargo.");
        var directorIds = request.board().stream().map(seat -> seat.identity().strip()).collect(Collectors.toSet());
        require(directorIds.size() == request.board().size(),
                "Cada persona de la Junta Directiva debe ocupar un solo cargo.");
        require(request.board().stream().map(seat -> seat.title().strip().toLowerCase(SPANISH)).distinct().count()
                == request.board().size(), "Distinga los cargos que se repiten, por ejemplo Vocal primero y Vocal segundo.");
        require(request.board().stream().filter(BoardSeat::representative).count() == 1
                && request.board().stream().filter(BoardSeat::certifier).count() == 1,
                "Identifique quién ejerce la representación legal y quién tiene facultad para certificar.");
        String notaryName = (request.notary().givenName() + " " + request.notary().lastName()).strip();
        require(request.members().stream()
                        .filter(member -> member.founder() || directorIds.contains(member.identity().strip()))
                        .noneMatch(member -> member.name().strip().equalsIgnoreCase(notaryName)),
                "El notario no puede intervenir como fundador ni integrante de la junta en el mismo expediente.");
        var meetingDate = request.meeting().date();
        require(!request.issuance().date().isBefore(meetingDate)
                        && (request.applicationIssuance() == null || !request.applicationIssuance().date().isBefore(meetingDate))
                        && (request.rosterIssuance() == null || !request.rosterIssuance().date().isBefore(meetingDate)),
                "La fecha de emisión no puede ser anterior a la fecha del acta.");
        Filing filing = request.filing();
        require(filing.hasInterestedParties() == !filing.interestedParties().isEmpty(),
                "Indique si hay terceros interesados y complete sus datos cuando corresponda.");
        require(blank(filing.authorizedName()) == blank(filing.authorizedIdentity()),
                "Indique el nombre y el documento de la persona autorizada.");
        if (request.mode() == Mode.FOUNDATION) {
            validateFoundation(request);
            require(output != Output.ROSTER_APPLICATION,
                    "La solicitud de certificación de nómina corresponde a una iglesia constituida.");
        } else {
            validateElection(request);
            require(output != Output.STATUTES, "La descarga de estatutos corresponde al trámite de constitución.");
        }
    }

    private void validateFoundation(ChurchRequest request) {
        require(request.domicile() != null && !blank(request.address()) && !blank(request.meeting().venue()),
                "Complete el domicilio, la dirección de la iglesia y el lugar de la reunión.");
        require(request.statutes() != null && request.statutes().quorum() <= request.board().size(),
                "El quórum de Junta Directiva debe ser menor o igual que el número de cargos.");
        List<Member> founders = request.members().stream().filter(Member::founder).toList();
        require(!founders.isEmpty() && founders.stream().allMatch(member ->
                        member.age() != null && member.age() >= 18 && !blank(member.occupation())
                                && member.domicile() != null && !blank(member.signature())),
                "Complete las generales y la firma o marca de cada persona fundadora mayor de edad.");
        require(request.board().stream().noneMatch(seat -> blank(seat.duties())),
                "Indique las atribuciones de cada cargo de la primera Junta Directiva.");
        require(request.board().stream().allMatch(seat -> founders.stream().anyMatch(
                        member -> member.identity().strip().equals(seat.identity().strip()))),
                "Seleccione a cada integrante de la primera Junta Directiva entre los fundadores.");
    }

    private void validateElection(ChurchRequest request) {
        Meeting meeting = request.meeting();
        require(request.publication() != null, "Complete los datos de publicación de los estatutos.");
        require(!request.publication().date().isAfter(meeting.date()),
                "La publicación de los estatutos debe ser anterior o igual a la fecha del acta de elección.");
        require(!blank(meeting.book()) && !blank(meeting.agreement())
                        && List.of("ordinaria", "extraordinaria").contains(Objects.toString(meeting.session(), ""))
                        && meeting.call() != null && meeting.attendance() != null && meeting.votes() != null
                        && meeting.votes() <= meeting.attendance(), "Complete la sesión, convocatoria, asistencia y votación del acta.");
        require(meeting.quorumRequired() != null && meeting.attendance() >= meeting.quorumRequired(),
                "La asistencia de la asamblea debe alcanzar el quórum estatutario de la convocatoria.");
        require(blank(meeting.platform()) || meeting.hasRecording() != null,
                "Indique si se conservó el respaldo de la asamblea virtual.");
        require(meeting.termStart() != null && meeting.termEnd() != null && meeting.termEnd().isAfter(meeting.termStart()),
                "La fecha de finalización del período debe ser posterior a su inicio.");
    }

    private Map<String, String> documentValues(ChurchRequest request, Output output, Map<String, Member> members,
                                                BoardSeat representative, BoardSeat certifier) {
        Map<String, String> values = new HashMap<>();
        Meeting meeting = request.meeting();
        Member representativeMember = members.get(representative.identity().strip());
        Member certifierMember = members.get(certifier.identity().strip());
        values.put("Iglesia", request.name().strip());
        values.put("CargoRepresentante", representative.title().strip());
        values.put("CargoCertificante", certifier.title().strip());
        values.put("NombreCertificante", certifierMember.name().strip());
        values.put("FirmaRepresentante", identity(representativeMember));
        values.put("Folios", legalIdentifier(meeting.folios()));
        values.put("Acta", legalIdentifier(meeting.actNumber()));
        values.put("LugarActa", place(meeting.place()));
        values.put("FechaActa", date(meeting.date()));
        values.put("HoraActa", number(meeting.time().getHour()) + " horas con "
                + number(meeting.time().getMinute()) + " minutos");
        values.put("JuntaElecta", request.board().stream().map(seat -> seat.title().strip()
                + ": " + members.get(seat.identity().strip()).name().strip()).collect(Collectors.joining("; ")));
        if (request.mode() == Mode.FOUNDATION) setFoundationValues(request, values);
        else setElectionValues(request, values);
        setFilingValues(request.filing(), output, values);
        return values;
    }

    private void setIssuance(Map<String, String> values, Issuance issuance) {
        values.put("LugarEmision", place(issuance.place()));
        values.put("FechaEmision", date(issuance.date()));
    }

    private void setFoundationValues(ChurchRequest request, Map<String, String> values) {
        Statutes statutes = request.statutes();
        values.put("Direccion", request.address().strip() + ", en " + place(request.domicile()));
        values.put("SedeActa", request.meeting().venue().strip());
        List<Member> founders = request.members().stream().filter(Member::founder).toList();
        values.put("Fundadores", founders.stream().map(this::identity).collect(Collectors.joining("; ")));
        values.put("Firmas", founders.stream().map(member -> member.name().strip() + " ("
                + member.signature().strip() + ")").collect(Collectors.joining("; ")));
        values.put("Abreviatura", blank(request.abbreviation()) ? "" : ", que podrá abreviarse " + request.abbreviation().strip() + ",");
        values.put("DomicilioIglesia", place(request.domicile()));
        values.put("Filiales", statutes.branches() ? " Podrá establecer filiales en El Salvador y en el exterior." : "");
        List<String> purposes = new ArrayList<>();
        for (int index = 0; index < statutes.purposes().size(); index++) {
            purposes.add((index + 1) + ") " + statutes.purposes().get(index).strip());
        }
        values.put("Fines", String.join("; ", purposes));
        values.put("CargosJunta", request.board().stream().map(BoardSeat::title).map(String::strip)
                .collect(Collectors.joining(", ")));
        values.put("Plazo", statutes.termYears() == 1 ? "un año" : number(statutes.termYears()) + " años");
        values.put("Quorum", count(statutes.quorum(), "integrante", "integrantes"));
        values.put("Reeleccion", statutes.reelection() ? "Podrán ser reelectos." : "No podrán ser reelectos para el período inmediato.");
        values.put("Atribuciones", request.board().stream().map(seat -> seat.title().strip()
                + ": " + seat.duties().strip()).collect(Collectors.joining("; ")));
    }

    private void setElectionValues(ChurchRequest request, Map<String, String> values) {
        Publication publication = request.publication();
        Meeting meeting = request.meeting();
        String publicationText = "el Diario Oficial número " + legalIdentifier(publication.gazetteNumber())
                + ", tomo " + legalIdentifier(publication.volume()) + ", del " + date(publication.date());
        if (publication.amendmentDate() != null) {
            publicationText += ", con reformas publicadas el " + date(publication.amendmentDate());
        }
        values.put("Publicacion", publicationText);
        values.put("AcuerdoEjecutivo", legalIdentifier(publication.agreement()));
        values.put("Libro", meeting.book().strip());
        values.put("Punto", legalIdentifier(meeting.agreement()));
        values.put("Sesion", meeting.session());
        values.put("Asistencia", count(meeting.attendance(), "miembro asistente", "miembros asistentes"));
        values.put("QuorumAsamblea", count(meeting.quorumRequired(), "miembro", "miembros"));
        values.put("Votos", count(meeting.votes(), "voto", "votos"));
        values.put("Convocatoria", meeting.call() == 1 ? "primera" : "segunda");
        values.put("InicioPeriodo", date(meeting.termStart()));
        values.put("FinPeriodo", date(meeting.termEnd()));
        String detail = blank(meeting.electionRequirements()) ? "" : "\nRequisitos estatutarios verificados: "
                + meeting.electionRequirements().strip() + ".";
        if (!blank(meeting.platform())) {
            detail += "\nLa asamblea se celebró por " + meeting.platform().strip()
                    + (Boolean.TRUE.equals(meeting.hasRecording()) ? " y se conservó el respaldo digital." : "; no se conservó respaldo digital.");
        }
        values.put("DetalleEleccion", detail);
    }

    private void setFilingValues(Filing filing, Output output, Map<String, String> values) {
        values.put("Correo", filing.email().strip());
        values.put("AnexoNomina", filing.includeRoster() && output != Output.ROSTER_APPLICATION
                ? "Adjunto también la constancia de nómina de miembros.\n" : "");
        values.put("Prevencion", blank(filing.correctionReference()) ? "" : "En atención a la prevención identificada como "
                + filing.correctionReference().strip() + ", presento la documentación para su subsanación.\n");
        values.put("Autorizacion", blank(filing.authorizedName()) ? "" : "Autorizo a " + filing.authorizedName().strip()
                + ", con documento número " + legalIdentifier(filing.authorizedIdentity()) + ", para recibir notificaciones y retirar documentos.\n");
        values.put("Terceros", filing.interestedParties().isEmpty() ? "Declaro que no hay terceros interesados."
                : "Declaro que existen terceros interesados: " + filing.interestedParties().stream()
                        .map(party -> party.name().strip() + ", del domicilio de " + place(party.domicile())
                                + ", correo " + party.email().strip()).collect(Collectors.joining("; ")) + ".");
    }

    private String statutes(Map<String, String> blocks, Map<String, String> values) {
        List<String> lines = new ArrayList<>();
        int article = 0;
        int boardArticle = 0;
        for (String line : blocks.get("statutes.txt").lines().toList()) {
            if (line.startsWith(ARTICLE_MARKER)) {
                article++;
                if (line.contains(":CargosJunta")) {
                    require(boardArticle == 0, "La plantilla debe identificar un solo artículo de integración de la Junta Directiva.");
                    boardArticle = article;
                }
                lines.add("Artículo " + article + ". " + line.substring(ARTICLE_MARKER.length()));
            } else {
                lines.add(line);
            }
        }
        require(boardArticle > 0, "La plantilla de estatutos debe incluir el artículo de Junta Directiva marcado con «Artículo.».");
        values.put("ArticuloJunta", number(boardArticle));
        values.put("TotalArticulos", number(article));
        return EditableTemplateRepository.render(String.join("\n", lines), values);
    }

    private Section signed(String text, Member signer, BoardSeat seat) {
        return new Section(text, List.of(new Signature(signer.name().strip(), seat.title().strip())));
    }

    private Section authentication(ChurchRequest request, Map<String, String> blocks, Map<String, String> values,
                                   Member signer, boolean recognized) {
        var notary = request.notary();
        String fullName = (notary.givenName() + " " + notary.lastName()).strip();
        boolean female = List.of("f", "femenino", "mujer").contains(notary.gender().strip().toLowerCase(SPANISH));
        String title = female ? "Notaria" : "Notario";
        Map<String, String> auth = new HashMap<>(values);
        auth.put("NombreNotario", fullName);
        auth.put("CalidadNotario", female ? "Yo, la Notaria" : "Yo, el Notario");
        String settlement = notary.settlement().strip();
        String district = settlement.toLowerCase(SPANISH).startsWith("distrito de ")
                ? settlement : "distrito de " + settlement;
        auth.put("DomicilioNotario", district + ", departamento de " + notary.state().strip());
        auth.put("IdentidadFirmante", identity(signer) + ", "
                + NotarialIdentificationText.knowledge(signer.knownByNotary() ? "Sí" : "No")
                + (signer.knownByNotary() ? "" : " y cuya identidad verifico por el documento relacionado"));
        auth.put("FormaFirma", recognized ? "reconocida" : "puesta");
        return new Section(template(blocks, "authentication", auth), List.of(new Signature(fullName, title)), null, false);
    }

    private String identity(Member member) {
        String description = member.name().strip();
        if (member.age() != null) description += ", de " + number(member.age()) + " años de edad";
        if (!blank(member.occupation())) description += ", " + member.occupation().strip();
        if (member.domicile() != null) description += ", del domicilio de " + place(member.domicile());
        return description + ", con " + ("DUI".equals(member.identityType()) ? "Documento Único de Identidad" : member.identityType())
                + " número " + legalIdentifier(member.identity()) + ", de nacionalidad " + member.nationality().strip();
    }

    private String template(Map<String, String> blocks, String name, Map<String, String> values) {
        return EditableTemplateRepository.render(blocks.get(name + ".txt"), values).strip();
    }

    private static String place(Place place) {
        return "distrito de " + place.district().strip() + ", municipio de " + place.municipality().strip()
                + ", departamento de " + place.department().strip();
    }

    private static String legalIdentifier(String value) {
        StringBuilder result = new StringBuilder();
        for (char character : value.strip().toCharArray()) {
            if (character >= '0' && character <= '9') {
                result.append(' ').append(number(character - '0')).append(' ');
            } else {
                result.append(character);
            }
        }
        return result.toString().strip().replaceAll("\\s+", " ");
    }

    private static String date(java.time.LocalDate value) {
        return LegalDocumentText.date(value).toLowerCase(SPANISH);
    }

    private static String number(int value) {
        return LegalDocumentText.number(value).toLowerCase(SPANISH);
    }

    private static String count(int quantity, String singular, String plural) {
        return quantity == 1 ? "un " + singular : number(quantity) + " " + plural;
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new ChurchValidationException(message);
    }
}
