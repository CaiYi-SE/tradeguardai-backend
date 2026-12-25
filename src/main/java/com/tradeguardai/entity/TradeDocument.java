package com.tradeguardai.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "trade_document")
@Data
public class TradeDocument {

    @Id
    @Column(name = "document_id", length = 20)
    private String documentId;

    @ManyToOne
    @JoinColumn(name = "shipment_id", nullable = false)
    private Shipment shipment;

    @Column(name = "document_type", nullable = false, length = 50)
    private String documentType;

    @Column(name = "file_name", nullable = false, length = 300)
    private String fileName;

    @Column(name = "file_path", nullable = false, length = 300)
    private String filePath;

    @Column(name = "file_format", nullable = false, length = 15)
    private String fileFormat;

    @Column(name = "file_size", nullable = false)
    private Integer fileSize;

    @Column(name = "upload_status", nullable = false, length = 30)
    private String uploadStatus;
}
