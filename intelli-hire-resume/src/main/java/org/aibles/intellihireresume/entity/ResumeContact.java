package org.aibles.intellihireresume.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "resume_contacts")
public class ResumeContact extends BaseEntity {

    @Column(name = "resume_id", nullable = false, length = 36, updatable = false)
    private String resumeId;

    @Column(name = "full_name", length = 255)
    private String fullName;

    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "phone", length = 30)
    private String phone;

    @Column(name = "location", length = 255)
    private String location;

    @Column(name = "linkedin_url", length = 500)
    private String linkedinUrl;
}
