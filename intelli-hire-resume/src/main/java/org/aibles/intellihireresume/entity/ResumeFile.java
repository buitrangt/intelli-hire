package org.aibles.intellihireresume.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.aibles.intellihireresume.entity.enums.FileType;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "resume_files")
public class ResumeFile extends BaseEntity {

    @Column(name = "resume_id", nullable = false, length = 36, updatable = false)
    private String resumeId;

    @Column(name = "original_name", nullable = false, length = 255)
    private String originalName;

    @Enumerated(EnumType.STRING)
    @Column(name = "file_type", nullable = false, length = 10)
    private FileType fileType;

    @Column(name = "file_size_bytes", nullable = false)
    private long fileSizeBytes;

    @Column(name = "object_bucket", nullable = false, length = 100)
    private String objectBucket;

    @Column(name = "object_key", nullable = false, columnDefinition = "TEXT")
    private String objectKey;

    @Column(name = "object_etag", length = 100)
    private String objectEtag;
}