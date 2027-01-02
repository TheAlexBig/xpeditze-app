package com.big.dreamer.doccentral.document.history.model;

import com.big.dreamer.doccentral.document.carsale.model.CarSaleDocumentRequest;
import com.big.dreamer.doccentral.document.mutual.model.MutualDocumentRequest;
import com.big.dreamer.doccentral.document.marriage.model.MarriageDocumentRequest;

import com.big.dreamer.doccentral.document.church.model.ChurchRequest;
import com.big.dreamer.doccentral.document.render.LegalDocument;

import java.util.Map;

public record GeneratedDocumentMetadata(
        String id,
        int schemaVersion,
        String type,
        String fileName,
        String createdAt,
        String title,
        String buyerName,
        String sellerName,
        String vehicle,
        CarSaleDocumentRequest document,
        Map<String, Object> draft,
        MutualDocumentRequest mutualDocument,
        MarriageDocumentRequest marriageDocument,
        ChurchArtifact churchArtifact) {

    public record ChurchArtifact(ChurchRequest request, ChurchRequest.Output output, LegalDocument snapshot) {}

}
