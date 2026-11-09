package org.aibles.intellihireresume.dto.response;

import java.time.Instant;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ContactResponse {

    private String id;
    private String resumeId;
    private String fullName;
    private String email;
    private String phone;
    private String location;
    private String linkedinUrl;
    private Instant updatedAt;
}
