package com.big.dreamer.doccentral.document.carsale.service;

import com.big.dreamer.doccentral.document.carsale.model.CarDetails;
import com.big.dreamer.doccentral.document.carsale.model.CarSaleDocumentRequest;
import com.big.dreamer.doccentral.document.carsale.model.CompanyDetails;
import com.big.dreamer.doccentral.document.carsale.model.DocumentDetails;
import com.big.dreamer.doccentral.document.carsale.model.LegalAgentDetails;
import com.big.dreamer.doccentral.document.carsale.model.PersonDetails;
import com.big.dreamer.doccentral.document.carsale.template.CarSaleTemplateRepository;
import com.big.dreamer.doccentral.document.render.LegalDocumentRenderer;
import com.big.dreamer.doccentral.storage.ApplicationDirectories;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class CarSaleDocumentServiceTests {

    @TempDir
    Path temporaryDirectory;

    private CarSaleDocumentService service;

    @BeforeEach
    void setUp() {
        ApplicationDirectories directories = new ApplicationDirectories(
                temporaryDirectory.resolve("data").toString(),
                temporaryDirectory.resolve("documents").toString());
        directories.initialize();
        CarSaleTemplateRepository templateRepository = new CarSaleTemplateRepository(directories);
        templateRepository.initializeTemplates();
        service = new CarSaleDocumentService(templateRepository, new LegalDocumentRenderer());
    }

    @Test
    void createsVehicleSaleDocumentWithBothSignaturesAndCorrectGenderTitles() throws Exception {
        PersonDetails seller = new PersonDetails(
                "  Maria  ", "  De   Lopez  ", "San Salvador", "San Salvador", "00000000-0",
                "Femenino", "35", "Abogada");
        PersonDetails buyer = new PersonDetails(
                "  Carla ", " Perez  ", "La Libertad", "Santa Tecla", "11111111-1",
                "Femenino", "30", "Ingeniera");
        var request = new CarSaleDocumentRequest(
                seller,
                buyer,
                new CarDetails("P-123", "Toyota", "Corolla", "Azul", "2020", "CINCO ASS",
                        "Propiedad", "Automóvil", "Camioneta", null, null, null, null, null,
                        "CUATRO x CUATRO", "MOTOR1", "CHASIS1", "VIN1"),
                new DocumentDetails("Propiedad", "", "CINCO MIL CON VEINTIDÓS CENTAVOS", "Santa Tecla",
                        "La Libertad", "26 de mayo de 2026", "diez horas", "No", "Si"),
            new LegalAgentDetails(" Ana  Maria ", " Notaria ", "La Libertad", "Santa Tecla", "Femenino", "Notario"));

        byte[] bytes = service.createDocument(request);

        assertThat(bytes).isNotEmpty();
        try (XWPFDocument generated = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            String text = generated.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText())
                    .reduce("", (left, right) -> left + right);
            String tableText = generated.getTables().stream()
                    .flatMap(table -> table.getRows().stream())
                    .flatMap(row -> row.getTableCells().stream())
                    .map(cell -> cell.getText())
                    .reduce("", (left, right) -> left + right);

            assertThat(text)
                    .contains("LA VENDEDORA")
                    .contains("LA COMPRADORA")
                    .contains("NOTARIA")
                    .contains("MARIA DE LOPEZ")
                    .contains("CARLA PEREZ")
                    .contains("ANA MARIA NOTARIA")
                    .doesNotContain("temporalmente en el departamento")
                    .doesNotContain("  MARIA")
                    .doesNotContain("DE   LOPEZ")
                    .doesNotContain("Carla Perez")
                    .doesNotContain("ANA  MARIA")
                    .contains("la vendedora es dueña y actual poseedora")
                    .contains("la vendedora vende a la compradora")
                    .contains("la compradora acepta")
                    .contains("dándose por recibida")
                    .contains("le entrega la vendedora")
                    .contains("ambas contratantes")
                    .contains("las comparecientes")
                    .contains("en el distrito de Santa Tecla")
                    .containsOnlyOnce("SERTRACEN dentro del plazo de quince días")
                    .contains("y en adelante me denominaré “LA VENDEDORA”")
                    .contains("y en adelante me denominaré “LA COMPRADORA”")
                    .contains("quien actúa en su carácter personal y a quien en adelante denominaré “LA VENDEDORA”")
                    .contains("quien actúa en su carácter personal y a quien en adelante denominaré “LA COMPRADORA”")
                    .contains("se someten a la jurisdicción del distrito de Santa Tecla")
                    .contains("CAPACIDAD: CINCO ASS")
                    .contains("DOMINIO: Propiedad; EN CALIDAD DE Propiedad; CLASE: Automóvil")
                    .contains("CLASE: Automóvil")
                    .contains("TIPO: Camioneta")
                    .contains("TRACCIÓN: CUATRO x CUATRO")
                    .contains("CINCO MIL DÓLARES CON VEINTIDÓS CENTAVOS DE DÓLAR DE LOS ESTADOS UNIDOS DE AMÉRICA")
                    .doesNotContain("CON VEINTIDÓS CENTAVOS DÓLARES")
                    .doesNotContain("ESTADOS UNIDOPS")
                    .doesNotContain("DOMINIO AJENO")
                    .doesNotContain(",.")
                    .doesNotContain("el comprador")
                    .doesNotContain("el vendedor")
                    .doesNotContain("dándose por recibido")
                    .doesNotContain("en la ciudad de")
                    .doesNotContain("domicilio especial el de esta ciudad")
                    .contains("a quien no conozco e identifico con Documento Único de Identidad homologado número 00000000-0")
                    .contains("a quien conozco e identifico con Documento Único de Identidad homologado número 11111111-1")
                    .doesNotContain("a quien hoy conozco", "e identifico por medio de su")
                    .doesNotContain("Numero Identificación Tributaria")
                    .doesNotContain(":nit");
            assertThat(tableText)
                    .contains("CARLA PEREZ")
                    .contains("MARIA DE LOPEZ");
        }
    }

    @Test
    void supportsMotorcycleAsAVehicleClass() throws Exception {
        var request = new CarSaleDocumentRequest(
                new PersonDetails("Carlos", "Aguilar", "San Salvador", "San Marcos", "06390305-5",
                        "Masculino", "23", "Estudiante"),
                new PersonDetails("Cristian", "Merino", "La Libertad", "Colón", "03847821-1",
                        "Masculino", "38", "Empleado"),
                new CarDetails("M-607013", "Serpento", "Kaiza 150", "Azul", "2020", "DOS ASS",
                        "Propiedad", "Motocicleta", "Urbana", "MOTOR1", "CHASIS1", "N/T"),
                new DocumentDetails("Propiedad", "", "MIL DOSCIENTOS", "San Salvador",
                        "San Salvador", "doce de junio de dos mil veintiséis", "trece horas",
                        "No", "No"),
                new LegalAgentDetails("Ana", "Valladares", "San Salvador", "San Salvador",
                        "Femenino", "Notario"));

        byte[] bytes = service.createDocument(request);

        try (XWPFDocument generated = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            String text = generated.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText())
                    .reduce("", (left, right) -> left + right);
            assertThat(text)
                    .contains("vehículo automotor usado")
                    .contains("CLASE: Motocicleta")
                    .contains("TIPO: Urbana");
        }
    }

    @Test
    void omitsUnreportedAxlesAndTractionFromHeavyTruckDocuments() throws Exception {
        var request = new CarSaleDocumentRequest(
                new PersonDetails("Carlos", "Aguilar", "San Salvador", "San Marcos",
                        "06390305-5", "Masculino", "23", "Estudiante"),
                new PersonDetails("Cristian", "Merino", "La Libertad", "Colón",
                        "03847821-1", "Masculino", "38", "Empleado"),
                new CarDetails("C-123", "Toyota", "Dyna", "Azul", "2020", "TON",
                        "Propiedad", "Camión pesado", "Furgón", "", "DOS", "TON",
                        "CINCO", "SIETE", "", "MOTOR1", "CHASIS1", "VIN1"),
                new DocumentDetails("Prenda", "Banco de prueba", "MIL DOSCIENTOS", "Santa Tecla",
                        "La Libertad", "doce de junio de dos mil veintiséis", "diez horas", "No", "No"),
                new LegalAgentDetails("Ana", "Valladares", "San Salvador", "San Salvador",
                        "Femenino", "Notario"));

        try (var word = new XWPFDocument(new ByteArrayInputStream(service.createDocument(request)));
             var pdf = Loader.loadPDF(service.createPdfDocument(request))) {
            String wordText = word.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText())
                    .reduce("", (left, right) -> left + right);
            String pdfText = new PDFTextStripper().getText(pdf).replaceAll("\\s+", " ");
            String quality = "DOMINIO: Propiedad; EN CALIDAD DE Prenda con Banco de prueba; CLASE: Camión pesado";
            assertThat(wordText.split(Pattern.quote(quality), -1)).hasSize(3);
            assertThat(pdfText.split(Pattern.quote(quality), -1)).hasSize(3);
            assertThat(wordText).contains("del domicilio del distrito de San Marcos");
            assertThat(pdfText).contains("del domicilio del distrito de San Marcos");
            assertThat(wordText).contains("TARA: DOS", "del departamento de San Salvador, y temporalmente en el departamento de La Libertad").doesNotContain("EJES:", "TRACCIÓN:");
            assertThat(pdfText).contains("TARA: DOS", "del departamento de San Salvador, y temporalmente en el departamento de La Libertad").doesNotContain("EJES:", "TRACCIÓN:");
        }
    }

    @Test
    void rendersACompanyRepresentedByTheAppearingSeller() throws Exception {
        CompanyDetails company = new CompanyDetails(
                "SOLARISTMO, SOCIEDAD ANÓNIMA DE CAPITAL VARIABLE",
                "SOLARISTMO, S.A. DE C.V.", "salvadoreña", "San Salvador",
                "San Salvador, Municipio de San Salvador Centro", "0614-310124-106-5",
                "Administrador Único Propietario y Representante Legal",
                "testimonio de escritura pública de constitución inscrito en el Registro de Comercio");
        PersonDetails seller = new PersonDetails(
                "Jesús Rafael", "Álvarez Fernández", "San Salvador", "San Salvador",
                "12345678-9", "Masculino", "SESENTA Y NUEVE", "Empleado", company);
        PersonDetails buyer = new PersonDetails(
                "José David", "Mejía Herrera", "San Miguel", "San Miguel",
                "87654321-0", "Masculino", "CUARENTA Y NUEVE", "Empleado");
        var request = new CarSaleDocumentRequest(
                seller, buyer,
                new CarDetails("P-123", "Toyota", "Land Cruiser", "Blanco", "2026", "SIETE ASS",
                        "Propiedad", "Automóvil", "Rústico", "M1", "C1", "V1"),
                new DocumentDetails("Propiedad", "", "CIENTO DIEZ MIL", "San Salvador",
                        "San Salvador", "diez de agosto de dos mil veintiséis", "once horas", "No", "Si"),
                new LegalAgentDetails("Ana", "Valladares", "San Salvador", "San Salvador",
                        "Femenino", "Notario"));

        byte[] bytes = service.createDocument(request);

        try (XWPFDocument generated = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            String text = generated.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText())
                    .reduce("", (left, right) -> left + right);
            assertThat(text)
                    .contains("actuando en mi calidad de Administrador Único Propietario y Representante Legal")
                    .contains("actuando en su calidad de Administrador Único Propietario y Representante Legal")
                    .contains("SOLARISTMO, SOCIEDAD ANÓNIMA DE CAPITAL VARIABLE")
                    .contains("que se puede abreviar SOLARISTMO, S.A. DE C.V.")
                    .contains("con Número de Identificación Tributaria 0614-310124-106-5")
                    .contains("personería que doy fe de ser legítima y suficiente")
                    .contains("LA SOCIEDAD VENDEDORA")
                    .contains("la sociedad vendedora es dueña y actual poseedora")
                    .contains("la sociedad vendedora vende al comprador")
                    .doesNotContain("quien actúa en su carácter personal y a quien en adelante denominaré “LA SOCIEDAD VENDEDORA”");
        }

        try (var pdf = Loader.loadPDF(service.createPdfDocument(request))) {
            String pdfText = new PDFTextStripper().getText(pdf).replaceAll("\\s+", " ");
            assertThat(pdfText)
                    .contains("SOLARISTMO, SOCIEDAD ANÓNIMA DE CAPITAL VARIABLE")
                    .contains("Administrador Único Propietario y Representante Legal")
                    .contains("LA SOCIEDAD VENDEDORA")
                    .contains("personería que doy fe de ser legítima y suficiente");
        }
    }
}
