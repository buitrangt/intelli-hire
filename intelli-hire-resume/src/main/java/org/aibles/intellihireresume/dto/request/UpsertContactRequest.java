package org.aibles.intellihireresume.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpsertContactRequest {

    @Size(max = 255, message = "fullName must not exceed 255 characters")
    private String fullName;

    @Email(message = "email is invalid")
    @Size(max = 255, message = "email must not exceed 255 characters")
    private String email;

    @Pattern(regexp = "^[0-9+()\\-\\s]{0,30}$", message = "phone is invalid")
    private String phone;

    @Size(max = 255, message = "location must not exceed 255 characters")
    private String location;

    @Size(max = 500, message = "linkedinUrl must not exceed 500 characters")
    private String linkedinUrl;
}
