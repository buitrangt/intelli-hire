package org.aibles.intellihireresume.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpsertContactRequest {

    @Size(max = 255, message = "fullName must not exceed 255 characters")
    private String fullName;

    @Email(message = "email is invalid")
    @Size(max = 255, message = "email must not exceed 255 characters")
    private String email;

    @Size(max = 30, message = "phone must not exceed 30 characters")
    private String phone;

    @Size(max = 255, message = "location must not exceed 255 characters")
    private String location;

    @Size(max = 500, message = "linkedinUrl must not exceed 500 characters")
    private String linkedinUrl;
}