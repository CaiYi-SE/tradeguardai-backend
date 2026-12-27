package com.tradeguardai.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "document_analysis")
public class DocumentAnalysis {

    @Id
    @Column(name = "analysis_id", length = 20, nullable = false)
    private String analysisId;

    @ManyToOne
    @JoinColumn(name = "shipment_id", nullable = false)
    private Shipment shipment;

    @Column(name = "analysis_date")
    private LocalDateTime analysisDate;

    @Column(name = "analysis_status", length = 30, nullable = false)
    private String analysisStatus; // e.g., "In Progress", "Completed", "Referred"

    @Column(name = "total_gross_weight")
    private Double totalGrossWeight;

    @Column(name = "summary", columnDefinition = "TEXT")
    private String summary;

    // Getters & Setters
    public String getAnalysisId() { return analysisId; }
    public void setAnalysisId(String analysisId) { this.analysisId = analysisId; }

    public Shipment getShipment() { return shipment; }
    public void setShipment(Shipment shipment) { this.shipment = shipment; }

    public LocalDateTime getAnalysisDate() { return analysisDate; }
    public void setAnalysisDate(LocalDateTime analysisDate) { this.analysisDate = analysisDate; }

    public String getAnalysisStatus() { return analysisStatus; }
    public void setAnalysisStatus(String analysisStatus) { this.analysisStatus = analysisStatus; }

    public Double getTotalGrossWeight() { return totalGrossWeight; }
    public void setTotalGrossWeight(Double totalGrossWeight) { this.totalGrossWeight = totalGrossWeight; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
}
