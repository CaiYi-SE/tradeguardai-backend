package com.tradeguardai.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "extracted_data")
public class ExtractedData {

    @Id
    @Column(name = "extracted_data_id", length = 20, nullable = false)
    private String extractedDataId;

    @ManyToOne
    @JoinColumn(name = "analysis_id", nullable = false)
    private DocumentAnalysis analysis;

    @ManyToOne
    @JoinColumn(name = "document_id", nullable = false)
    private TradeDocument document;

    @Column(name = "field_name", length = 100, nullable = false)
    private String fieldName;

    @Column(name = "field_value", length = 400)
    private String fieldValue;

    @Column(name = "bounding_box", length = 255)
    private String boundingBox;

    public String getBoundingBox() {
        return boundingBox;
    }

    public void setBoundingBox(String boundingBox) {
        this.boundingBox = boundingBox;
    }

    // Getters & Setters
    public String getExtractedDataId() { return extractedDataId; }
    public void setExtractedDataId(String extractedDataId) { this.extractedDataId = extractedDataId; }

    public DocumentAnalysis getAnalysis() { return analysis; }
    public void setAnalysis(DocumentAnalysis analysis) { this.analysis = analysis; }

    public TradeDocument getDocument() { return document; }
    public void setDocument(TradeDocument document) { this.document = document; }

    public String getFieldName() { return fieldName; }
    public void setFieldName(String fieldName) { this.fieldName = fieldName; }

    public String getFieldValue() { return fieldValue; }
    public void setFieldValue(String fieldValue) { this.fieldValue = fieldValue; }
}
