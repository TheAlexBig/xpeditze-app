package com.big.dreamer.doccentral.document.text;

import com.big.dreamer.doccentral.document.carsale.model.LegalAgentDetails;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class NotarialDomicileText {
    private static final Pattern DISTRICT_PREFIX = Pattern.compile("(?iu)^(?:el )?distrito de\\s+");

    private NotarialDomicileText() {
    }

    public static String districtName(String settlement) {
        return DISTRICT_PREFIX.matcher(settlement.strip()).replaceFirst("");
    }

    public static String districtDomicile(String settlement) {
        return "del domicilio del distrito de " + districtName(settlement);
    }

    public static String departmentWithTemporaryPresence(LegalAgentDetails notary, String signingDepartment) {
        return notary.state() + temporaryPresence(notary.state(), signingDepartment);
    }

    public static String titleWithDomicileWhenAway(String title, LegalAgentDetails notary, String signingDepartment) {
        String presence = temporaryPresence(notary.state(), signingDepartment);
        return presence.isEmpty() ? title : title + ", " + districtDomicile(notary.settlement())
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
