package com.big.dreamer.doccentral.document.mutual.service;

import com.big.dreamer.doccentral.document.carsale.service.CarSaleRequestValidationException;
import com.big.dreamer.doccentral.document.mutual.model.MutualDocumentRequest;
import com.big.dreamer.doccentral.document.mutual.model.MutualInstrumentType;

import java.util.Locale;
import java.util.Map;

public final class MutualRequestValidator {

    private MutualRequestValidator() {
    }

    public static void validateForGeneration(MutualDocumentRequest request) {
        validate(request);
        Integer book = request.terms().protocolBookNumber();
        if (request.terms().effectiveInstrumentType() == MutualInstrumentType.PUBLIC_DEED
                && (book == null || book <= 0)) {
            throw new CarSaleRequestValidationException(
                    "Indique el libro de protocolo de la escritura pública.",
                    Map.of("condiciones.numero_libro", "Ingrese un número entero mayor que cero."));
        }
    }

    public static void validate(MutualDocumentRequest request) {
        if (!"notario".equals(normalize(request.legalAgent().role()))) {
            throw new CarSaleRequestValidationException(
                    "Seleccione un notario para autorizar el mutuo.",
                    Map.of("agente_juridico.rol", "El instrumento debe ser autorizado por un notario."));
        }
        if (identifier(request.debtor().document()).equals(identifier(request.creditor().document()))) {
            throw new CarSaleRequestValidationException(
                    "El deudor y el acreedor deben ser personas diferentes.",
                    Map.of(
                            "deudor.documento", "Debe ser diferente al DUI del acreedor.",
                            "acreedor.documento", "Debe ser diferente al DUI del deudor."));
        }
        if (request.terms().billOfExchangeGuarantee()
                && blank(request.terms().guaranteeDueDate())) {
            throw new CarSaleRequestValidationException(
                    "Indique el vencimiento de la letra de cambio.",
                    Map.of("condiciones.fecha_vencimiento_garantia", "Campo requerido para esta garantía."));
        }
        if (request.guarantor() != null) {
            String guarantor = identifier(request.guarantor().document());
            if (guarantor.equals(identifier(request.debtor().document()))
                    || guarantor.equals(identifier(request.creditor().document()))) {
                throw new CarSaleRequestValidationException(
                        "El fiador debe ser una persona diferente.",
                        Map.of("fiador.documento", "Debe ser diferente al DUI del deudor y acreedor."));
            }
        }
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String identifier(String value) {
        return value == null ? "" : value.replaceAll("[^\\p{L}\\p{N}]", "").toUpperCase(Locale.ROOT);
    }
}
