package com.big.dreamer.doccentral.document.text;

import com.big.dreamer.doccentral.document.carsale.model.LegalAgentDetails;

import java.text.Normalizer;
import java.util.Locale;

public final class NotarialDomicileText {
    private NotarialDomicileText() {
    }

    public static String departmentWithTemporaryPresence(LegalAgentDetails notary, String signingDepartment) {
        return notary.state() + temporaryPresence(notary.state(), signingDepartment);
    }

    public static String titleWithDomicileWhenAway(String title, LegalAgentDetails notary, String signingDepartment) {
        String presence = temporaryPresence(notary.state(), signingDepartment);
        return presence.isEmpty() ? title : title + ", del domicilio de " + notary.settlement()
                + ", del departamento de " + notary.state() + presence;
    }

    private static String temporaryPresence(String notaryDepartment, String signingDepartment) {
        if (notaryDepartment == null || notaryDepartment.isBlank()
                || signingDepartment == null || signingDepartment.isBlank()
                || normalize(notaryDepartment).equals(normalize(signingDepartment))) {
            return "";
        }
        return ", y temporalmente en el departamento de " + signingDepartment.strip();
    }

    private static String normalize(String department) {
        return Normalizer.normalize(department, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .strip()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }
}
